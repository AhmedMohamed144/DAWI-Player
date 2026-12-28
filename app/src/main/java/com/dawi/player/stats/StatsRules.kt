package com.dawi.player.stats

import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object StreakRules {
    fun distinctDayCount(dayKeys: Collection<Int>): Int = dayKeys.toSet().size

    fun currentStreak(dayKeys: Collection<Int>, todayKey: Int, yesterdayKey: Int): Int {
        val days = dayKeys.toSet()
        var cursor = if (todayKey in days) todayKey else if (yesterdayKey in days) yesterdayKey else return 0
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = previousDayKey(cursor)
        }
        return streak
    }

    fun previousDayKey(dayKey: Int): Int {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, dayKey / 10000)
        calendar.set(Calendar.MONTH, (dayKey / 100) % 100 - 1)
        calendar.set(Calendar.DAY_OF_MONTH, dayKey % 100)
        calendar.set(Calendar.HOUR_OF_DAY, 12)
        calendar.add(Calendar.DAY_OF_MONTH, -1)
        return calendar.get(Calendar.YEAR) * 10000 +
            (calendar.get(Calendar.MONTH) + 1) * 100 +
            calendar.get(Calendar.DAY_OF_MONTH)
    }
}

object ForgottenGemsRules {
    fun forgottenGems(
        dateAddedMs: Long,
        playCount: Int,
        lastPlayedAt: Long?,
        nowMs: Long,
    ): Boolean {
        if (dateAddedMs <= 0L) return false
        val thirtyDays = TimeUnit.DAYS.toMillis(30)
        val fortyFiveDays = TimeUnit.DAYS.toMillis(45)
        val addedOld = nowMs - dateAddedMs > thirtyDays
        val neverOrOld = lastPlayedAt == null || nowMs - lastPlayedAt > fortyFiveDays
        return addedOld && playCount <= 1 && neverOrOld
    }
}
