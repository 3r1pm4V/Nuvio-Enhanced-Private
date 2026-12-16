package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.home.MetaPreview
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.random.Random

// Search-only entries stay in RAM; opened titles and their episode mappings are
// persisted under the active profile. The id contains neither URL nor plugin data.
internal object CloudStreamSessionRoutes {
    private const val PREFIX = "cs3local:"
    private const val MAX_TITLES = 128
    private const val MAX_ENTRIES = 4096
    private const val MAX_PAYLOAD_BYTES = 4 * 1024 * 1024
    private val lock = SynchronizedObject()
    private val json = Json { ignoreUnknownKeys = true }
    @Serializable
    internal data class Entry(
        val providerId: String, val data: String, val playbackOnly: Boolean,
        val parentId: String? = null, val season: Int? = null, val episode: Int? = null,
        val numbered: Boolean = false,
    )
    @Serializable
    private data class Snapshot(val salt: String, val entries: Map<String, Entry> = emptyMap())
    private fun randomToken() = Random.nextLong().toString() + ":" + Random.nextLong()
    private var token = randomToken()
    private var profile: Int? = null
    private var writable = true
    private var saveSnapshot: (Int, String) -> Unit = CloudStreamPlatformStorage::saveRoutes
    private var snapshot = Snapshot(randomToken())
    private var transient = linkedMapOf<String, Entry>()

    fun sessionToken(): String = synchronized(lock) { token }
    fun isRoute(id: String): Boolean = id.startsWith(PREFIX)
    fun resolve(id: String): Entry? = synchronized(lock) { transient[id] ?: snapshot.entries[id] }

    fun clear() = synchronized(lock) {
        token = randomToken()
        profile = null
        snapshot = Snapshot(randomToken())
        transient.clear()
        writable = true
        saveSnapshot = CloudStreamPlatformStorage::saveRoutes
    }

    fun restore(
        profileId: Int,
        load: (Int) -> String? = CloudStreamPlatformStorage::loadRoutes,
        save: (Int, String) -> Unit = CloudStreamPlatformStorage::saveRoutes,
    ) = synchronized(lock) {
        token = randomToken()
        profile = profileId
        transient.clear()
        saveSnapshot = save
        val loaded = runCatching {
            load(profileId)?.let { json.decodeFromString<Snapshot>(it) }
        }
        writable = loaded.isSuccess
        snapshot = loaded.getOrNull() ?: Snapshot(randomToken())
    }

    fun isAvailable(id: String): Boolean {
        val entry = resolve(id) ?: return false
        val parentOk = entry.parentId?.let { resolve(it)?.let { p -> !p.playbackOnly && p.providerId == entry.providerId } == true } ?: true
        return parentOk && CloudStreamRepository.uiState.value.plugins.any {
            it.isRunnable && it.metadata.id.value == entry.providerId
        }
    }

    private fun makeId(salt: String, identity: String): String =
        PREFIX + sha256Hex("$salt:$identity".encodeToByteArray())

    fun register(providerId: String, data: String, playbackOnly: Boolean = false): String = synchronized(lock) {
        val id = makeId(snapshot.salt, "$playbackOnly:${providerId.length}:$providerId$data")
        transient[id] = Entry(providerId, data, playbackOnly)
        while (transient.size > MAX_ENTRIES) transient.remove(transient.keys.first())
        id
    }

    fun preview(item: CloudStreamSearchItem): MetaPreview =
        item.toMetaPreview().copy(id = register(item.providerId, item.data))

    // The entire title group is persisted atomically; eviction cannot leave an
    // episode without its parent. Numbered episodes have stable ids independent
    // of rotating episode data. Ambiguous numbers use exact provider data only.
    fun registerDetails(expectedToken: String, id: String, parent: Entry, videos: List<MetaVideo>, type: String): List<MetaVideo> = synchronized(lock) {
        check(token == expectedToken && resolve(id) == parent) { "Profile changed" }
        val group = linkedMapOf(id to parent)
        val duplicateNumbers = videos.filter { it.season != null && it.episode != null }
            .groupingBy { it.season to it.episode }.eachCount()
        val rawIdCounts = videos.groupingBy { it.id }.eachCount()
        val prior = snapshot.entries.entries.filter { it.value.parentId == id && it.value.playbackOnly }
        val priorNumbered = prior.filter { it.value.numbered }.groupBy { it.value.season to it.value.episode }
        val priorUnnumbered = prior.filterNot { it.value.numbered }.groupBy { it.value.data }
        val mapped = if (type == "movie") videos.map { it.copy(id = id) } else videos.mapNotNull { video ->
            val data = parseCloudStreamRouteId(video.id) ?: return@mapNotNull null
            if (data.providerId != parent.providerId) return@mapNotNull null
            val numbered = video.season != null && video.episode != null &&
                duplicateNumbers[video.season to video.episode] == 1
            val identity = if (numbered) "$id:episode:${video.season}:${video.episode}" else "$id:data:${data.data}"
            val stableNumber = priorNumbered[video.season to video.episode]?.singleOrNull()?.key
            val legacyData = if (numbered && rawIdCounts[video.id] == 1) {
                priorUnnumbered[data.data]?.filter { (_, entry) ->
                    (entry.season == null || entry.season == video.season) &&
                        (entry.episode == null || entry.episode == video.episode)
                }?.singleOrNull()?.key
            } else null
            val episodeId = if (numbered) stableNumber ?: legacyData ?: makeId(snapshot.salt, identity)
                else makeId(snapshot.salt, identity)
            group[episodeId] = Entry(parent.providerId, data.data, true, id, video.season, video.episode, numbered)
            video.copy(id = episodeId)
        }.distinctBy { it.id }
        check(type != "series" || mapped.isNotEmpty()) { "No usable episodes" }
        // Preserve historical episode ids that disappeared from the current list;
        // resolution will report unavailable instead of selecting a wrong episode.
        val oldGroup = snapshot.entries.filterValues { it.parentId == id }
        val mergedGroup = oldGroup + group
        val all = LinkedHashMap(snapshot.entries.filterNot { (key, entry) -> key == id || entry.parentId == id })
        all.putAll(mergedGroup)
        while (all.size > MAX_ENTRIES || all.values.count { !it.playbackOnly } > MAX_TITLES) {
            val oldest = all.entries.firstOrNull { !it.value.playbackOnly && it.key != id }?.key
                ?: error("CS3 title exceeds route storage limit")
            all.keys.filter { it == oldest || all[it]?.parentId == oldest }.forEach { all.remove(it) }
        }
        var next = Snapshot(snapshot.salt, all)
        var payload = json.encodeToString(next)
        while (payload.encodeToByteArray().size > MAX_PAYLOAD_BYTES) {
            val oldest = all.entries.firstOrNull { !it.value.playbackOnly && it.key != id }?.key
                ?: error("CS3 title exceeds route storage limit")
            all.keys.filter { it == oldest || all[it]?.parentId == oldest }.forEach { all.remove(it) }
            next = Snapshot(snapshot.salt, all)
            payload = json.encodeToString(next)
        }
        val activeProfile = profile
        if (activeProfile != null) {
            check(writable) { "CS3 saved routes could not be decrypted" }
            if (next != snapshot) saveSnapshot(activeProfile, payload)
        }
        snapshot = next
        // Snapshot should win over earlier transient data for opened titles.
        group.keys.forEach { transient.remove(it) }
        mapped
    }
}

// Use fresh episode data, never a stale playback URL. Ambiguous matches fail.
internal fun CloudStreamLoadItem.resolveSavedEpisode(entry: CloudStreamSessionRoutes.Entry): String? {
    val matches = if (entry.numbered) episodes.filter {
        it.season == entry.season && it.episode == entry.episode
    } else episodes.filter { it.data == entry.data }
    return matches.singleOrNull()?.data
}
