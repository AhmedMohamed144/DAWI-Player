package com.dawi.player.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "play_events",
    indices = [
        Index(value = ["startedAt"]),
        Index(value = ["mediaKey"]),
        Index(value = ["dayKey"]),
    ],
)
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaKey: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val listenedMs: Long,
    val startedAt: Long,
    val dayKey: Int,
    val hourOfDay: Int,
    val dayOfWeek: Int,
    val counted: Boolean,
    val skipped: Boolean,
)
