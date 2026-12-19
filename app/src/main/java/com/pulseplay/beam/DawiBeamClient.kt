package com.pulseplay.beam

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BeamImportResult(
    val manifest: BeamManifest,
    val orderedEntries: List<com.pulseplay.library.MediaEntry>,
    val bytesTransferred: Long,
    val coverBytes: ByteArray?,
)

object DawiBeamClient {
    suspend fun importPlaylist(
        context: Context,
        manifestUrl: String,
        fallbackCode: String?,
        localEntries: List<com.pulseplay.library.MediaEntry>,
    ): BeamImportResult = withContext(Dispatchers.IO) {
        val endpoint = DawiBeamProtocol.parseUri(manifestUrl)
            ?: throw IOException("Enter a valid DAWI Beam address.")
        require(endpoint.path == "/manifest") { "The DAWI Beam address must point to /manifest." }
        val auth = endpoint.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("token=") }
            ?.substringAfter('=')
            ?.takeIf(String::isNotBlank)
            ?: fallbackCode?.takeIf { it.matches(Regex("\\d{6}")) }?.let {
                "code=${URLEncoder.encode(it, "UTF-8")}"
            }
            ?: throw IOException("Enter the six-digit DAWI Beam code.")
        val manifest = readManifest(endpoint, auth)
        val coverBytes = manifest.coverBase64?.let { encoded ->
            require(encoded.length <= 12 * 1024 * 1024) { "The playlist cover is too large." }
            val decoded = try {
                android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
            } catch (error: IllegalArgumentException) {
                throw IOException("The playlist cover is invalid.", error)
            }
            require(decoded.size <= 8 * 1024 * 1024) { "The playlist cover is too large." }
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("The playlist cover is not a supported image.")
            }
            decoded
        }
        val localMatches = DawiBeamProtocol.deduplicateTracks(
            manifest.tracks,
            localEntries.map {
                LocalBeamTrack(it.id, it.title, it.artist, it.durationMs)
            },
        )
        val localById = localEntries.associateBy(com.pulseplay.library.MediaEntry::id)
        val ordered = ArrayList<com.pulseplay.library.MediaEntry>(manifest.tracks.size)
        var transferred = 0L
        localMatches.forEach { match ->
            val existing = match.localMediaId?.let(localById::get)
            if (existing != null) {
                ordered += existing
            } else {
                val imported = downloadTrack(context, endpoint, auth, match.remote)
                ordered += imported
                transferred += match.remote.sizeBytes.coerceAtLeast(0L)
            }
        }
        BeamImportResult(manifest, ordered, transferred, coverBytes)
    }

    private fun readManifest(endpoint: URI, auth: String): BeamManifest {
        val url = URL("${endpoint.scheme}://${endpoint.authority}/manifest?$auth")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 20_000
        connection.requestMethod = "GET"
        return try {
            if (connection.responseCode !in 200..299) {
                throw IOException("DAWI Beam returned HTTP ${connection.responseCode}.")
            }
            DawiBeamProtocol.decodeManifest(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadTrack(
        context: Context,
        endpoint: URI,
        auth: String,
        track: BeamTrack,
    ): com.pulseplay.library.MediaEntry {
        val name = track.displayName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "track-${track.index}.audio" }
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.TITLE, track.title)
            put(MediaStore.Audio.Media.ARTIST, track.artist)
            put(MediaStore.Audio.Media.ALBUM, track.album)
            put(MediaStore.Audio.Media.MIME_TYPE, track.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/DAWI Shared/")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val destination = context.contentResolver.insert(collection, values)
            ?: throw IOException("Android could not create the shared audio file.")
        val resourceUrl = URL(
            "${endpoint.scheme}://${endpoint.authority}/track/${track.index}?$auth",
        )
        val connection = resourceUrl.openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        connection.requestMethod = "GET"
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("DAWI Beam could not provide ${track.displayName}.")
            }
            val output = context.contentResolver.openOutputStream(destination, "w")
                ?: throw IOException("Android could not open the shared audio file.")
            connection.inputStream.use { input -> output.use { input.copyTo(it) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completed = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                if (context.contentResolver.update(destination, completed, null, null) <= 0) {
                    throw IOException("Android could not publish the downloaded audio file.")
                }
            }
        } catch (error: Exception) {
            context.contentResolver.delete(destination, null, null)
            throw error
        } finally {
            connection.disconnect()
        }
        return com.pulseplay.library.MediaEntry(
            id = ContentUris.parseId(destination),
            uri = destination,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = track.durationMs,
            relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Music/DAWI Shared/" else "",
            fileName = name,
            dateAddedSec = System.currentTimeMillis() / 1_000L,
        )
    }
}
