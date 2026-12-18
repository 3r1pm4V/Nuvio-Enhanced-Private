package com.nuvio.app.features.cloudstream
import kotlin.test.*
class Cs3ResumeMatchPolicyTest {
    @Test fun titleMatchingPreservesAccentsAndPunctuation() {
        assertEquals(cs3ResumeLabel("  Phim  Thử "), cs3ResumeLabel("phim thử"))
        assertNotEquals(cs3ResumeLabel("Phim Thử"), cs3ResumeLabel("Phim Thu"))
        assertNotEquals(cs3ResumeLabel("Phim 2"), cs3ResumeLabel("Phim"))
    }
    @Test fun episodeMatchRequiresExplicitExactNumbers() {
        assertTrue(cs3ResumeEpisodeMatches(1, 23, 1, 23, true))
        assertFalse(cs3ResumeEpisodeMatches(1, 23, 1, 23, false))
        assertFalse(cs3ResumeEpisodeMatches(1, 23, 2, 23, true))
        assertFalse(cs3ResumeEpisodeMatches(1, 23, 1, 22, true))
        assertFalse(cs3ResumeEpisodeMatches(null, 23, null, 23, true))
    }
    @Test fun confirmedHistoryWinsUntilNewLocalPlayback() {
        assertTrue(cs3UseConfirmedResume(1000L, 900L))
        assertTrue(cs3UseConfirmedResume(1000L, 1000L))
        assertTrue(cs3UseConfirmedResume(1000L, null))
        assertFalse(cs3UseConfirmedResume(1000L, 1001L))
        assertFalse(cs3UseConfirmedResume(null, 900L))
    }
}
