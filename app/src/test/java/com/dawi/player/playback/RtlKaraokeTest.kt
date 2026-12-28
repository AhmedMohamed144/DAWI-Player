package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class RtlKaraokeTest {
    @Test
    fun arabicLineRevealsFromTheRightInLtrLayout() {
        assertEquals(
            KaraokeRevealBounds(60f, 100f),
            RtlKaraoke.revealBounds(100f, 0.4f, layoutIsRtl = false, text = "مرحبا"),
        )
    }

    @Test
    fun englishLineRevealsFromTheLeftInLtrLayout() {
        assertEquals(
            KaraokeRevealBounds(0f, 40f),
            RtlKaraoke.revealBounds(100f, 0.4f, layoutIsRtl = false, text = "Hello"),
        )
    }

    @Test
    fun layoutDirectionAlsoControlsRevealAndProgressIsClamped() {
        assertEquals(
            KaraokeRevealBounds(0f, 100f),
            RtlKaraoke.revealBounds(100f, 2f, layoutIsRtl = true, text = "Hello"),
        )
    }
}
