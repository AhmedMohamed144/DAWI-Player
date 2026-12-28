package com.dawi.player.playback

import kotlin.math.ln
import kotlin.math.pow

object PlaybackTuningRules {
    fun speed(value: Float): Float = value.takeIf(Float::isFinite)?.coerceIn(0.25f, 3f) ?: 1f

    fun pitch(value: Float): Float = value.takeIf(Float::isFinite)?.coerceIn(0.5f, 2f) ?: 1f

    fun pitchMultiplier(semitones: Float): Float {
        val boundedSemitones = semitones.takeIf(Float::isFinite)?.coerceIn(-12f, 12f) ?: 0f
        return 2.0.pow(boundedSemitones.toDouble() / 12.0).toFloat()
    }

    fun semitonesForRatio(ratio: Float): Float =
        (12f * ln(speed(ratio)) / ln(2f)).coerceIn(-12f, 12f)

    fun tuning(speed: Float, pitchSemitones: Float, linked: Boolean): PlaybackTuning {
        val normalizedSpeed = speed(speed)
        val semitones = if (linked) semitonesForRatio(normalizedSpeed) else pitchSemitones
        return PlaybackTuning(
            speed = normalizedSpeed,
            pitch = pitchMultiplier(semitones),
            linkPitchToSpeed = linked,
        ).normalized()
    }

    fun reset() = PlaybackTuning()
}
