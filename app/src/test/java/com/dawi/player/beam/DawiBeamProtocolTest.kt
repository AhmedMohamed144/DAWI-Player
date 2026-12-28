package com.dawi.player.beam

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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

    @Test
    fun discoveryPacketRoundTripsUnicodeAndRejectsInvalidPayloads() {
        val original = BeamDiscoveryAnnouncement(
            sessionId = "abc123def456",
            deviceName = "Ahmed's Galaxy A54",
            playlistName = "قرآنيات",
            trackCount = 12,
            port = 43521,
        )
        val encoded = DawiBeamProtocol.encodeDiscoveryPacket(original)
        assertEquals(original, DawiBeamProtocol.decodeDiscoveryPacket(encoded))
        assertNull(DawiBeamProtocol.decodeDiscoveryPacket("BAD\tDATA".toByteArray(Charsets.UTF_8)))
        assertNull(
            DawiBeamProtocol.decodeDiscoveryPacket(
                DawiBeamProtocol.encodeDiscoveryPacket(original.copy(port = 0)),
            ),
        )
    }

    @Test
    fun selectsLanOrHotspotAddressOverCellularAndVpn() {
        val candidates = listOf(
            NetworkAddressCandidate("rmnet_data0", "10.107.56.14"),
            NetworkAddressCandidate("tun0", "10.8.0.2"),
            NetworkAddressCandidate("wlan0", "192.168.1.42"),
        )
        assertEquals("192.168.1.42", DawiBeamNetwork.selectPreferredLanAddress(candidates)?.ipv4)

        val hotspotOnly = listOf(
            NetworkAddressCandidate("rmnet_data1", "10.107.56.88"),
            NetworkAddressCandidate("swlan0", "192.168.43.1"),
        )
        assertEquals("192.168.43.1", DawiBeamNetwork.selectPreferredLanAddress(hotspotOnly)?.ipv4)

        val cellularOnly = listOf(
            NetworkAddressCandidate("rmnet_data0", "10.107.56.14"),
            NetworkAddressCandidate("lo", "127.0.0.1", isLoopback = true),
            NetworkAddressCandidate("wlan0", "169.254.12.3", isLinkLocal = true),
        )
        assertNull(DawiBeamNetwork.selectPreferredLanAddress(cellularOnly))
        assertTrue(DawiBeamNetwork.isCellularInterfaceName("rmnet_data0"))
        assertFalse(DawiBeamNetwork.isCellularInterfaceName("wlan0"))
        assertTrue(DawiBeamNetwork.isPrivateIpv4("192.168.1.42"))
        assertFalse(DawiBeamNetwork.isPrivateIpv4("8.8.8.8"))
    }

    @Test
    fun computesTransferProgressForTrackAndByteWeightedStates() {
        val midTrack = DawiBeamClient.computeTransferProgress(
            completedTracks = 1,
            totalTracks = 4,
            currentFileName = "002.mp3",
            completedBytes = 1000L,
            currentTrackBytes = 500L,
            currentTrackExpectedBytes = 1000L,
            totalExpectedBytes = 4000L,
            isActiveTrack = true,
        )
        assertEquals(2, midTrack.currentIndex)
        assertEquals(4, midTrack.totalTracks)
        assertEquals("002.mp3", midTrack.currentFileName)
        assertEquals(0.375f, midTrack.fraction, 0.0001f)
        assertEquals(1500L, midTrack.bytesTransferred)
        assertEquals(4000L, midTrack.totalBytes)

        val unknownSize = DawiBeamClient.computeTransferProgress(
            completedTracks = 1,
            totalTracks = 2,
            currentFileName = "002.mp3",
            completedBytes = 0L,
            currentTrackBytes = 0L,
            currentTrackExpectedBytes = null,
            totalExpectedBytes = null,
            isActiveTrack = true,
        )
        assertEquals(2, unknownSize.currentIndex)
        assertEquals(0.5f, unknownSize.fraction, 0.0001f)
        assertNull(unknownSize.totalBytes)

        val finished = DawiBeamClient.computeTransferProgress(
            completedTracks = 2,
            totalTracks = 2,
            currentFileName = "002.mp3",
            completedBytes = 1800L,
            currentTrackBytes = 0L,
            currentTrackExpectedBytes = null,
            totalExpectedBytes = 2000L,
            isActiveTrack = false,
        )
        assertEquals(2, finished.currentIndex)
        assertEquals(1f, finished.fraction, 0.0001f)
    }

    @Test
    fun copyStreamStopsImmediatelyWhenCancelled() {
        val source = ByteArray(128 * 1024) { (it % 127).toByte() }
        val output = ByteArrayOutputStream()
        var cancel = false
        val progressEvents = mutableListOf<Long>()
        try {
            DawiBeamClient.copyStreamWithCancellation(
                input = ByteArrayInputStream(source),
                output = output,
                expectedBytes = source.size.toLong(),
                isCancelled = { cancel },
                onProgress = { bytes ->
                    progressEvents += bytes
                    if (bytes >= 64 * 1024L) cancel = true
                },
            )
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // Expected
        }
        assertTrue(output.size() < source.size)
        assertTrue(progressEvents.isNotEmpty())

        val completeOut = ByteArrayOutputStream()
        val copied = DawiBeamClient.copyStreamWithCancellation(
            input = ByteArrayInputStream(source),
            output = completeOut,
            expectedBytes = source.size.toLong(),
            isCancelled = { false },
        )
        assertEquals(source.size.toLong(), copied)
        assertEquals(source.size, completeOut.size())
    }
}
