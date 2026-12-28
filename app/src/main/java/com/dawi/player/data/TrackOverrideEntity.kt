package com.dawi.player.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_overrides")
data class TrackOverrideEntity(
    @PrimaryKey val mediaKey: String,
    val customTitle: String? = null,
    val customArtist: String? = null,
    val customAlbum: String? = null,
    val customCoverPath: String? = null,
    @ColumnInfo(defaultValue = "0") val isHidden: Boolean = false,
    val categoryOverride: String? = null,
    val updatedAt: Long,
)

@Entity(tableName = "album_overrides")
data class AlbumOverrideEntity(
    @PrimaryKey val albumKey: String,
    val customCoverPath: String? = null,
    val updatedAt: Long,
)

@Entity(tableName = "track_bookmarks")
data class TrackBookmarkEntity(
    @PrimaryKey val mediaKey: String,
    val resumePositionMs: Long = 0L,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val updatedAt: Long,
)
