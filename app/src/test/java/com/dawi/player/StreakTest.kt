package com.dawi.player

import com.dawi.player.stats.StreakRules
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    @Test fun consecutiveDays() = assertEquals(3, StreakRules.currentStreak(setOf(20261217, 20261218, 20261219), 20261219, 20261218))
    @Test fun yesterdayGrace() = assertEquals(2, StreakRules.currentStreak(setOf(20261217, 20261218), 20261219, 20261218))
    @Test fun gapResets() = assertEquals(0, StreakRules.currentStreak(setOf(20261210), 20261219, 20261218))
}
