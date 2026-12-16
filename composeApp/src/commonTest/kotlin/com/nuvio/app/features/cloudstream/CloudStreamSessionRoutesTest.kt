package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloudStreamSessionRoutesTest {
    @Test
    fun opaqueRouteRoundTripAndClear() {
        CloudStreamSessionRoutes.clear()
        val provider = "example-provider"
        val data = "https://example.invalid/film?token=test"
        try {
            val title = CloudStreamSessionRoutes.register(provider, data)
            val episode = CloudStreamSessionRoutes.register(provider, data, playbackOnly = true)
            assertTrue(CloudStreamSessionRoutes.isRoute(title))
            assertFalse(title.contains(data))
            assertFalse(title.contains(provider))
            assertEquals(title, CloudStreamSessionRoutes.register(provider, data))
            assertNotEquals(title, episode)
            assertEquals(CloudStreamSessionRoutes.Entry(provider, data, false), CloudStreamSessionRoutes.resolve(title))
            assertEquals(CloudStreamSessionRoutes.Entry(provider, data, true), CloudStreamSessionRoutes.resolve(episode))
        } finally {
            CloudStreamSessionRoutes.clear()
        }
        val unknown = "cs3local:unknown"
        assertNull(CloudStreamSessionRoutes.resolve(unknown))
        assertFalse(CloudStreamSessionRoutes.isRoute("tt1234567"))
    }
}
