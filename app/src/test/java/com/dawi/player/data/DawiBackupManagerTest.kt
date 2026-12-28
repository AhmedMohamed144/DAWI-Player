package com.dawi.player.data

import com.dawi.player.playback.AudioFxState
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DawiBackupManagerTest {
    @Test
    fun jsonRoundTripPreservesAllBackupSections() {
        val backup = DawiBackup(
            createdAtMs = 1234L,
            playlists = listOf(
                BackupPlaylist(
                    id = 42L,
                    name = "Road trip",
                    createdAt = 100L,
                    tracks = listOf(BackupPlaylistTrack(9L, "content://music/9", "Song", "Artist", 50_000L, 0)),
                ),
            ),
            trackStats = listOf(TrackStatsEntity("9", playCount = 8, isFavorite = true)),
            playEvents = listOf(
                PlayEventEntity(
                    id = 3L,
                    mediaKey = "9",
                    title = "Song",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 50_000L,
                    listenedMs = 40_000L,
                    startedAt = 200L,
                    dayKey = 20260101,
                    hourOfDay = 8,
                    dayOfWeek = 4,
                    counted = true,
                    skipped = false,
                ),
            ),
            profile = BackupProfile("DAWI", "Female", "files/profile/avatar.jpg", "Rook"),
            settings = BackupSettings(
                theme = "DawiRose",
                themeMode = "Dark",
                appIconIndex = 8,
                syncIconWithTheme = true,
                locale = "ar",
                arabicLanguage = true,
                playbackSpeed = 1.25f,
                playbackPitch = 0.9f,
                linkPitchToSpeed = true,
            ),
            audioFx = AudioFxState(
                preset = "Jazz",
                bandLevelsDb = List(10) { it - 5 },
                bassEnabled = true,
                bassStrength = 800,
                reverbEnabled = true,
                reverbStrength = 40,
                virtualizerEnabled = true,
                virtualizerStrength = 700,
                volumeBoostPercent = 220,
            ),
        )

        val decoded = DawiBackupManager.decode(DawiBackupManager.encode(backup))

        assertEquals(backup.playlists, decoded.playlists)
        assertEquals(backup.trackStats, decoded.trackStats)
        assertEquals(backup.playEvents, decoded.playEvents)
        assertEquals(backup.profile, decoded.profile)
        assertEquals(backup.settings, decoded.settings)
        assertEquals(backup.audioFx, decoded.audioFx)
        assertEquals(DawiBackupSummary(1, 1, 1, 1), decoded.summary())
    }

    @Test
    fun decoderAcceptsOlderMinimalSchemaAndUnknownFields() {
        val decoded = DawiBackupManager.decode(
            """{"schemaVersion":1,"futureField":{"ignored":true},"settings":{"playbackSpeed":9}}""",
        )

        assertEquals(1, decoded.schemaVersion)
        assertEquals(3f, decoded.settings.playbackSpeed)
        assertTrue(decoded.playlists.isEmpty())
        assertEquals("Normal", decoded.audioFx.preset)
        assertNull(decoded.profile.avatarRef)
    }

    @Test(expected = JSONException::class)
    fun decoderRejectsUnsupportedFutureSchema() {
        DawiBackupManager.decode("""{"schemaVersion":999}""")
    }
}
