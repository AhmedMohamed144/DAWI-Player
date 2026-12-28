package com.dawi.player.library

import android.net.Uri
import java.security.MessageDigest
import java.util.Locale

data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val isVideo: Boolean = false,
    val relativePath: String = "",
    val dataPath: String = "",
    val fileName: String = "",
    val dateAddedSec: Long = 0L,
    val customCoverPath: String? = null,
    val albumCoverPath: String? = null,
    val originalAlbumKey: String? = null,
) {
    val mediaKey: String
        get() = if (id > 0L) id.toString() else stableFallbackMediaKey()

    private fun stableFallbackMediaKey(): String {
        val seed = "volume:$relativePath:$fileName"
        val digest = MessageDigest.getInstance("SHA-1").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.US, it) }
    }

    val durationLabel: String
        get() = formatClock(durationMs)

    fun displayTitle(fallback: String): String = title.trim().ifBlank { fallback }

    fun displayArtist(unknown: String): String =
        if (isUnknownSentinel(artist)) unknown else artist.trim()

    fun displayAlbum(unknown: String): String =
        if (isUnknownSentinel(album)) unknown else album.trim()

    fun libraryFolder(): String {
        val raw = relativePath.ifBlank {
            dataPath.replace('\\', '/').substringBeforeLast('/', "")
        }
        val segments = raw.replace('\\', '/')
            .trim('/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(fileName, ignoreCase = true) }
        return segments.lastOrNull()?.ifBlank { UNKNOWN_FOLDER } ?: UNKNOWN_FOLDER
    }
}

const val UNKNOWN_FOLDER = "Unknown folder"

fun formatClock(timeMs: Long): String {
    val seconds = timeMs.coerceAtLeast(0L) / 1_000
    return "%d:%02d".format(Locale.US, seconds / 60, seconds % 60)
}

fun isUnknownSentinel(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return true
    val stripped = trimmed.removePrefix("<").removeSuffix(">").trim()
    return stripped.equals("unknown", ignoreCase = true) ||
        trimmed.equals("<unknown>", ignoreCase = true)
}
