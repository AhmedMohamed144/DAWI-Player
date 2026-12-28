package com.dawi.player

import com.dawi.player.stats.MemoriesDemo
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoriesDemoDeterminismTest {
    @Test fun sameSeedIdentical() = assertEquals(MemoriesDemo.build(144), MemoriesDemo.build(144))
}
