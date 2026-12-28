package com.dawi.player.playback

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

    @Test
    fun selectionSharesActiveLineAndKaraokeProgress() {
        val lines = listOf(
            LyricLine(1_000, "One"),
            LyricLine(3_000, "Two"),
        )

        assertEquals(LyricSelection(0, lines[0], 0.5f), LrcLyrics.selection(lines, 2_000))
        assertEquals(LyricSelection(1, lines[1], 0f), LrcLyrics.selection(lines, 3_000))
    }

    @Test
    fun plainLyricsHaveNoActiveKaraokeProgress() {
        val lines = listOf(LyricLine(-1L, "One"), LyricLine(-1L, "Two"))

        assertEquals(LyricSelection(-1, null, 0f), LrcLyrics.selection(lines, 2_000))
    }
}
