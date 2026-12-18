package com.pulseplay.library

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore

class LocalMediaRepository(private val resolver: ContentResolver) {
    fun songs(): List<MediaEntry> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
        )

        val cursor = resolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        ) ?: throw IllegalStateException("The audio media provider returned no cursor.")

        return cursor.use { mediaCursor ->
            val idColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            buildList {
                while (mediaCursor.moveToNext()) {
                    val id = mediaCursor.getLong(idColumn)
                    add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            title = mediaCursor.getString(titleColumn).orEmpty(),
                            artist = mediaCursor.getString(artistColumn).orEmpty(),
                            album = mediaCursor.getString(albumColumn).orEmpty(),
                            durationMs = mediaCursor.getLong(durationColumn),
                        ),
                    )
                }
            }
        }
    }

    fun videos(): List<MediaEntry> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
        )

        val cursor = resolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        ) ?: throw IllegalStateException("The video media provider returned no cursor.")

        return cursor.use { mediaCursor ->
            val idColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val durationColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            buildList {
                while (mediaCursor.moveToNext()) {
                    val id = mediaCursor.getLong(idColumn)
                    add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            title = mediaCursor.getString(titleColumn).orEmpty(),
                            artist = "On this device",
                            album = "",
                            durationMs = mediaCursor.getLong(durationColumn),
                            isVideo = true,
                        ),
                    )
                }
            }
        }
    }
}
