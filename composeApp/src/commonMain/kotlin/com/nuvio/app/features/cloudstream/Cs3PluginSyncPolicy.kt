package com.nuvio.app.features.cloudstream

// Only credential-free public-looking HTTPS paths; user must still approve the actual repository.
internal fun cs3SyncSafeRepo(url: String): Boolean {
    if (url.length !in 15..500 || !Regex("https://[A-Za-z0-9.-]+/[A-Za-z0-9_./%+~@!=-]+").matches(url)) return false
    val host = url.substringAfter("https://").substringBefore('/').lowercase()
    return Regex("[a-z0-9.-]+\\.[a-z]{2,}").matches(host) &&
        listOf(".local", ".internal", ".lan", ".localhost").none { host.endsWith(it) } &&
        !url.contains("token", ignoreCase = true) && !url.contains("secret", ignoreCase = true) &&
        !url.contains("signature", ignoreCase = true) && !url.contains("/../") && !url.endsWith("/..")
}

internal fun cs3SyncValidPluginName(name: String): Boolean =
    name.length in 1..150 && name == name.trim() && name.none { it.code < 32 || it.code == 127 || it == '#' || it == '/' || it == '\\' }

internal fun cs3SyncValidHash(hash: String): Boolean = Regex("sha256-[0-9a-f]{64}").matches(hash)

internal data class Cs3LegacyCardKey(
    val provider: String, val title: String, val type: String, val season: Int?, val episode: Int?, val poster: String,
)

internal fun cs3LegacyCardKey(provider: String?, title: String, type: String, season: Int?, episode: Int?, poster: String?): Cs3LegacyCardKey? {
    if (provider.isNullOrBlank() || title.isBlank() || poster.isNullOrBlank()) return null
    if (type == "series" && (season == null || episode == null)) return null
    if (type == "movie" && (season != null || episode != null)) return null
    if (type != "movie" && type != "series") return null
    return Cs3LegacyCardKey(cs3ResumeLabel(provider), cs3ResumeLabel(title), type, season, episode, poster)
}
