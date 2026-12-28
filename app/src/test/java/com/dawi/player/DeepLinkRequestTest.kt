package com.dawi.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkRequestTest {
    @Test
    fun routesPlaylistTrackAndSurahUris() {
        assertEquals(
            DeepLinkTarget.Playlist("42"),
            DeepLinkRequest.parseUriString("dawi://playlist/42"),
        )
        assertEquals(
            DeepLinkTarget.Track("Evening Song"),
            DeepLinkRequest.parseUriString("dawi://track/Evening%20Song"),
        )
        assertEquals(
            DeepLinkTarget.Surah("Al-Baqarah"),
            DeepLinkRequest.parseUriString("dawi://surah/Al-Baqarah"),
        )
    }

    @Test
    fun rejectsEmptyAndOversizedTargets() {
        assertNull(DeepLinkRequest.parseUriString("dawi://track/"))
        assertNull(DeepLinkRequest.parseUriString("dawi://track/${"x".repeat(181)}"))
    }

    @Test
    fun supportsQueryStyleAndPlayerLinks() {
        assertEquals(
            DeepLinkTarget.Playlist("Mix"),
            DeepLinkRequest.parseUriString("dawi://open?playlist=Mix"),
        )
        assertEquals(
            DeepLinkTarget.NowPlaying,
            DeepLinkRequest.parseUriString("dawi://now-playing"),
        )
        assertEquals(
            DeepLinkTarget.Track("Evening Song"),
            DeepLinkRequest.parseUriString("https://dawi.app/track/Evening%20Song"),
        )
    }
}
