package com.dawi.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_stats")
data class TrackStatsEntity(
    @PrimaryKey val mediaKey: String,
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val totalListenedMs: Long = 0,
    val lastPlayedAt: Long? = null,
    val firstPlayedAt: Long? = null,
    val dateAddedMs: Long = 0,
    val isFavorite: Boolean = false,
)
