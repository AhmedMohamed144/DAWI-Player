package com.dawi.player.data

import java.util.concurrent.TimeUnit

object SmartPlaylistRules {
    fun favorites(stats: List<TrackStatsEntity>): List<TrackStatsEntity> =
        stats.filter(TrackStatsEntity::isFavorite)

    fun recentlyPlayed(stats: List<TrackStatsEntity>): List<TrackStatsEntity> =
        stats.filter { it.lastPlayedAt != null }.sortedByDescending(TrackStatsEntity::lastPlayedAt).take(50)

    fun recentlyAdded(stats: List<TrackStatsEntity>, nowMs: Long): List<TrackStatsEntity> =
        stats.filter { it.dateAddedMs >= nowMs - TimeUnit.DAYS.toMillis(30) }
            .sortedByDescending(TrackStatsEntity::dateAddedMs)

    fun mostPlayed(stats: List<TrackStatsEntity>): List<TrackStatsEntity> =
        stats.sortedByDescending(TrackStatsEntity::playCount).take(50)

    fun forgottenGems(stats: List<TrackStatsEntity>, nowMs: Long): List<TrackStatsEntity> =
        stats.filter {
            it.dateAddedMs > 0 &&
                nowMs - it.dateAddedMs > TimeUnit.DAYS.toMillis(30) &&
                it.playCount <= 1 &&
                (it.lastPlayedAt == null || nowMs - it.lastPlayedAt!! > TimeUnit.DAYS.toMillis(45))
        }
}
