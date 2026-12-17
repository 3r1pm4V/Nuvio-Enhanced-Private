package com.nuvio.app.features.cloudstream

import co.touchlab.kermit.Logger
import com.nuvio.app.features.addons.httpRequestRaw
import com.nuvio.app.features.plugins.currentEpochMillis
import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

actual object CloudStreamRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("CloudStreamRepo")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _uiState = MutableStateFlow(CloudStreamUiState())
    actual val uiState: StateFlow<CloudStreamUiState> = _uiState.asStateFlow()

    private var initialized = false
    private var currentProfileId = 1
    private val refreshJobs = mutableMapOf<String, Job>()
    private val installMutex = Mutex()
    private val checkIntervalMs = 6 * 60 * 60 * 1000L
    @Volatile private var profileGeneration = 0L

    // Called on settings / stream entry. No background Android worker.
    fun checkForUpdatesIfDue() {
        val state = _uiState.value
        val now = currentEpochMillis()
        if (!state.securityWarningAccepted || !state.autoCheckUpdates || state.repositories.isEmpty()) return
        if (state.repositories.any { it.isRefreshing }) return
        if (now >= state.lastUpdateCheckEpochMs && now - state.lastUpdateCheckEpochMs < checkIntervalMs) return
        _uiState.update { it.copy(lastUpdateCheckEpochMs = now) }
        persist()
        state.repositories.forEach { refreshRepository(it.manifest.sourceUrl) }
    }

    fun setUpdatePreferences(check: Boolean, download: Boolean) {
        initialize()
        _uiState.update { it.copy(autoCheckUpdates = check, autoDownloadUpdates = download) }
        persist()
    }

    actual fun initialize() {
        val profileId = ProfileRepository.activeProfileId.coerceAtLeast(1)
        if (initialized && currentProfileId == profileId) {
            checkForUpdatesIfDue()
            return
        }
        CloudStreamSessionRoutes.restore(profileId)
        profileGeneration++
        currentProfileId = profileId
        CloudStreamPlatformStorage.setActiveProfile(profileId)
        initialized = true
        _uiState.value = restoreState(profileId)
        checkForUpdatesIfDue()
    }

    actual fun onProfileChanged(profileId: Int) {
        CloudStreamSessionRoutes.clear()
        profileGeneration++
        refreshJobs.values.forEach { it.cancel() }
        refreshJobs.clear()
        CloudStreamPlatformRuntime.clear()
        currentProfileId = profileId.coerceAtLeast(1)
        CloudStreamPlatformStorage.setActiveProfile(currentProfileId)
        initialized = false
        _uiState.value = CloudStreamUiState()
        initialize()
    }

    actual fun clearLocalState() {
        CloudStreamSessionRoutes.clear()
        profileGeneration++
        refreshJobs.values.forEach { it.cancel() }
        refreshJobs.clear()
        initialized = false
        currentProfileId = 1
        _uiState.value = CloudStreamUiState()
        CloudStreamPlatformRuntime.clear()
        CloudStreamPlatformStorage.clearPackages()
        CloudStreamPlatformStorage.clearAllState()
    }

    actual fun acceptSecurityWarning() {
        initialize()
        _uiState.update { it.copy(securityWarningAccepted = true) }
        persist()
    }

    actual suspend fun addRepository(rawUrl: String): AddCloudStreamRepositoryResult {
        initialize()
        val manifestUrl = runCatching { resolveCloudStreamRepositoryInput(rawUrl) }
            .getOrElse { return AddCloudStreamRepositoryResult.Error(it.message ?: "Invalid repository URL") }
        if (_uiState.value.repositories.any { it.manifest.sourceUrl == manifestUrl }) {
            return AddCloudStreamRepositoryResult.Error("CloudStream repository is already added")
        }

        val generation = profileGeneration
        return runCatching { fetchRepository(manifestUrl) }
            .fold(
                onSuccess = { (repository, plugins) ->
                    currentCoroutineContext().ensureActive()
                    if (generation != profileGeneration) return AddCloudStreamRepositoryResult.Error("Profile changed")
                    _uiState.update { current ->
                        current.copy(
                            repositories = current.repositories + CloudStreamRepositoryItem(repository),
                            plugins = (current.plugins + plugins.map(::newPluginItem))
                                .distinctBy { it.metadata.id.value }
                                .sortedBy { it.metadata.name.lowercase() },
                        )
                    }
                    persist()
                    AddCloudStreamRepositoryResult.Success(repository)
                },
                onFailure = { error ->
                    log.w(error) { "CloudStream repository install failed url=$manifestUrl" }
                    AddCloudStreamRepositoryResult.Error(error.message ?: "Could not load CloudStream repository")
                },
            )
    }

    actual fun refreshRepository(manifestUrl: String) {
        initialize()
        val normalizedUrl = runCatching { normalizeCloudStreamRepositoryUrl(manifestUrl) }.getOrNull() ?: return
        if (refreshJobs[normalizedUrl]?.isActive == true) return
        _uiState.update { current ->
            current.copy(
                repositories = current.repositories.map { item ->
                    if (item.manifest.sourceUrl == normalizedUrl) item.copy(isRefreshing = true, errorMessage = null) else item
                },
            )
        }
        val generation = profileGeneration
        lateinit var job: Job
        job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                runCatching { fetchRepository(normalizedUrl) }
                    .also {
                        currentCoroutineContext().ensureActive()
                        if (generation != profileGeneration || _uiState.value.repositories.none { r -> r.manifest.sourceUrl == normalizedUrl }) return@launch
                    }
                    .fold(
                        onSuccess = { (repository, plugins) ->
                            applyRepositoryRefresh(repository, plugins)
                            // Only update installed packages. Never auto-enable new DEX.
                            if (_uiState.value.autoDownloadUpdates) {
                                val ids = _uiState.value.plugins.filter {
                                    it.metadata.repositoryManifestUrl == repository.sourceUrl &&
                                        it.hasUpdate && it.metadata.fileHash != null &&
                                        it.metadata.status.canInstall && it.compatibility.isRunnable && !it.isInstalling
                                }.map { it.metadata.id.value }
                                for (id in ids) {
                                    currentCoroutineContext().ensureActive()
                                    if (generation != profileGeneration || !_uiState.value.autoDownloadUpdates) break
                                    installOrUpdate(id, requireUpgrade = true)
                                }
                            }
                        },
                        onFailure = { error ->
                            if (error is CancellationException) throw error
                            log.w(error) { "CloudStream repository refresh failed url=$normalizedUrl" }
                            _uiState.update { current ->
                                current.copy(
                                    repositories = current.repositories.map { item ->
                                        if (item.manifest.sourceUrl == normalizedUrl) {
                                            item.copy(isRefreshing = false, errorMessage = error.message ?: "Refresh failed")
                                        } else item
                                    },
                                )
                            }
                        },
                    )
                if (generation == profileGeneration) persist()
            } finally {
                if (refreshJobs[normalizedUrl] === job) refreshJobs.remove(normalizedUrl)
            }
        }
        refreshJobs[normalizedUrl] = job
        job.start()
    }

    actual fun refreshAll() {
        initialize()
        _uiState.update { it.copy(lastUpdateCheckEpochMs = currentEpochMillis()) }
        persist()
        _uiState.value.repositories.forEach { refreshRepository(it.manifest.sourceUrl) }
    }

    actual fun removeRepository(manifestUrl: String) {
        initialize()
        val normalizedUrl = runCatching { normalizeCloudStreamRepositoryUrl(manifestUrl) }.getOrNull() ?: return
        val removedPlugins = _uiState.value.plugins.filter { it.metadata.repositoryManifestUrl == normalizedUrl }
        removedPlugins.forEach {
            CloudStreamPlatformRuntime.unload(it.metadata.id.value)
            CloudStreamPlatformStorage.deletePackage(it.metadata.id.storageKey)
        }
        _uiState.update { current ->
            current.copy(
                repositories = current.repositories.filterNot { it.manifest.sourceUrl == normalizedUrl },
                plugins = current.plugins.filterNot { it.metadata.repositoryManifestUrl == normalizedUrl },
                registryRevision = current.registryRevision + 1,
            )
        }
        persist()
    }

    actual suspend fun installPlugin(pluginId: String): CloudStreamInstallResult = installOrUpdate(pluginId)
    actual suspend fun installApprovedPlugin(pluginId: String, expectedVersion: Int, expectedHash: String): CloudStreamInstallResult =
        installOrUpdate(pluginId, expectedVersion = expectedVersion, expectedHash = expectedHash)

    actual suspend fun updatePlugin(pluginId: String): CloudStreamInstallResult = installOrUpdate(pluginId)

    actual suspend fun installAndEnablePlugins(pluginIds: List<String>): CloudStreamBulkInstallResult {
        initialize()
        val requestedIds = pluginIds.distinct()
        if (requestedIds.isEmpty()) {
            return CloudStreamBulkInstallResult(
                requestedCount = 0,
                installedCount = 0,
                enabledCount = 0,
                skippedCount = 0,
            )
        }
        if (!_uiState.value.securityWarningAccepted) {
            return CloudStreamBulkInstallResult(
                requestedCount = requestedIds.size,
                installedCount = 0,
                enabledCount = 0,
                skippedCount = 0,
                failures = listOf(
                    CloudStreamBulkInstallFailure(
                        pluginName = "CloudStream",
                        message = "Accept the third-party plugin security warning before installation",
                    ),
                ),
            )
        }

        var installedCount = 0
        var enabledCount = 0
        var skippedCount = 0
        val failures = mutableListOf<CloudStreamBulkInstallFailure>()

        requestedIds.forEach { pluginId ->
            val before = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            if (before == null) {
                failures += CloudStreamBulkInstallFailure(pluginName = pluginId, message = "CloudStream plugin was not found")
                return@forEach
            }
            if (before.isInstalling) {
                skippedCount += 1
                return@forEach
            }
            if (!before.metadata.status.canInstall) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = before.metadata.name,
                    message = "This CloudStream plugin is marked as down",
                )
                return@forEach
            }
            if (!before.compatibility.isRunnable) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = before.metadata.name,
                    message = before.compatibility.reason,
                )
                return@forEach
            }

            val needsInstall = !before.isInstalled || before.hasUpdate || !before.verified
            val installResult = if (needsInstall) installOrUpdate(pluginId) else CloudStreamInstallResult.Success(before)
            when (installResult) {
                is CloudStreamInstallResult.Success -> {
                    if (needsInstall) installedCount += 1
                    // No bulk activation: each installed provider must be approved in the UI.
                    val after = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
                    if (after?.isRunnable == true) {
                        enabledCount += 1
                    } else {
                        failures += CloudStreamBulkInstallFailure(
                            pluginName = installResult.plugin.metadata.name,
                            message = "The package was installed, but could not be enabled because verification or compatibility checks failed.",
                        )
                    }
                }
                is CloudStreamInstallResult.Error -> {
                    failures += CloudStreamBulkInstallFailure(
                        pluginName = before.metadata.name,
                        message = installResult.message,
                    )
                }
            }
        }

        return CloudStreamBulkInstallResult(
            requestedCount = requestedIds.size,
            installedCount = installedCount,
            enabledCount = enabledCount,
            skippedCount = skippedCount,
            failures = failures,
        )
    }

    actual fun setPluginEnabled(pluginId: String, enabled: Boolean) = setPluginEnabledChecked(pluginId, enabled, null, null)
    actual fun setApprovedPluginEnabled(pluginId: String, enabled: Boolean, expectedVersion: Int, expectedHash: String) =
        setPluginEnabledChecked(pluginId, enabled, expectedVersion, expectedHash)
    private fun setPluginEnabledChecked(pluginId: String, enabled: Boolean, expectedVersion: Int?, expectedHash: String?) {
        initialize()
        _uiState.update { current ->
            var changed = false
            val plugins = current.plugins.map { item ->
                if (item.metadata.id.value != pluginId) return@map item
                if (expectedVersion != null && item.metadata.version != expectedVersion ||
                    expectedHash != null && item.metadata.fileHash?.wireValue != expectedHash) return@map item
                val nextEnabled = enabled && item.isInstalled && item.verified && item.metadata.fileHash != null && item.installedVersion == item.metadata.version && item.compatibility.isRunnable &&
                    item.metadata.status.canInstall
                changed = item.enabled != nextEnabled
                item.copy(enabled = nextEnabled, errorMessage = null)
            }
            current.copy(
                plugins = plugins,
                registryRevision = current.registryRevision + if (changed) 1 else 0,
            )
        }
        if (!enabled) CloudStreamPlatformRuntime.unload(pluginId)
        persist()
    }

    actual fun removePlugin(pluginId: String) {
        initialize()
        val plugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId } ?: return
        CloudStreamPlatformRuntime.unload(pluginId)
        CloudStreamPlatformStorage.deletePackage(plugin.metadata.id.storageKey)
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId) {
                        item.copy(
                            installedVersion = null,
                            installedAtEpochMs = 0L,
                            enabled = false,
                            verified = false,
                            errorMessage = null,
                        )
                    } else item
                },
                registryRevision = current.registryRevision + 1,
            )
        }
        persist()
    }

    actual suspend fun getMainPage(
        providerId: String,
        page: Int,
    ): Result<List<Pair<String, List<CloudStreamSearchItem>>>> = providerResult(providerId) {
        getMainPage(page.coerceAtLeast(1))
    }

    actual suspend fun search(
        query: String,
        providerId: String?,
    ): List<Result<List<CloudStreamSearchItem>>> {
        initialize()
        val activeIds = runnableProviderIds().filter { providerId == null || it == providerId }
        return activeIds.map { id -> providerResult(id) { search(query.trim()) } }
    }

    actual suspend fun load(providerId: String, data: String): Result<CloudStreamLoadItem> =
        providerResult(providerId) { load(data) }

    actual suspend fun loadByExternalId(
        providerId: String,
        externalId: String,
    ): Result<CloudStreamLoadItem?> = providerResult(providerId) {
        loadByExternalId(externalId)
    }

    actual suspend fun loadLinks(providerId: String, data: String): Result<List<CloudStreamPlaybackSource>> =
        providerResult(providerId) { loadLinks(data) }

    private suspend fun installOrUpdate(pluginId: String, requireUpgrade: Boolean = false, expectedVersion: Int? = null, expectedHash: String? = null): CloudStreamInstallResult {
        initialize()
        val generation = profileGeneration
        return installMutex.withLock {
            if (generation != profileGeneration) return@withLock CloudStreamInstallResult.Error("Profile changed")
            installOrUpdateLocked(pluginId, requireUpgrade, expectedVersion, expectedHash)
        }
    }

    private suspend fun installOrUpdateLocked(pluginId: String, requireUpgrade: Boolean, expectedVersion: Int? = null, expectedHash: String? = null): CloudStreamInstallResult {
        initialize()
        val generation = profileGeneration
        if (!_uiState.value.securityWarningAccepted) {
            return CloudStreamInstallResult.Error("Accept the third-party plugin security warning before installation")
        }
        val item = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            ?: return CloudStreamInstallResult.Error("CloudStream plugin was not found")
        if (expectedVersion != null && item.metadata.version != expectedVersion ||
            expectedHash != null && item.metadata.fileHash?.wireValue != expectedHash)
            return CloudStreamInstallResult.Error("Approved plugin version or hash changed")
        if (requireUpgrade && !_uiState.value.autoDownloadUpdates) return CloudStreamInstallResult.Error("Automatic download disabled")
        if (requireUpgrade && !item.hasUpdate) return CloudStreamInstallResult.Error("No newer version")
        if (!item.metadata.status.canInstall) {
            return CloudStreamInstallResult.Error("This CloudStream plugin is marked as down")
        }
        markInstalling(pluginId, true, null)
        return runCatching {
            val response = httpRequestRaw(
                method = "GET", url = requireHttps(item.metadata.packageUrl),
                headers = mapOf("Accept" to "application/zip, application/octet-stream"),
                body = "", followRedirects = false, maxResponseBodyBytes = 16 * 1024 * 1024 + 1,
            )
            require(response.status in 200..299) { "CS3 download HTTP ${response.status}" }
            val bytes = response.bodyBytes
            require(bytes.size <= 16 * 1024 * 1024) { "CS3 exceeds size limit" }
            require(bytes.isNotEmpty()) { "Downloaded .cs3 package is empty" }
            item.metadata.fileSize?.let { expectedSize ->
                if (bytes.size.toLong() != expectedSize) {
                    log.w {
                        "CloudStream package metadata size mismatch id=$pluginId expected=$expectedSize actual=${bytes.size}"
                    }
                }
            }
            CloudStreamPackageInspector.inspect(bytes)
            val expectedHash = requireNotNull(item.metadata.fileHash) { "CS3 requires SHA-256 metadata" }
            val verified = expectedHash.matches(bytes)
            require(verified) { ".cs3 SHA-256 hash mismatch" }
            currentCoroutineContext().ensureActive()
            require(generation == profileGeneration) { "Profile changed" }
            val latest = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            require(latest?.metadata == item.metadata) { "Plugin metadata changed; retry" }
            CloudStreamPlatformRuntime.unload(pluginId)
            CloudStreamPlatformStorage.savePackageAtomically(item.metadata.id.storageKey, bytes)
            val installed = item.copy(
                installedVersion = item.metadata.version,
                installedAtEpochMs = currentEpochMillis(),
                enabled = false, // Require explicit acknowledgement after every install/update.
                verified = verified,
                isInstalling = false,
                errorMessage = null,
            )
            _uiState.update { current ->
                current.copy(
                    plugins = current.plugins.map { if (it.metadata.id.value == pluginId) installed else it },
                    registryRevision = current.registryRevision + 1,
                )
            }
            persist()
            installed
        }.fold(
            onSuccess = { CloudStreamInstallResult.Success(it) },
            onFailure = { error ->
                if (generation == profileGeneration) markInstalling(pluginId, false, error.message ?: "Plugin installation failed")
                if (error is CancellationException) throw error
                log.w(error) { "CloudStream plugin installation failed id=$pluginId" }
                CloudStreamInstallResult.Error(error.message ?: "Plugin installation failed")
            },
        )
    }

    private suspend fun fetchRepository(
        manifestUrl: String,
    ): Pair<CloudStreamRepositoryManifest, List<CloudStreamPluginMetadata>> {
        var lastManifestError: Throwable? = null
        val manifest = cloudStreamManifestCandidates(manifestUrl).firstNotNullOfOrNull { candidate ->
            runCatching {
                CloudStreamRepositoryParser.parseRepository(candidate, getRepoText(candidate))
            }.onFailure { error ->
                lastManifestError = error
                log.w(error) { "CloudStream repository manifest failed url=$candidate" }
            }.getOrNull()
        } ?: throw lastManifestError ?: IllegalStateException("CloudStream repository manifest could not be loaded")
        var loadedListCount = 0
        val lists = manifest.pluginListUrls.mapNotNull { pluginListUrl ->
            runCatching {
                val listPayload = getRepoText(pluginListUrl)
                CloudStreamRepositoryParser.parsePluginList(manifest.sourceUrl, pluginListUrl, listPayload)
            }.onSuccess {
                loadedListCount += 1
            }.onFailure { error ->
                log.w(error) { "CloudStream plugin list failed url=$pluginListUrl" }
            }.getOrNull()
        }
        require(loadedListCount > 0) { "CloudStream repository plugin lists could not be loaded" }
        return manifest to CloudStreamRepositoryParser.mergePluginLists(lists)
    }

    private fun cloudStreamManifestCandidates(manifestUrl: String): List<String> {
        val normalized = normalizeCloudStreamRepositoryUrl(manifestUrl)
        val alternate = when {
            "/master/repo.json" in normalized -> normalized.replace("/master/repo.json", "/main/repo.json")
            "/main/repo.json" in normalized -> normalized.replace("/main/repo.json", "/master/repo.json")
            else -> null
        }
        return listOfNotNull(normalized, alternate).distinct()
    }

    private fun applyRepositoryRefresh(
        repository: CloudStreamRepositoryManifest,
        plugins: List<CloudStreamPluginMetadata>,
    ) {
        _uiState.update { current ->
            val previousById = current.plugins.associateBy { it.metadata.id.value }
            val refreshed = plugins.map { metadata ->
                previousById[metadata.id.value]?.copy(
                    metadata = metadata,
                    compatibility = resolveCompatibility(metadata),
                    enabled = previousById[metadata.id.value]?.let { it.enabled && it.metadata.fileHash == metadata.fileHash && it.installedVersion == metadata.version } == true && metadata.status.canInstall,
                    verified = previousById[metadata.id.value]?.let { it.verified && it.metadata.fileHash == metadata.fileHash && it.installedVersion == metadata.version } == true,
                    errorMessage = null,
                ) ?: newPluginItem(metadata)
            }
            current.copy(
                repositories = current.repositories.map { item ->
                    if (item.manifest.sourceUrl == repository.sourceUrl) {
                        CloudStreamRepositoryItem(repository)
                    } else item
                },
                plugins = (current.plugins.filterNot { it.metadata.repositoryManifestUrl == repository.sourceUrl } + refreshed)
                    .sortedBy { it.metadata.name.lowercase() },
                registryRevision = current.registryRevision + 1,
            )
        }
    }

    private fun newPluginItem(metadata: CloudStreamPluginMetadata): CloudStreamPluginItem =
        CloudStreamPluginItem(
            metadata = metadata,
            compatibility = resolveCompatibility(metadata),
        )

    private fun markInstalling(pluginId: String, installing: Boolean, error: String?) {
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId) {
                        item.copy(isInstalling = installing, errorMessage = error)
                    } else item
                },
            )
        }
    }

    private fun restoreState(profileId: Int): CloudStreamUiState {
        val payload = CloudStreamPlatformStorage.loadState(profileId) ?: return CloudStreamUiState()
        val stored = runCatching { json.decodeFromString<StoredCloudStreamState>(payload) }
            .onFailure { log.w(it) { "Could not restore CloudStream state" } }
            .getOrNull() ?: return CloudStreamUiState()
        val repositories = stored.repositories.map { repository ->
            val manifestUrl = runCatching { normalizeCloudStreamRepositoryUrl(repository.manifestUrl) }
                .getOrDefault(repository.manifestUrl)
            CloudStreamRepositoryItem(
                CloudStreamRepositoryManifest(
                    sourceUrl = manifestUrl,
                    name = repository.name,
                    description = repository.description,
                    iconUrl = repository.iconUrl,
                    manifestVersion = repository.manifestVersion,
                    pluginListUrls = repository.pluginListUrls,
                ),
            )
        }
        val plugins = stored.plugins.map { plugin ->
            val metadata = plugin.toMetadata()
            val legacyStorageKey = CloudStreamPluginId(plugin.repositoryManifestUrl, plugin.internalName).storageKey
            val storageKey = metadata.id.storageKey
            val packageExists = plugin.installedVersion != null && (
                CloudStreamPlatformStorage.packageExists(storageKey) ||
                    (legacyStorageKey != storageKey &&
                        CloudStreamPlatformStorage.migratePackage(legacyStorageKey, storageKey))
                )
            val compatibility = resolveCompatibility(metadata)
            CloudStreamPluginItem(
                metadata = metadata,
                compatibility = compatibility,
                installedVersion = plugin.installedVersion.takeIf { packageExists },
                installedAtEpochMs = plugin.installedAtEpochMs.takeIf { packageExists } ?: 0L,
                enabled = plugin.enabled && packageExists && plugin.verified && metadata.fileHash != null && compatibility.isRunnable && metadata.status.canInstall,
                verified = plugin.verified && packageExists,
            )
        }
        return CloudStreamUiState(
            repositories = repositories,
            plugins = plugins,
            registryRevision = 1,
            securityWarningAccepted = stored.securityWarningAccepted,
            autoCheckUpdates = stored.autoCheckUpdates,
            autoDownloadUpdates = stored.autoDownloadUpdates,
            lastUpdateCheckEpochMs = stored.lastUpdateCheckEpochMs,
        )
    }

    private fun persist() {
        val current = _uiState.value
        val stored = StoredCloudStreamState(
            repositories = current.repositories.map { item ->
                StoredCloudStreamRepository(
                    manifestUrl = item.manifest.sourceUrl,
                    name = item.manifest.name,
                    description = item.manifest.description,
                    iconUrl = item.manifest.iconUrl,
                    manifestVersion = item.manifest.manifestVersion,
                    pluginListUrls = item.manifest.pluginListUrls,
                )
            },
            plugins = current.plugins.map { item -> item.toStored() },
            securityWarningAccepted = current.securityWarningAccepted,
            autoCheckUpdates = current.autoCheckUpdates,
            autoDownloadUpdates = current.autoDownloadUpdates,
            lastUpdateCheckEpochMs = current.lastUpdateCheckEpochMs,
        )
        CloudStreamPlatformStorage.saveState(currentProfileId, json.encodeToString(stored))
    }

    private fun CloudStreamPluginItem.toStored(): StoredCloudStreamPlugin = StoredCloudStreamPlugin(
        repositoryManifestUrl = metadata.repositoryManifestUrl,
        packageUrl = metadata.packageUrl,
        status = metadata.status.name,
        availableVersion = metadata.version,
        installedVersion = installedVersion,
        name = metadata.name,
        internalName = metadata.internalName,
        authors = metadata.authors,
        description = metadata.description,
        fileSize = metadata.fileSize,
        projectUrl = metadata.projectUrl,
        language = metadata.language,
        rawTvTypes = metadata.rawTvTypes,
        iconUrl = metadata.iconUrl,
        apiVersion = metadata.apiVersion,
        fileHash = metadata.fileHash?.wireValue,
        enabled = enabled,
        verified = verified,
        installedAtEpochMs = installedAtEpochMs.takeIf { installedVersion != null } ?: 0L,
    )

    private fun StoredCloudStreamPlugin.toMetadata(): CloudStreamPluginMetadata {
        val normalizedRepositoryUrl = runCatching { normalizeCloudStreamRepositoryUrl(repositoryManifestUrl) }
            .getOrDefault(repositoryManifestUrl)
        return CloudStreamPluginMetadata(
            id = CloudStreamPluginId(normalizedRepositoryUrl, internalName),
            repositoryManifestUrl = normalizedRepositoryUrl,
            packageUrl = packageUrl,
            status = runCatching { CloudStreamPluginStatus.valueOf(status) }
                .getOrDefault(CloudStreamPluginStatus.Unknown),
            version = availableVersion,
            name = name,
            internalName = internalName,
            authors = authors,
            description = description,
            fileSize = fileSize,
            projectUrl = projectUrl,
            language = language,
            tvTypes = rawTvTypes.map(CloudStreamTvType::fromWireValue).distinct(),
            rawTvTypes = rawTvTypes,
            iconUrl = iconUrl,
            apiVersion = apiVersion,
            fileHash = CloudStreamFileHash.parse(fileHash),
        )
    }

    private fun runnableProviderIds(): List<String> =
        _uiState.value.plugins.filter(CloudStreamPluginItem::isRunnable).map { it.metadata.id.value }

    private fun resolveCompatibility(metadata: CloudStreamPluginMetadata): CloudStreamCompatibility =
        CloudStreamCompatibilityResolver.resolve(
            metadata = metadata,
            supportsAndroidDex = CloudStreamPlatformRuntime.supportsAndroidDex,
        )

    private suspend fun <T> providerResult(
        providerId: String,
        block: suspend CloudStreamProvider.() -> T,
    ): Result<T> {
        initialize()
        if (providerId !in runnableProviderIds()) {
            return Result.failure(IllegalStateException("CloudStream provider is disabled or incompatible"))
        }
        return runCatching {
            val plugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == providerId }
                ?: error("CloudStream plugin was not found")
            val provider = CloudStreamPlatformRuntime.provider(plugin)
                ?: error("CloudStream provider adapter was not found")
            provider.block()
        }
            .onFailure { log.w(it) { "CloudStream provider request failed id=$providerId" } }
    }

    private suspend fun getRepoText(url: String): String {
        var current = requireHttps(url)
        repeat(6) {
            val response = httpRequestRaw("GET", current, emptyMap(), "", followRedirects = false, maxResponseBodyBytes = 4 * 1024 * 1024)
            if (response.status in 300..399) {
                val location = response.headers.entries.firstOrNull { it.key.equals("location", true) }?.value
                    ?: error("Redirect lacks Location")
                current = requireHttps(resolveCloudStreamUrl(current, location))
            } else {
                require(response.status in 200..299) { "HTTP ${response.status}: $current" }
                return response.body
            }
        }
        error("Too many repository redirects")
    }

    private fun requireHttps(url: String): String {
        require(url.startsWith("https://", ignoreCase = true)) { "HTTPS repository URLs required" }
        return url
    }

    private suspend fun resolveCloudStreamRepositoryInput(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val input = when {
            trimmed.startsWith("cloudstreamrepo://", ignoreCase = true) -> "https://" + trimmed.substringAfter("://")
            trimmed.startsWith("!") -> "https://py.md/${trimmed.removePrefix("!")}"
            trimmed.matches(Regex("^[a-zA-Z0-9_-]+$")) -> "https://cutt.ly/$trimmed"
            else -> requireHttps(trimmed)
        }
        // JSON and GitHub repository paths can be normalized without probing.
        if (input.substringBefore('?').endsWith(".json", ignoreCase = true) ||
            input.startsWith("https://github.com/")) {
            return normalizeCloudStreamRepositoryUrl(input)
        }
        var url = requireHttps(input)
        repeat(6) {
            val response = httpRequestRaw("GET", url, emptyMap(), "", followRedirects = false)
            if (response.status in 300..399) {
                val location = response.headers.entries.firstOrNull { it.key.equals("location", true) }?.value
                    ?: error("Repository redirect lacks Location")
                url = requireHttps(resolveCloudStreamUrl(url, location))
            } else {
                if (response.status in 200..299 &&
                    runCatching { CloudStreamRepositoryParser.parseRepository(url, response.body) }.isSuccess) {
                    return url
                }
                // Permit ordinary repository directories; never append to a failed short link.
                if (response.status in 200..299) return normalizeCloudStreamRepositoryUrl(url)
                error("Repository request HTTP ${response.status}: $url")
            }
        }
        error("Too many repository redirects")
    }
}
