package com.pulseplay.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcLyricsTest {
    @Test
    fun parsesMultipleTimestampsAndOrdersLines() {
        val lines = LrcLyrics.parse(
            """
                [00:04.25]Second
                [00:01.2][00:02.30]First
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                LyricLine(1_200, "First"),
                LyricLine(2_300, "First"),
                LyricLine(4_250, "Second"),
            ),
            lines,
        )
    }

    @Test
    fun findsTheLastLineAtOrBeforePlaybackPosition() {
        val lines = listOf(
            LyricLine(1_000, "One"),
            LyricLine(2_500, "Two"),
        )

        assertEquals(0, LrcLyrics.activeLine(lines, 2_499))
        assertEquals(1, LrcLyrics.activeLine(lines, 2_500))
    }
}
