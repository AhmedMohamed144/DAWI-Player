package com.dawi.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val mediaKey: String,
    val queryHash: String,
    val source: String,
    val syncedLrc: String? = null,
    val plainLyrics: String? = null,
    val matchScore: Float,
    val language: String? = null,
    val fetchedAt: Long,
    val isNegative: Boolean,
    val userOffsetMs: Int = 0,
)
