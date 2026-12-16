package com.nuvio.app.features.cloudstream

// Infer only explicit episode labels, never from URLs or arbitrary list positions.
// A provider's declared season/episode (including specials) takes precedence.
private val explicitEpisodeLabel = Regex(
    """(?i)^(?:(?:tập|tap|episode|ep\.?|e)\s*)?(\d{1,4})$"""
)
private val explicitSeasonEpisodeLabel = Regex("""(?i)^s(\d{1,3})\s*e(\d{1,4})$""")

internal fun CloudStreamLoadItem.normalizedEpisodeMetadata(): CloudStreamLoadItem {
    if (episodes.isEmpty()) return this
    val inferred = episodes.map { row ->
        val label = row.name.substringBefore(" · ").trim()
        val pair = explicitSeasonEpisodeLabel.matchEntire(label)
        val episodeNumber = pair?.groupValues?.get(2)?.toIntOrNull()
            ?: explicitEpisodeLabel.matchEntire(label)?.groupValues?.get(1)?.toIntOrNull()
        row.copy(
            season = row.season ?: pair?.groupValues?.get(1)?.toIntOrNull(),
            episode = row.episode ?: episodeNumber?.takeIf { it > 0 },
        )
    }
    val knownSeasons = inferred.mapNotNull { it.season }.toSet()
    // A seasonless list is treated as one season. Don't guess across multiple seasons.
    val singleSeason = if (knownSeasons.isEmpty() || knownSeasons == setOf(1)) 1 else null
    val normalized = inferred.map { row ->
        if (row.season == null && row.episode != null && singleSeason != null)
            row.copy(season = singleSeason)
        else row
    }
    return copy(
        type = if (type.nuvioType == "movie") CloudStreamTvType.TvSeries else type,
        episodes = normalized,
    )
}
