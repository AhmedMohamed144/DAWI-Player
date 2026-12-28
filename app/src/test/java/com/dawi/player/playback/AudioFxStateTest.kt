package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFxStateTest {
    @Test
    fun normalizedClampsEffectValuesAndKeepsExactlyTenEqualizerBands() {
        val normalized = AudioFxState(
            preset = "not-a-preset",
            bandLevelsDb = listOf(-99, 99),
            bassStrength = 2_000,
            reverbStrength = -10,
            virtualizerStrength = -1,
            volumeBoostPercent = 500,
        ).normalized()

        assertEquals("Normal", normalized.preset)
        assertEquals(listOf(-15, 15, 0, 0, 0, 0, 0, 0, 0, 0), normalized.bandLevelsDb)
        assertEquals(1000, normalized.bassStrength)
        assertEquals(0, normalized.reverbStrength)
        assertEquals(0, normalized.virtualizerStrength)
        assertEquals(300, normalized.volumeBoostPercent)
    }

    @Test
    fun normalizedRetainsSupportedPresetAndClampsLowerBounds() {
        val normalized = AudioFxState(
            preset = "Rock",
            bandLevelsDb = List(12) { it - 6 },
            bassStrength = -1,
            reverbStrength = 150,
            virtualizerStrength = 1_500,
            volumeBoostPercent = 50,
        ).normalized()

        assertEquals("Rock", normalized.preset)
        assertEquals(10, normalized.bandLevelsDb.size)
        assertEquals(0, normalized.bassStrength)
        assertEquals(100, normalized.reverbStrength)
        assertEquals(1000, normalized.virtualizerStrength)
        assertEquals(100, normalized.volumeBoostPercent)
    }
}
