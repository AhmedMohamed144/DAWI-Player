package com.dawi.player

import com.dawi.player.data.PlayRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayCountRuleTest {
    @Test fun thirtyFiveSecondsCounts() = assertTrue(PlayRules.counted(35_000L, 180_000L))
    @Test fun tenSecondsSkips() {
        val counted = PlayRules.counted(10_000L, 180_000L)
        assertFalse(counted)
        assertTrue(PlayRules.skipped(10_000L, counted))
    }
    @Test fun underFiveIgnored() = assertFalse(PlayRules.shouldFlush(4_999L))
    @Test fun shortTrackOverHalfCounts() = assertTrue(PlayRules.counted(20_000L, 30_000L))
}
