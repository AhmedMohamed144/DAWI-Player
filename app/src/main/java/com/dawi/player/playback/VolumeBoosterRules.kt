package com.dawi.player.playback

object VolumeBoosterRules {
    const val HOLD_REPEAT_INTERVAL_MS = 110L

    fun stepUp(percent: Int): Int = (percent.coerceIn(100, 300) + 10).coerceAtMost(300)

    fun stepDown(percent: Int): Int = (percent.coerceIn(100, 300) - 10).coerceAtLeast(100)

    fun repeatStep(
        volumeUp: Boolean,
        systemVolume: Int,
        systemMaximum: Int,
        boostPercent: Int,
    ): Int? = if (volumeUp) {
        onVolumeUp(systemVolume, systemMaximum, boostPercent)
    } else {
        onVolumeDown(boostPercent)
    }

    fun resetForExternalVolumeChange(
        boostPercent: Int,
        previousSystemVolume: Int,
        currentSystemVolume: Int,
        systemMaximum: Int,
    ): Int? = if (
        boostPercent > 100 &&
        currentSystemVolume < previousSystemVolume &&
        currentSystemVolume < systemMaximum
    ) {
        100
    } else {
        null
    }

    fun onVolumeUp(systemVolume: Int, systemMaximum: Int, boostPercent: Int): Int? {
        if (systemMaximum <= 0 || systemVolume < systemMaximum) return null
        return stepUp(boostPercent)
    }

    fun onVolumeDown(boostPercent: Int): Int? =
        stepDown(boostPercent).takeIf { boostPercent.coerceIn(100, 300) > 100 }
}
