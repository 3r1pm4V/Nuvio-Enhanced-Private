package com.nuvio.app.features.cloudstream

// Do not strip accents, punctuation, or infer numbers from episode order.
internal fun cs3ResumeLabel(value: String): String = value.trim().replace(Regex("\\s+"), " ").lowercase()

internal fun cs3ResumeEpisodeMatches(
    expectedSeason: Int?, expectedEpisode: Int?, actualSeason: Int?, actualEpisode: Int?, explicit: Boolean,
): Boolean = explicit && expectedSeason != null && expectedEpisode != null &&
    expectedSeason == actualSeason && expectedEpisode == actualEpisode

// A confirmed history choice is authoritative until a new local playback update.
// Never compare positions: seeking backward is legitimate.
internal fun cs3UseConfirmedResume(confirmedAt: Long?, localUpdatedAt: Long?): Boolean =
    confirmedAt != null && (localUpdatedAt == null || localUpdatedAt <= confirmedAt)
