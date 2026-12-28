package com.dawi.player

import com.dawi.player.stats.ForgottenGemsRules
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForgottenGemsTest {
    private val now = TimeUnit.DAYS.toMillis(100)
    @Test fun exactlyThirtyNotForgotten() = assertFalse(ForgottenGemsRules.forgottenGems(now - TimeUnit.DAYS.toMillis(30), 0, null, now))
    @Test fun oldAndUnplayedIsGem() = assertTrue(ForgottenGemsRules.forgottenGems(now - TimeUnit.DAYS.toMillis(31), 1, null, now))
    @Test fun recentlyPlayedNotGem() = assertFalse(ForgottenGemsRules.forgottenGems(now - TimeUnit.DAYS.toMillis(31), 1, now - TimeUnit.DAYS.toMillis(44), now))
}
