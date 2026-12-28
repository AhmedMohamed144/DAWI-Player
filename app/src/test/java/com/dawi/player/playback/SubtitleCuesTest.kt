package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleCuesTest {
    @Test
    fun parsesSrtAndVttTimingAndText() {
        val srt = SubtitleCues.parse(
            SubtitleFormat.SRT,
            "1\n00:00:01,250 --> 00:00:02,500\n<i>Hello</i>\nworld",
        )
        val vtt = SubtitleCues.parse(
            SubtitleFormat.VTT,
            "WEBVTT\n\n00:00:03.000 --> 00:00:04.000\nA caption",
        )

        assertEquals(listOf(SubtitleCue(1_250L, 2_500L, "Hello\nworld")), srt)
        assertEquals(listOf(SubtitleCue(3_000L, 4_000L, "A caption")), vtt)
    }

    @Test
    fun parsesLrcAndAppliesPositiveAndNegativeOffsets() {
        val lrc = SubtitleCues.parse(
            SubtitleFormat.LRC,
            "[00:01.00]First\n[00:03.00]Second",
            offsetMs = 500L,
        )

        assertEquals(SubtitleCue(1_500L, 3_500L, "First"), SubtitleCues.active(lrc, 1_500L))

        val earlier = SubtitleCues.parse(
            SubtitleFormat.SRT,
            "00:00:00,250 --> 00:00:01,200\nCaption",
            offsetMs = -500L,
        )
        assertEquals(SubtitleCue(0L, 700L, "Caption"), SubtitleCues.active(earlier, 0L))
    }

    @Test
    fun offsetDropsCuesThatEndBeforePlaybackStarts() {
        val cues = listOf(SubtitleCue(100L, 300L, "Expired"))

        assertNull(SubtitleCues.active(cues, 0L, offsetMs = -500L))
    }
}
