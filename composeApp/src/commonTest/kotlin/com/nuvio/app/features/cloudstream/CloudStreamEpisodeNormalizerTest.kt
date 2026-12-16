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
        // CS3 numbers missing metadata by input order, not by possibly misleading labels.
        assertEquals((20 downTo 1).map { "opaque-$it" }, meta.videos.map { parseCloudStreamRouteId(it.id)?.data })
        assertEquals((1..20).map { "Episode $it" }, meta.videos.map { it.title })
        assertEquals(normalized, normalized.normalizedEpisodeMetadata())
    }

    @Test
    fun animeVariantLabelsRespectExplicitSeasonAndNumbers() {
        val raw = item(CloudStreamTvType.TvSeries, listOf(
            CloudStreamEpisode("a", "Tập 99", 2, 3),
            CloudStreamEpisode("b", "S03E05"),
            CloudStreamEpisode("c", "A title with 1997"),
            CloudStreamEpisode("d", "Tập 7"),
            CloudStreamEpisode("e", "Special", 0, 0)
        ))
        val rows = raw.normalizedEpisodeMetadata(animeResponse = true).episodes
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
    fun selectedOpaqueDataSurvivesReorderedProviderResponseWithoutGuessing() {
        val routes = CloudStreamSessionRoutes
        try {
            routes.restore(17, { null }, { _, _ -> })
            val titleId = routes.register("test-provider", "title-data")
            val parent = requireNotNull(routes.resolve(titleId))
            val token = routes.sessionToken()
            val raw = item(CloudStreamTvType.TvSeries, listOf(
                CloudStreamEpisode("actual-first", "Tập 9"),
                CloudStreamEpisode("actual-second", "Tập 1"),
            ))
            val normalized = raw.normalizedEpisodeMetadata()
            val mapped = routes.registerDetails(
                token, titleId, parent, normalized.toMetaDetails().videos, "series",
                inferredIds = normalized.episodes.mapTo(mutableSetOf()) {
                    cloudStreamRouteId(normalized.providerId, it.data)
                }, registryRevision = 4,
            )
            val firstId = mapped.first().id
            assertEquals("actual-first", routes.freshEpisodeData(firstId, token, 4))
            assertNull(routes.freshEpisodeData(firstId, token, 5))
            val saved = requireNotNull(routes.resolve(firstId))
            assertFalse(saved.numbered)
            val shuffled = raw.copy(episodes = raw.episodes.reversed()).normalizedEpisodeMetadata()
            assertEquals("actual-first", shuffled.resolveSavedEpisode(saved))
            val rotated = shuffled.copy(episodes = shuffled.episodes.map { it.copy(data = "new-" + it.data) })
            assertNull(rotated.resolveSavedEpisode(saved))
            // Older v4.1 routes may have classified an inferred number as reliable.
            assertNull(rotated.resolveSavedEpisode(saved.copy(numbered = true)))
        } finally { routes.clear() }
    }
}
