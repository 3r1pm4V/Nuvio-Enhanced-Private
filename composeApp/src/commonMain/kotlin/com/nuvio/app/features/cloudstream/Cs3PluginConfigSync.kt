package com.nuvio.app.features.cloudstream

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

@Serializable
internal data class Cs3DesiredPlugin(val repository: String, val internalName: String, val version: Int, val hash: String, val enabled: Boolean) {
    val id: String get() = CloudStreamPluginId(repository, internalName).value
}

@Serializable
internal data class Cs3PluginConfig(val repositories: List<String>, val plugins: List<Cs3DesiredPlugin>) {
    fun valid(): Boolean = repositories.size <= 20 && plugins.size <= 200 &&
        repositories.distinct().size == repositories.size &&
        repositories.all { cs3SyncSafeRepo(it) && runCatching { normalizeCloudStreamRepositoryUrl(it) == it }.getOrDefault(false) } &&
        plugins.map { it.id }.distinct().size == plugins.size &&
        plugins.all { it.repository in repositories && cs3SyncValidPluginName(it.internalName) && it.version >= 0 && cs3SyncValidHash(it.hash) }
}
@Serializable
internal data class Cs3PluginConfigRemote(val revision: Long, val payload: Cs3PluginConfig)

internal data class Cs3PluginConfigState(
    val scope: String? = null, val remote: Cs3PluginConfigRemote? = null,
    val ready: Boolean = false, val busy: Boolean = false,
    val status: String = "Connect private sync to use plugin configuration sync.",
)

internal object Cs3PluginConfigSync {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(Cs3PluginConfigState())
    val state = _state.asStateFlow()
    private data class Publish(val scope: String, val key: String, val revision: Long, val config: Cs3PluginConfig)
    private data class Approve(val scope: String, val key: String, val digest: String)
    private val publish = MutableStateFlow<Publish?>(null)
    private val approve = MutableStateFlow<Approve?>(null)
    private var connectionKey: String? = null
    private var restoreJob: Job? = null
    private var attemptedDigest: String? = null

    private fun storageKey(scope: String, config: Cs3HistoryConfig): String =
        "plugin-sync-" + sha256Hex((scope + ":" + config.url + ":" + config.email).encodeToByteArray())

    private fun digest(config: Cs3PluginConfig): String = sha256Hex(json.encodeToString(
        config.copy(repositories = config.repositories.sorted(), plugins = config.plugins.sortedBy { it.id })
    ).encodeToByteArray())

    // Publishing is explicit: do not accidentally replace an existing configuration
    // from a newly installed/empty device. The server rejects stale revisions.
    fun requestPublish(scope: String) {
        val current = _state.value
        val key = connectionKey ?: return
        if (current.scope != scope || !current.ready || current.busy) return
        CloudStreamRepository.initialize()
        val local = CloudStreamRepository.uiState.value
        val repos = local.repositories.map { it.manifest.sourceUrl }.filter { cs3SyncSafeRepo(it) }.distinct().sorted()
        val plugins = local.plugins.filter { it.isInstalled && it.verified && it.installedVersion == it.metadata.version &&
            it.metadata.repositoryManifestUrl in repos && it.metadata.fileHash != null && cs3SyncValidPluginName(it.metadata.internalName)
        }.map { Cs3DesiredPlugin(it.metadata.repositoryManifestUrl, it.metadata.internalName, it.metadata.version,
            requireNotNull(it.metadata.fileHash).wireValue, it.enabled) }.sortedBy { it.id }
        val payload = Cs3PluginConfig(repos, plugins)
        if (!payload.valid() || repos.isEmpty()) {
            _state.update { it.copy(status = "No shareable HTTPS repositories, or configuration exceeds limits.") }
            return
        }
        publish.value = Publish(scope, key, current.remote?.revision ?: 0, payload)
        _state.update { it.copy(status = "Publish queued for next sync.", busy = true) }
    }

    fun requestRestore(scope: String, reviewed: Cs3PluginConfigRemote) {
        val current = _state.value
        val key = connectionKey ?: return
        if (!current.ready || current.busy || scope != current.scope || current.remote != reviewed || !reviewed.payload.valid()) return
        approve.value = Approve(scope, key, digest(reviewed.payload))
        _state.update { it.copy(status = "Approved restore queued for next sync.", busy = true) }
    }

    private suspend fun pull(client: SupabaseClient, scope: String): Cs3PluginConfigRemote? =
        client.postgrest.rpc("cs3_plugin_config_pull_v1", buildJsonObject { put("p_scope", scope) })
            .decodeList<Cs3PluginConfigRemote>().singleOrNull()?.also {
                require(it.revision > 0 && it.payload.valid()) { "Invalid remote configuration" }
            }

    // Runs alongside the existing history loop, using its authenticated private client.
    // Failed/missing migration never interrupts watch history sync.
    suspend fun cycle(client: SupabaseClient, config: Cs3HistoryConfig, scope: String, profileId: Int) {
        if (!CloudStreamPlatformRuntime.supportsAndroidDex || Cs3HistorySync.activeScope(profileId) != scope) return
        val key = storageKey(scope, config)
        if (connectionKey != key) {
            stop()
            connectionKey = key
            _state.value = Cs3PluginConfigState(scope = scope, status = "Loading plugin configuration…")
        }
        if (restoreJob?.isActive == true) return
        var remote: Cs3PluginConfigRemote? = null
        try {
            remote = withTimeout(15_000L) { pull(client, scope) }
            val request = publish.value
            if (request != null && publish.compareAndSet(request, null) && request.scope == scope && request.key == key) {
                if ((remote?.revision ?: 0L) != request.revision) {
                    _state.value = Cs3PluginConfigState(scope, remote, true, false, "Cloud configuration changed. Review and publish again.")
                    return
                }
                withTimeout(15_000L) {
                    check(Cs3HistorySync.activeScope(profileId) == scope)
                    client.postgrest.rpc("cs3_plugin_config_push_v1", buildJsonObject {
                        put("p_scope", scope)
                        put("p_expected", request.revision)
                        put("p_payload", json.encodeToJsonElement(request.config))
                    })
                    remote = pull(client, scope)
                }
                _state.value = Cs3PluginConfigState(scope, remote, true, false, "Published local plugin configuration.")
            } else {
                _state.update { old -> old.copy(scope = scope, remote = remote, ready = true, busy = false,
                    status = if (old.remote != remote || !old.ready) {
                        if (remote == null) "No cloud configuration. Publish from your main device." else "Cloud configuration available for review."
                    } else old.status) }
            }
        } catch (cancelled: CancellationException) {
            if (cancelled !is TimeoutCancellationException) throw cancelled
            _state.update { it.copy(ready = false, busy = false, status = "Plugin configuration request timed out; retrying.") }
            return
        } catch (_: Exception) {
            _state.update { it.copy(ready = false, busy = false, status = "Plugin configuration unavailable. Install the separate SQL migration, or retry.") }
            return
        }
        val snapshot = remote ?: return
        if (Cs3HistorySync.activeScope(profileId) != scope) return
        val fingerprint = digest(snapshot.payload)
        val request = approve.value
        val explicit = request != null && approve.compareAndSet(request, null) && request.scope == scope &&
            request.key == key && request.digest == fingerprint
        if (explicit) {
            if (!runCatching { Cs3HistoryConfigStorage.save(key + "-approved", fingerprint) }.getOrDefault(false)) {
                _state.update { it.copy(status = "Could not save restore approval.", busy = false) }
                return
            }
            attemptedDigest = null
        }
        if (runCatching { Cs3HistoryConfigStorage.load(key + "-approved") }.getOrNull() != fingerprint ||
            (!explicit && runCatching { Cs3HistoryConfigStorage.load(key + "-applied") }.getOrNull() == fingerprint) ||
            attemptedDigest == fingerprint) return
        attemptedDigest = fingerprint
        // Child of history sync loop; disconnect/profile switch cancels downloads.
        _state.update { it.copy(busy = true) }
        restoreJob = CoroutineScope(currentCoroutineContext()).launch {
            restore(snapshot, scope, profileId, key, fingerprint)
        }
    }

    private suspend fun restore(snapshot: Cs3PluginConfigRemote, scope: String, profileId: Int, key: String, fingerprint: String) {
        CloudStreamRepository.initialize()
        val token = CloudStreamSessionRoutes.sessionToken()
        fun stillActive() = Cs3HistorySync.activeScope(profileId) == scope && CloudStreamSessionRoutes.sessionToken() == token &&
            connectionKey == key
        var failures = 0
        var done = 0
        _state.update { it.copy(busy = true, status = "Restoring approved configuration…") }
        try {
            // Explicit approval names every exact package/version/hash before enabling.
            // Existing third-party warning remains required.
            if (!CloudStreamRepository.uiState.value.securityWarningAccepted) {
                _state.update { it.copy(status = "Accept the third-party plugin security warning in Plugins, then retry restore.") }
                return
            }
            for (url in snapshot.payload.repositories) {
                currentCoroutineContext().ensureActive()
                if (!stillActive()) return
                if (CloudStreamRepository.uiState.value.repositories.none { it.manifest.sourceUrl == url }) {
                    val added = withTimeoutOrNull(30_000L) { CloudStreamRepository.addRepository(url) }
                    if (added !is AddCloudStreamRepositoryResult.Success) failures++
                }
            }
            for (desired in snapshot.payload.plugins) {
                currentCoroutineContext().ensureActive()
                if (!stillActive()) return
                val local = CloudStreamRepository.uiState.value.plugins.firstOrNull { it.metadata.id.value == desired.id }
                if (local == null || !local.compatibility.isRunnable || local.metadata.version != desired.version ||
                    local.metadata.fileHash?.wireValue != desired.hash || (local.installedVersion ?: -1) > desired.version) {
                    failures++
                    continue
                }
                if (!local.isInstalled || !local.verified || local.installedVersion != desired.version ||
                    (desired.enabled && !local.enabled)) {
                    val installed = withTimeoutOrNull(60_000L) {
                        CloudStreamRepository.installApprovedPlugin(desired.id, desired.version, desired.hash)
                    }
                    if (installed !is CloudStreamInstallResult.Success) { failures++; continue }
                }
                if (!stillActive()) return
                CloudStreamRepository.setApprovedPluginEnabled(desired.id, desired.enabled, desired.version, desired.hash)
                val after = CloudStreamRepository.uiState.value.plugins.firstOrNull { it.metadata.id.value == desired.id }
                if (after?.isInstalled == true && after.verified && after.installedVersion == desired.version &&
                    after.metadata.fileHash?.wireValue == desired.hash && after.enabled == desired.enabled) done++ else failures++
                _state.update { it.copy(status = "Restored $done / ${snapshot.payload.plugins.size} plugins.") }
            }
            if (stillActive()) {
                if (failures == 0) Cs3HistoryConfigStorage.save(key + "-applied", fingerprint)
                _state.update { it.copy(status = "Restored $done plugins; $failures skipped or failed. No local plugins deleted.") }
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { _state.update { it.copy(status = "Restore interrupted; review and retry.") } }
        finally { _state.update { it.copy(busy = false) } }
    }

    suspend fun stop() {
        restoreJob?.cancelAndJoin()
        restoreJob = null
        publish.value = null
        approve.value = null
        connectionKey = null
        attemptedDigest = null
        _state.value = Cs3PluginConfigState()
    }
}
