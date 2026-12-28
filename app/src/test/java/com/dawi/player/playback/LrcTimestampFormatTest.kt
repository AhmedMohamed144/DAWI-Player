package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcTimestampFormatTest {
    @Test
    fun formatsHundredthsAndPadsMinuteAndSecondFields() {
        assertEquals("[00:00.00]", LrcLyrics.formatTimestamp(0L))
        assertEquals("[01:02.34]", LrcLyrics.formatTimestamp(62_349L))
        assertEquals("[10:00.00]", LrcLyrics.formatTimestamp(600_000L))
    }

    @Test
    fun negativePositionFormatsAsZero() {
        assertEquals("[00:00.00]", LrcLyrics.formatTimestamp(-10L))
    }
}
