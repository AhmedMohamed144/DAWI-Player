package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSessionRulesTest {
    @Test
    fun playlistProgressionStartsAtZeroButColdStartRestoresSavedPosition() {
        assertEquals(0L, PlaybackSessionRules.startPositionMs(isColdStartRestore = false, savedPositionMs = 52_000L))
        assertEquals(52_000L, PlaybackSessionRules.startPositionMs(isColdStartRestore = true, savedPositionMs = 52_000L))
    }

    @Test
    fun miniPlayerFallsBackToFirstLibraryTrackWhenNoTrackIsActiveOrRestored() {
        assertEquals(
            "first-library-track",
            PlaybackSessionRules.targetForMiniPlayer(
                activeTrackId = null,
                restoredTrackId = null,
                libraryTrackIds = listOf("first-library-track", "second-library-track"),
            ),
        )
    }
}
