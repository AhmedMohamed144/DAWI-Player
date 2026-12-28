package com.dawi.player.library

import android.content.ContentResolver
import android.content.ContentUris
import android.os.Build
import android.provider.MediaStore
import java.io.FileNotFoundException

data class LibraryFilter(
    val minDurationMs: Long = 30_000L,
    val excludeWhatsApp: Boolean = true,
    val excludeTelegram: Boolean = false,
    val hideWhatsAppVideos: Boolean = true,
    val hiddenFolders: Set<String> = emptySet(),
)

class LocalMediaRepository(private val resolver: ContentResolver) {
    fun songs(filter: LibraryFilter = LibraryFilter()): List<MediaEntry> =
        queryAudio().filter { it.passesLibrary(filter) }

    fun isAccessible(entry: MediaEntry): Boolean =
        try {
            resolver.openFileDescriptor(entry.uri, "r")?.use { true } ?: false
        } catch (_: FileNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }

    fun videos(filter: LibraryFilter = LibraryFilter()): List<MediaEntry> =
        queryVideo().filter { it.passesLibrary(filter) }

    private fun queryAudio(): List<MediaEntry> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= 29) add(MediaStore.Audio.Media.RELATIVE_PATH)
        }.toTypedArray()

        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.IS_TRASHED} = 0"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        }
        val cursor = resolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        ) ?: throw IllegalStateException("The audio media provider returned no cursor.")

        return cursor.use { mediaCursor ->
            val idColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateAddedColumn = mediaCursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val nameColumn = mediaCursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val dataColumn = mediaCursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relativeColumn = if (Build.VERSION.SDK_INT >= 29) {
                mediaCursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            buildList {
                while (mediaCursor.moveToNext()) {
                    val id = mediaCursor.getLong(idColumn)
                    add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            title = mediaCursor.stringAt(titleColumn),
                            artist = mediaCursor.stringAt(artistColumn),
                            album = mediaCursor.stringAt(albumColumn),
                            durationMs = mediaCursor.getLong(durationColumn),
                            dateAddedSec = mediaCursor.getLong(dateAddedColumn),
                            relativePath = mediaCursor.stringAt(relativeColumn),
                            dataPath = mediaCursor.stringAt(dataColumn),
                            fileName = mediaCursor.stringAt(nameColumn),
                        ),
                    )
                }
            }
        }
    }

    private fun queryVideo(): List<MediaEntry> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DATA)
            if (Build.VERSION.SDK_INT >= 29) add(MediaStore.Video.Media.RELATIVE_PATH)
        }.toTypedArray()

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
            val nameColumn = mediaCursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            val dataColumn = mediaCursor.getColumnIndex(MediaStore.Video.Media.DATA)
            val relativeColumn = if (Build.VERSION.SDK_INT >= 29) {
                mediaCursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                -1
            }
            buildList {
                while (mediaCursor.moveToNext()) {
                    val id = mediaCursor.getLong(idColumn)
                    add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            title = mediaCursor.stringAt(titleColumn),
                            artist = "On this device",
                            album = "",
                            durationMs = mediaCursor.getLong(durationColumn),
                            isVideo = true,
                            relativePath = mediaCursor.stringAt(relativeColumn),
                            dataPath = mediaCursor.stringAt(dataColumn),
                            fileName = mediaCursor.stringAt(nameColumn),
                        ),
                    )
                }
            }
        }
    }
}

fun MediaEntry.passesLibrary(filter: LibraryFilter, honorFolders: Boolean = true): Boolean {
    if (!isVideo && filter.minDurationMs > 0L && durationMs in 1 until filter.minDurationMs) return false
    val pathBlob = "${relativePath}\n${dataPath}".lowercase()
    val name = fileName.ifBlank { title }.lowercase()
    if (!isVideo && filter.excludeWhatsApp && isWhatsAppOrSystemClutter(pathBlob, name)) return false
    if (isVideo && filter.hideWhatsAppVideos && isWhatsAppVideo(pathBlob, name)) return false
    if (!isVideo && filter.excludeTelegram && isTelegramAudio(pathBlob, name)) return false
    if (honorFolders && !isVideo && libraryFolder() in filter.hiddenFolders) return false
    return true
}

private fun android.database.Cursor.stringAt(index: Int): String =
    if (index < 0) "" else getString(index).orEmpty()

private val systemFolders = setOf("call", "notifications", "alarms", "ringtones")

private fun isWhatsAppOrSystemClutter(pathBlob: String, fileName: String): Boolean {
    if (pathBlob.contains("whatsapp voice notes") ||
        pathBlob.contains("whatsapp audio") ||
        pathBlob.contains("com.whatsapp")
    ) {
        return true
    }
    val segments = pathBlob.replace('\\', '/').split('/').map { it.trim() }
    if (segments.any { it in systemFolders }) return true
    if (fileName.startsWith("ptt-") || fileName.contains("call")) return true
    return waAudioFile.containsMatchIn(fileName)
}

private fun isWhatsAppVideo(pathBlob: String, fileName: String): Boolean =
    pathBlob.contains("whatsapp video") || waVideoFile.containsMatchIn(fileName)

private fun isTelegramAudio(pathBlob: String, fileName: String): Boolean =
    pathBlob.contains("telegram") || pathBlob.contains("org.telegram") || fileName.contains("telegram")

private val waAudioFile = Regex("""aud-.+-wa""", RegexOption.IGNORE_CASE)
private val waVideoFile = Regex("""vid-.+-wa""", RegexOption.IGNORE_CASE)
