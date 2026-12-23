package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.watchprogress.ContinueWatchingItem
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watchprogress.toContinueWatchingItem
import kotlinx.serialization.Serializable

// These are display-only history references, never a playback route or a provider identity.
internal object Cs3HistoryIdentity {
    private val localPattern = Regex("cs3local:[0-9a-f]{64}")
    fun isLocal(id: String) = localPattern.matches(id)
    fun isPorted(id: String) = id.startsWith("cs3port:kkphim:") || id.startsWith("cs3port:nguonc:")
    fun isDisplay(id: String) = id.startsWith("cs3history:")
    fun titleKey(id: String, scope: String? = null): String? = id.takeIf(::isLocal)?.let {
        CloudStreamSessionRoutes.historyKeys(scope, id, id).first ?:
        sha256Hex(("cs3-history-title-v1:" + it).encodeToByteArray())
    }
    fun episodeKey(parent: String, video: String, scope: String? = null): String? =
        if (isLocal(parent) && isLocal(video))
            CloudStreamSessionRoutes.historyKeys(scope, parent, video).second ?:
                sha256Hex(("cs3-history-episode-v1:" + parent + ":" + video).encodeToByteArray())
        else null
    fun scope(userId: String, profileId: Int) =
        sha256Hex(("cs3-history-profile-v1:" + userId + ":" + profileId).encodeToByteArray())
}

@Serializable
internal data class Cs3HistoryRow(
    val title_key: String,
    val episode_key: String,
    val content_type: String,
    val title: String,
    val poster: String? = null,
    val background: String? = null,
    val provider: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episode_title: String? = null,
    val position_ms: Long,
    val duration_ms: Long,
    val last_watched: Long,
    val completed: Boolean = false,
) {
    fun valid(): Boolean =
        keyPattern.matches(title_key) && keyPattern.matches(episode_key) &&
            content_type in setOf("movie", "series") &&
            cleanLabel(title, 300) == title &&
            title.isNotBlank() && position_ms >= 0L && duration_ms > 0L &&
            position_ms <= duration_ms && duration_ms <= maxDuration &&
            last_watched > 0L &&
            (season == null || season in 0..10000) &&
            (episode == null || episode in 0..100000) &&
            (provider == null || cleanLabel(provider, 120) == provider) &&
            (episode_title == null || cleanLabel(episode_title, 200) == episode_title) &&
            (poster == null || publicArtwork(poster) == poster) &&
            (background == null || publicArtwork(background) == background)

    fun displayItem(): ContinueWatchingItem = WatchProgressEntry(
        contentType = content_type,
        parentMetaId = "cs3history:" + title_key,
        parentMetaType = content_type,
        videoId = "cs3history:" + episode_key,
        title = title, poster = poster, background = background,
        seasonNumber = season, episodeNumber = episode, episodeTitle = episode_title,
        lastPositionMs = position_ms, durationMs = duration_ms,
        lastUpdatedEpochMs = last_watched, isCompleted = completed,
    ).toContinueWatchingItem().let { item ->
        item.copy(subtitle = listOf(item.subtitle, provider.orEmpty(), "CS3 · synced history")
            .filter { it.isNotBlank() }.joinToString(" · "))
    }

    companion object {
        private val keyPattern = Regex("[0-9a-f]{64}")
        private const val maxDuration = 7L * 24 * 60 * 60 * 1000
        fun from(entry: WatchProgressEntry, scope: String? = null): Cs3HistoryRow? {
            val titleKey = Cs3HistoryIdentity.titleKey(entry.parentMetaId, scope) ?: return null
            val episodeKey = Cs3HistoryIdentity.episodeKey(entry.parentMetaId, entry.videoId, scope) ?: return null
            val title = cleanLabel(entry.title, 300) ?: return null
            if (entry.title == entry.parentMetaId || title.startsWith("cs3local:")) return null
            return Cs3HistoryRow(
                title_key = titleKey, episode_key = episodeKey, content_type = entry.contentType,
                title = title, poster = publicArtwork(entry.poster), background = publicArtwork(entry.background),
                provider = cleanLabel(entry.providerName, 120),
                season = entry.seasonNumber, episode = entry.episodeNumber,
                episode_title = cleanLabel(entry.episodeTitle, 200),
                position_ms = entry.lastPositionMs.coerceIn(0, entry.durationMs.coerceAtLeast(0)),
                duration_ms = entry.durationMs, last_watched = entry.lastUpdatedEpochMs,
                completed = entry.isEffectivelyCompleted,
            ).takeIf { it.valid() }
        }
    }
}

private fun cleanLabel(value: String?, max: Int): String? = value?.trim()?.take(max)
    ?.takeIf { it.isNotBlank() && it.none { ch -> ch.code < 32 || ch.code == 127 } &&
        !it.contains("://") && !it.startsWith("cs3local:") }

// Restrict to ordinary HTTPS image paths, never share query parameters or credentials.
private val artworkPattern = Regex("https://[A-Za-z0-9.-]+/[A-Za-z0-9_./%+~@!(),=-]+", RegexOption.IGNORE_CASE)
private val artworkHostPattern = Regex("[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
private val historyWhitespaceRegex = Regex("\\s+")
private fun publicArtwork(value: String?): String? = value?.takeIf {
    it.length <= 500 && artworkPattern.matches(it) &&
        artworkHostPattern.matches(it.substringAfter("://").substringBefore('/')) &&
        listOf(".local", ".internal", ".lan", ".localhost").none { suffix ->
            it.substringAfter("://").substringBefore('/').endsWith(suffix, ignoreCase = true)
        } &&
        !it.contains("token", ignoreCase = true) && !it.contains("secret", ignoreCase = true) &&
        !it.contains("signature", ignoreCase = true)
}

/** Merge display-only remote history at the Home UI boundary. Never mutate native progress or routes. */
internal fun mergeCs3HistoryItems(
    current: List<ContinueWatchingItem>,
    rows: List<Cs3HistoryRow>,
    localPlayable: Boolean,
    scope: String? = null,
    localLastWatched: ((ContinueWatchingItem) -> Long?)? = null,
    localHistory: ((ContinueWatchingItem) -> Cs3HistoryRow?)? = null,
): List<ContinueWatchingItem> {
    val latest = rows.filter { it.valid() }.groupBy { it.title_key }.mapValues { (_, group) ->
        group.maxWith(compareBy<Cs3HistoryRow> { it.last_watched }.thenBy { it.episode_key })
    }
    // Desktop-native routes cannot be opened on Android. Their private history
    // rows are displayed instead; never delete the underlying native progress.
    val native = if (localPlayable) current.filterNot { Cs3HistoryIdentity.isPorted(it.parentMetaId) } else current
    if (latest.isEmpty()) return native
    val represented = mutableSetOf<String>()
    val result = native.mapNotNull { item ->
        val key = Cs3HistoryIdentity.titleKey(item.parentMetaId, scope) ?: return@mapNotNull item
        val row = latest[key] ?: return@mapNotNull item
        val first = represented.add(key)
        if (localPlayable && (localLastWatched == null || (localLastWatched(item) ?: -1L) >= row.last_watched)) item
        else if (!first || row.completed) null else row.displayItem()
    }
    val extra = latest.values.filter { it.title_key !in represented && !it.completed }
        .sortedByDescending { it.last_watched }.map { it.displayItem() }
    val projected = extra + result
    // Legacy device-salted IDs can represent the same title/episode. Collapse only
    // corroborated metadata duplicates in the UI; nothing is deleted or rewritten.
    val byDisplay = latest.values.associateBy { "cs3history:" + it.episode_key }
    val groups = linkedMapOf<Cs3LegacyCardKey, Pair<Int, Cs3HistoryRow>>()
    val suppressed = mutableSetOf<Int>()
    projected.forEachIndexed { index, item ->
        val row = (if (Cs3HistoryIdentity.isDisplay(item.parentMetaId)) byDisplay[item.videoId] else localHistory?.invoke(item))
            ?.takeIf { it.valid() } ?: return@forEachIndexed
        val key = cs3LegacyCardKey(row.provider, row.title, row.content_type, row.season, row.episode, row.poster)
            ?: return@forEachIndexed
        val previous = groups[key]
        if (previous == null) groups[key] = index to row
        else {
            val priorIndex = previous.first
            val preferNew = row.last_watched > previous.second.last_watched ||
                (row.last_watched == previous.second.last_watched &&
                    !Cs3HistoryIdentity.isDisplay(item.parentMetaId) &&
                    Cs3HistoryIdentity.isDisplay(projected[priorIndex].parentMetaId))
            if (preferNew) {
                suppressed.add(priorIndex)
                groups[key] = index to row
            } else suppressed.add(index)
        }
    }
    return projected.filterIndexed { index, _ -> index !in suppressed }
}

// UI projection only. Keep separate providers and ambiguous editions selectable;
// collapse matching provider/episode copies without changing stored histories.
internal data class Cs3ContinueWatchingGroup(val members: List<ContinueWatchingItem>) {
    val representative: ContinueWatchingItem get() = members.first()
}

internal fun groupCs3ContinueWatching(
    items: List<ContinueWatchingItem>,
    entries: List<WatchProgressEntry>,
    rows: List<Cs3HistoryRow>,
): List<Cs3ContinueWatchingGroup> {
    val localTimes = HashMap<Pair<String, String>, Long>(entries.size)
    val localProviders = HashMap<Pair<String, String>, String>(entries.size)
    for (entry in entries) {
        val key = entry.parentMetaId to entry.videoId
        val prevTime = localTimes[key]
        if (prevTime == null || entry.lastUpdatedEpochMs > prevTime) {
            localTimes[key] = entry.lastUpdatedEpochMs
        }
        if (key !in localProviders) {
            entry.providerName?.let { localProviders[key] = it }
        }
    }
    val remoteTimes = HashMap<Pair<String, String>, Long>(rows.size)
    val remoteProviders = HashMap<Pair<String, String>, String>(rows.size)
    for (row in rows) {
        val key = ("cs3history:" + row.title_key) to ("cs3history:" + row.episode_key)
        val prevTime = remoteTimes[key]
        if (prevTime == null || row.last_watched > prevTime) {
            remoteTimes[key] = row.last_watched
        }
        if (key !in remoteProviders) {
            row.provider?.let { remoteProviders[key] = it }
        }
    }
    val groups = linkedMapOf<Any, MutableList<ContinueWatchingItem>>()
    items.forEachIndexed { index, item ->
        val cs3 = Cs3HistoryIdentity.isPorted(item.parentMetaId) ||
            Cs3HistoryIdentity.isLocal(item.parentMetaId) || Cs3HistoryIdentity.isDisplay(item.parentMetaId)
        val title = item.title.trim().replace(historyWhitespaceRegex, " ").lowercase()
        val canGroup = cs3 && !item.isNextUp && !item.isReleaseAlert &&
            title.isNotBlank() && !title.startsWith("cs3") &&
            ((item.parentMetaType == "series" && item.seasonNumber != null && item.episodeNumber != null) ||
                (item.parentMetaType == "movie" && item.seasonNumber == null && item.episodeNumber == null))
        val key: Any = if (canGroup) listOf(title, item.parentMetaType, item.seasonNumber, item.episodeNumber) else index
        groups.getOrPut(key) { mutableListOf() }.add(item)
    }
    fun timestamp(item: ContinueWatchingItem): Long {
        val key = item.parentMetaId to item.videoId
        return remoteTimes[key] ?: localTimes[key] ?: 0L
    }
    fun indexedProvider(item: ContinueWatchingItem): String? {
        val rawProvider = when {
            Cs3HistoryIdentity.isDisplay(item.parentMetaId) -> remoteProviders[item.parentMetaId to item.videoId]
            Cs3HistoryIdentity.isPorted(item.parentMetaId) -> item.parentMetaId.substringAfter(':').substringBefore(':')
            else -> localProviders[item.parentMetaId to item.videoId]
        }
        return normalizeCs3ProviderName(rawProvider)
    }
    return groups.values.map { members ->
        val sorted = members.sortedWith(compareByDescending<ContinueWatchingItem> { timestamp(it) }
            .thenBy { Cs3HistoryIdentity.isDisplay(it.parentMetaId) })
        val chosen = mutableListOf<Pair<ContinueWatchingItem, String?>>()
        for (item in sorted) {
            val provider = indexedProvider(item)
            val duplicate = provider != null && chosen.any { (prior, priorProvider) ->
                val sameProvider = priorProvider == provider
                val a = prior.durationMs
                val b = item.durationMs
                val compatibleDuration = a > 0L && b > 0L &&
                    kotlin.math.abs(a - b) <= (minOf(a, b) / 20).coerceIn(15_000L, 90_000L)
                sameProvider && compatibleDuration
            }
            if (!duplicate) chosen.add(item to provider)
        }
        Cs3ContinueWatchingGroup(chosen.map { it.first })
    }
}

private fun normalizeCs3ProviderName(provider: String?): String? =
    when (val normalized = provider?.trim()?.lowercase()?.replace(historyWhitespaceRegex, " ")) {
        "kkphim", "kk phim" -> "kkphim"
        "nguonc", "nguồn c", "nguon c" -> "nguonc"
        else -> normalized?.takeIf { it.isNotBlank() }
    }

private fun cs3ContinueWatchingProvider(
    item: ContinueWatchingItem, entries: List<WatchProgressEntry>, rows: List<Cs3HistoryRow>,
): String? {
    val provider = when {
        Cs3HistoryIdentity.isDisplay(item.parentMetaId) -> rows.firstOrNull {
            "cs3history:" + it.title_key == item.parentMetaId && "cs3history:" + it.episode_key == item.videoId
        }?.provider
        Cs3HistoryIdentity.isPorted(item.parentMetaId) -> item.parentMetaId.substringAfter(':').substringBefore(':')
        else -> entries.firstOrNull { it.parentMetaId == item.parentMetaId && it.videoId == item.videoId }?.providerName
    }
    return normalizeCs3ProviderName(provider)
}

internal fun cs3ContinueWatchingSource(
    item: ContinueWatchingItem, entries: List<WatchProgressEntry>, rows: List<Cs3HistoryRow>,
): String {
    val label = when (val provider = cs3ContinueWatchingProvider(item, entries, rows)) {
        "kkphim" -> "KKPhim"
        "nguonc" -> "NguonC"
        else -> provider ?: "CS3"
    }
    val origin = if (Cs3HistoryIdentity.isDisplay(item.parentMetaId) || Cs3HistoryIdentity.isLocal(item.parentMetaId))
        "Synced history" else "Saved history"
    return "$label · $origin"
}
