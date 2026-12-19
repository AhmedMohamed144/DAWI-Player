package com.pulseplay.beam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DawiBeamProtocolTest {
    @Test
    fun parsesOnlySupportedHttpEndpoints() {
        val uri = DawiBeamProtocol.parseUri("http://192.168.1.7:43521/manifest?token=abc")
        assertNotNull(uri)
        assertEquals("/manifest", uri?.path)
        assertNotNull(DawiBeamProtocol.parseUri("http://192.168.1.7:43521/track/12"))
        assertNull(DawiBeamProtocol.parseUri("https://192.168.1.7:43521/manifest"))
        assertNull(DawiBeamProtocol.parseUri("http://192.168.1.7:43521/other"))
        assertNull(DawiBeamProtocol.parseUri("http://192.168.1.7/manifest"))
    }

    @Test
    fun normalizesManualIpPortAndManifestAddresses() {
        assertEquals(
            "http://192.168.1.7:43521/manifest",
            DawiBeamProtocol.normalizeManifestAddress("192.168.1.7:43521"),
        )
        assertEquals(
            "http://192.168.1.7:43521/manifest?token=abc",
            DawiBeamProtocol.normalizeManifestAddress("http://192.168.1.7:43521/?token=abc"),
        )
        assertNull(DawiBeamProtocol.normalizeManifestAddress("192.168.1.7"))
        assertNull(DawiBeamProtocol.normalizeManifestAddress("https://192.168.1.7:43521"))
    }

    @Test
    fun validatesTokensWithoutAcceptingMissingOrDifferentValues() {
        assertTrue(DawiBeamProtocol.isValidToken("secret", "secret"))
        assertFalse(DawiBeamProtocol.isValidToken("secret", "other"))
        assertFalse(DawiBeamProtocol.isValidToken("secret", null))
        assertFalse(DawiBeamProtocol.isValidToken("secret", ""))
    }

    @Test
    fun linksExistingTracksAndMatchesEachLocalTrackAtMostOnce() {
        val remote = listOf(
            BeamTrack(0, "Surah Al-Fatiha", "Reciter", "", 60_000, "audio/mpeg", "one.mp3"),
            BeamTrack(1, "Surah Al-Fatiha", "Reciter", "", 60_000, "audio/mpeg", "two.mp3"),
            BeamTrack(2, "Different", "Reciter", "", 90_000, "audio/mpeg", "three.mp3"),
        )
        val local = listOf(
            LocalBeamTrack(41, "surah al-fatiha", "RECITER", 61_000),
        )

        assertEquals(
            listOf(41L, null, null),
            DawiBeamProtocol.deduplicateTracks(remote, local).map(BeamTrackMatch::localMediaId),
        )
    }

    @Test
    fun manifestRoundTripsUnicodeAndOrderedTracks() {
        val original = BeamManifest(
            playlistName = "قرآنيات",
            coverBase64 = "Y292ZXI=",
            tracks = listOf(
                BeamTrack(0, "Al-Fatiha", "Reciter", "Quran", 123_000, "audio/mpeg", "001.mp3", sizeBytes = 99),
            ),
        )

        assertEquals(original, DawiBeamProtocol.decodeManifest(DawiBeamProtocol.encodeManifest(original)))
    }
}
