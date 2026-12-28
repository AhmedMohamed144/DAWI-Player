package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeBoosterRulesTest {
    @Test
    fun volumeUpOnlyBoostsAtSystemMaximumAndNeverExceedsThreeHundredPercent() {
        assertNull(VolumeBoosterRules.onVolumeUp(8, 10, 100))
        assertEquals(110, VolumeBoosterRules.onVolumeUp(10, 10, 100))
        assertEquals(300, VolumeBoosterRules.onVolumeUp(10, 10, 300))
        assertEquals(300, VolumeBoosterRules.stepUp(500))
    }

    @Test
    fun volumeDownConsumesBoostStepsUntilOneHundredBeforeSystemVolumeDrops() {
        assertEquals(190, VolumeBoosterRules.onVolumeDown(200))
        assertEquals(100, VolumeBoosterRules.onVolumeDown(110))
        assertNull(VolumeBoosterRules.onVolumeDown(100))
    }

    @Test
    fun heldVolumeKeysRepeatInTenPercentStepsWithinBounds() {
        var boost = 100
        repeat(24) {
            boost = VolumeBoosterRules.repeatStep(true, 10, 10, boost) ?: boost
        }
        assertEquals(300, boost)

        repeat(25) {
            boost = VolumeBoosterRules.repeatStep(false, 10, 10, boost) ?: boost
        }
        assertEquals(100, boost)
        assertEquals(VolumeBoosterRules.HOLD_REPEAT_INTERVAL_MS, 110L)
    }

    @Test
    fun externalVolumeDecreaseResetsBoostOnlyWhenSystemIsBelowMaximum() {
        assertEquals(100, VolumeBoosterRules.resetForExternalVolumeChange(180, 15, 14, 15))
        assertNull(VolumeBoosterRules.resetForExternalVolumeChange(180, 15, 15, 15))
        assertNull(VolumeBoosterRules.resetForExternalVolumeChange(100, 15, 14, 15))
        assertEquals(100, VolumeBoosterRules.resetForExternalVolumeChange(180, 14, 13, 15))
    }
}
