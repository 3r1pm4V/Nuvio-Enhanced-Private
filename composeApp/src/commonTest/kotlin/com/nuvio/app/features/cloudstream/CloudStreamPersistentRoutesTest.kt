package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.details.MetaVideo
import kotlin.test.*
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import com.nuvio.app.features.watchprogress.resolveIdentityForUpsert

class CloudStreamPersistentRoutesTest {
    @Test
    fun profileRestartRestoresParentAndEpisodeAndStableNumberedId() {
        val routes = CloudStreamSessionRoutes
        val disk = mutableMapOf<Int, String>()
        fun restore(profile: Int) = routes.restore(profile, { disk[it] }, { p, data -> disk[p] = data })
        try {
            restore(1)
            val id = routes.register("provider", "title-data")
            val title = requireNotNull(routes.resolve(id))
            val token = routes.sessionToken()
            val first = routes.registerDetails(token, id, title, listOf(
                MetaVideo(cloudStreamRouteId("provider", "episode-old"), "Episode", season = 1, episode = 2)
            ), "series").single().id
            assertFalse(first.contains("episode-old"))
            assertNotNull(disk[1])
            routes.clear()
            restore(1)
            assertEquals(title, routes.resolve(id))
            assertEquals(id, routes.register("provider", "title-data"))
            val saved = requireNotNull(routes.resolve(first))
            val loaded = CloudStreamLoadItem(
                providerId = "provider", data = "title-data", name = "Title",
                type = CloudStreamTvType.TvSeries,
                episodes = listOf(CloudStreamEpisode("episode-new", "Episode", 1, 2))
            )
            assertEquals("episode-new", loaded.resolveSavedEpisode(saved))
            val second = routes.registerDetails(routes.sessionToken(), id, title, listOf(
                MetaVideo(cloudStreamRouteId("provider", "episode-new"), "Episode", season = 1, episode = 2)
            ), "series").single().id
            assertEquals(first, second)
            restore(2)
            assertNull(routes.resolve(id))
            assertNotEquals(id, routes.register("provider", "title-data"))
            assertFails { routes.registerDetails(token, id, title, emptyList(), "movie") }
        } finally { routes.clear() }
    }

    @Test
    fun confirmedHistoryAliasPersistsAndIsScoped() {
        val routes = CloudStreamSessionRoutes
        val disk = mutableMapOf<Int, String>()
        fun restore() = routes.restore(1, { disk[it] }, { p, data -> disk[p] = data })
        try {
            restore()
            val scope = "a".repeat(64)
            val titleKey = "b".repeat(64)
            val episodeKey = "c".repeat(64)
            val id = routes.register("provider", "title")
            val video = routes.registerDetails(routes.sessionToken(), id, requireNotNull(routes.resolve(id)), listOf(
                MetaVideo(cloudStreamRouteId("provider", "episode"), "Episode", season = 1, episode = 2)
            ), "series").single().id
            assertTrue(routes.bindHistory(routes.sessionToken(), scope, id, video, titleKey, episodeKey))
            assertEquals(titleKey to episodeKey, routes.historyKeys(scope, id, video))
            assertEquals(null to null, routes.historyKeys("d".repeat(64), id, video))
            val oldToken = routes.sessionToken()
            routes.clear()
            restore()
            assertEquals(titleKey to episodeKey, routes.historyKeys(scope, id, video))
            assertFalse(routes.bindHistory(oldToken, scope, id, video, titleKey, episodeKey))
            assertFalse(routes.bindHistory(routes.sessionToken(), scope, id, video, titleKey, "d".repeat(64)))
            assertEquals(CloudStreamSessionRoutes.HistoryBindResult.CONFLICT,
                routes.bindHistoryResult(routes.sessionToken(), scope, id, video, titleKey, "d".repeat(64)))
            assertEquals(CloudStreamSessionRoutes.HistoryBindResult.FAILED,
                routes.bindHistoryResult(oldToken, scope, id, video, titleKey, episodeKey))
            assertEquals(titleKey to episodeKey, routes.historyKeys(scope, id, video))
            assertEquals(id, routes.register("provider", "title"))
            assertEquals(titleKey to episodeKey, routes.historyKeys(scope, id, video))
        } finally { routes.clear() }
    }

    @Test
    fun missingEpisodeNumbersDoNotMergeDistinctDirectProgress() {
        val row = WatchProgressEntry("series", "cs3local:parent", "series", "cs3local:episode1",
            "Title", lastPositionMs = 30_000L, durationMs = 120_000L, lastUpdatedEpochMs = 1L)
        val first = emptyList<WatchProgressEntry>().resolveIdentityForUpsert(row)
        val second = listOf(first).resolveIdentityForUpsert(row.copy(videoId = "cs3local:episode2"))
        assertEquals("cs3local:episode1", first.progressKey)
        assertEquals("cs3local:episode2", second.progressKey)
    }

    @Test
    fun ambiguousEpisodesAreNotReplacedByFirstMatch() {
        val entry = CloudStreamSessionRoutes.Entry("provider", "old", true, "parent", 1, 2, true)
        val item = CloudStreamLoadItem("provider", "title", "Title", CloudStreamTvType.TvSeries,
            episodes = listOf(CloudStreamEpisode("a", "A", 1, 2), CloudStreamEpisode("b", "B", 1, 2)))
        assertNull(item.resolveSavedEpisode(entry))
        assertNull(item.resolveSavedEpisode(entry.copy(numbered = false)))
        assertEquals("b", item.resolveSavedEpisode(entry.copy(numbered = false, data = "b")))
    }
}
