package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.details.groupedEpisodesForDisplay
import com.nuvio.app.features.details.sortedPlayableEpisodes
import kotlin.test.*

class CloudStreamEpisodeNormalizerTest {
    private fun item(type: CloudStreamTvType, episodes: List<CloudStreamEpisode>) =
        CloudStreamLoadItem("test-provider", "title-data", "Test title", type, episodes = episodes)

    @Test
    fun twentyEpisodesWithVietnameseLabelsAreNumberedAndNotCollapsed() {
        val raw = item(CloudStreamTvType.Movie, (20 downTo 1).map { CloudStreamEpisode("opaque-$it", "Tập $it") })
        val normalized = raw.normalizedEpisodeMetadata()
        val meta = normalized.toMetaDetails()
        assertEquals("series", meta.type)
        assertEquals((1..20).toList(), meta.videos.map { it.episode })
        assertTrue(meta.videos.all { it.season == 1 })
        assertEquals(20, meta.videos.map { it.id }.distinct().size)
        assertEquals(normalized, normalized.normalizedEpisodeMetadata())
    }

    @Test
    fun explicitSeasonAndNumbersWinAndUnrecognizedLabelsAreNotInvented() {
        val raw = item(CloudStreamTvType.TvSeries, listOf(
            CloudStreamEpisode("a", "Tập 99", 2, 3),
            CloudStreamEpisode("b", "S03E05"),
            CloudStreamEpisode("c", "A title with 1997"),
            CloudStreamEpisode("d", "Tập 7"),
            CloudStreamEpisode("e", "Special", 0, 0)
        ))
        val rows = raw.normalizedEpisodeMetadata().episodes
        assertEquals(3, rows[0].episode)
        assertEquals(2, rows[0].season)
        assertEquals(3, rows[1].season)
        assertEquals(5, rows[1].episode)
        assertNull(rows[2].episode)
        assertNull(rows[3].season)
        assertEquals(7, rows[3].episode)
        assertEquals(0, rows[4].season)
        assertEquals(0, rows[4].episode)
    }

    @Test
    fun genuinelySingleMovieRemainsMovieAndUnknownSeriesRowsRemainVisible() {
        val movie = item(CloudStreamTvType.Movie, emptyList())
        assertEquals(movie, movie.normalizedEpisodeMetadata())
        val meta = item(CloudStreamTvType.TvSeries, listOf(CloudStreamEpisode("a", "Intro"), CloudStreamEpisode("b", "Finale")))
            .normalizedEpisodeMetadata().toMetaDetails().copy(id = "cs3local:test")
        assertEquals(2, meta.groupedEpisodesForDisplay().values.flatten().size)
        assertEquals(2, meta.sortedPlayableEpisodes().size)
    }

    @Test
    fun existingUnnumberedRouteKeepsIdWhenUniqueEpisodeIsNormalized() {
        val routes = CloudStreamSessionRoutes
        try {
            routes.restore(17, { null }, { _, _ -> })
            val titleId = routes.register("test-provider", "title-data")
            val parent = requireNotNull(routes.resolve(titleId))
            val raw = item(CloudStreamTvType.TvSeries, listOf(CloudStreamEpisode("original", "Tập 2")))
            fun register(load: CloudStreamLoadItem) = routes.registerDetails(
                routes.sessionToken(), titleId, parent, load.toMetaDetails().videos, "series"
            ).single().id
            val oldId = register(raw)
            val normalized = raw.normalizedEpisodeMetadata()
            assertEquals(oldId, register(normalized))
            val refreshed = normalized.copy(episodes = listOf(normalized.episodes.single().copy(data = "fresh")))
            assertEquals(oldId, register(refreshed))
            assertEquals("fresh", refreshed.resolveSavedEpisode(requireNotNull(routes.resolve(oldId))))
        } finally { routes.clear() }
    }
}
