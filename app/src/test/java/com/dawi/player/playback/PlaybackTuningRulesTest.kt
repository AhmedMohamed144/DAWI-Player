package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTuningRulesTest {
    @Test
    fun tuningLimitsPitchAndPlaybackSpeedAndConvertsSemitones() {
        assertEquals(0.25f, PlaybackTuningRules.speed(0f))
        assertEquals(3f, PlaybackTuningRules.speed(4f))
        assertEquals(1f, PlaybackTuningRules.speed(Float.NaN))
        assertEquals(0.5f, PlaybackTuningRules.pitchMultiplier(-12f))
        assertEquals(2f, PlaybackTuningRules.pitchMultiplier(12f))
        assertEquals(1f, PlaybackTuningRules.pitchMultiplier(Float.NaN))
        assertEquals(0f, PlaybackTuningRules.semitonesForRatio(1f))
        assertEquals(12f, PlaybackTuningRules.semitonesForRatio(2f), 0.001f)
    }

    @Test
    fun normalizedTuningBuildsSafeLiveParametersAndResetRestoresDefaults() {
        val tuning = PlaybackTuning(speed = 1.5f, pitch = 0.75f, linkPitchToSpeed = false).normalized()
        val parameters = tuning.toPlaybackParameters()

        assertEquals(1.5f, parameters.speed)
        assertEquals(0.75f, parameters.pitch)
        assertEquals(2f, PlaybackTuning(pitch = 4f).normalized().pitch)
        assertEquals(1f, PlaybackTuning(speed = Float.NaN, pitch = Float.NaN).normalized().toPlaybackParameters().speed)
        assertEquals(1f, PlaybackTuning(speed = Float.NaN, pitch = Float.NaN).normalized().toPlaybackParameters().pitch)

        val reset = PlaybackTuningRules.reset()
        assertEquals(1f, reset.speed)
        assertEquals(1f, reset.pitch)
        assertEquals(false, reset.linkPitchToSpeed)
    }

    @Test
    fun linkedPitchUsesClampedSpeedAndSemitoneMappingIsReversible() {
        val tuning = PlaybackTuningRules.tuning(speed = 1.5f, pitchSemitones = -4f, linked = true)

        assertEquals(PlaybackTuningRules.pitchMultiplier(PlaybackTuningRules.semitonesForRatio(1.5f)), tuning.pitch)
        assertEquals(0f, PlaybackTuningRules.semitonesForRatio(PlaybackTuningRules.pitchMultiplier(0f)))
        assertEquals(12f, PlaybackTuningRules.semitonesForRatio(PlaybackTuningRules.pitchMultiplier(12f)), 0.001f)
    }
}
