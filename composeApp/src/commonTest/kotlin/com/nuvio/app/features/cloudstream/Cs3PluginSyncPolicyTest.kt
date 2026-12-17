package com.nuvio.app.features.cloudstream

import kotlin.test.*

class Cs3PluginSyncPolicyTest {
    @Test fun onlyPublicLookingCredentialFreeHttpsPaths() {
        assertTrue(cs3SyncSafeRepo("https://example.org/repo.json"))
        assertFalse(cs3SyncSafeRepo("http://example.org/repo.json"))
        assertFalse(cs3SyncSafeRepo("https://example.org/repo.json?token=123"))
        assertFalse(cs3SyncSafeRepo("https://user:pass@example.org/repo.json"))
        assertFalse(cs3SyncSafeRepo("https://127.0.0.1/repo.json"))
        assertFalse(cs3SyncSafeRepo("https://example.local/repo.json"))
    }
    @Test fun requiresExactHashAndSafeName() {
        assertTrue(cs3SyncValidHash("sha256-" + "a".repeat(64)))
        assertFalse(cs3SyncValidHash("sha1-" + "a".repeat(40)))
        assertTrue(cs3SyncValidPluginName("Sample Plugin"))
        assertFalse(cs3SyncValidPluginName("bad#id"))
    }
    @Test fun duplicateKeyRequiresSameProviderEpisodeAndArtwork() {
        val key = cs3LegacyCardKey("Sample", "Phim Thử", "series", 1, 23, "https://example.org/a.jpg")
        assertNotNull(key)
        assertEquals(key, cs3LegacyCardKey("sample", "phim thử", "series", 1, 23, "https://example.org/a.jpg"))
        assertNotEquals(key, cs3LegacyCardKey("other", "Phim Thử", "series", 1, 23, "https://example.org/a.jpg"))
        assertNotEquals(key, cs3LegacyCardKey("Sample", "Phim Thử", "series", 1, 24, "https://example.org/a.jpg"))
        assertNull(cs3LegacyCardKey("Sample", "Phim Thử", "series", null, 23, "https://example.org/a.jpg"))
        assertNull(cs3LegacyCardKey("Sample", "Phim Thử", "series", 1, 23, null))
    }
}
