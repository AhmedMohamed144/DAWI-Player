package com.dawi.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = PlaylistCategory.MUSIC.key,
    val coverStyle: String = PlaylistCoverStyle.MUSIC.key,
)

enum class PlaylistCategory(val key: String) {
    MUSIC("MUSIC"),
    QURAN("QURAN"),
    PODCAST("PODCAST"),
    LECTURE("LECTURE");

    companion object {
        fun hasPodcastConveniences(key: String): Boolean =
            entries.firstOrNull { it.key == key } in setOf(PODCAST, LECTURE)
    }
}

enum class PlaylistCoverStyle(val key: String) {
    MUSIC("MUSIC"),
    QURAN("QURAN"),
    PODCAST("PODCAST"),
    LECTURE("LECTURE"),
    HEART("HEART"),
    CRESCENT("CRESCENT"),
    WAVEFORM("WAVEFORM"),
    FIRE("FIRE"),
    CAR("CAR"),
    NIGHT("NIGHT"),
    STAR("STAR"),
    BOOK("BOOK"),
    MICROPHONE("MICROPHONE"),
}
