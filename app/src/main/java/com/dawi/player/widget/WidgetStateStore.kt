package com.dawi.player.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.util.Log
import android.net.Uri
import android.util.AtomicFile
import android.os.Build
import android.util.Size
import android.provider.MediaStore
import android.content.ContentUris
import androidx.compose.ui.graphics.toArgb
import com.dawi.player.library.MediaEntry
import com.dawi.player.ui.theme.PulsePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class WidgetState(
    val title: String = "DAWI",
    val artist: String = "Tap to listen",
    val container: Int = android.graphics.Color.rgb(22, 13, 51),
    val primary: Int = android.graphics.Color.rgb(47, 247, 181),
    val onContainer: Int = android.graphics.Color.WHITE,
    val progress: Int = android.graphics.Color.rgb(47, 247, 181),
    val dark: Boolean = true,
    val glassy: Boolean = false,
    val playing: Boolean = false,
    val favorite: Boolean = false,
    val shuffleModeEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 1L,
)

object WidgetStateStore {
    private const val PREFERENCES = "dawi_widget_state"

    fun read(context: Context): WidgetState {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        return WidgetState(
            title = prefs.getString("title", "DAWI").orEmpty(),
            artist = prefs.getString("artist", "Tap to listen").orEmpty(),
            container = prefs.getInt("container", WidgetState().container),
            primary = prefs.getInt("primary", WidgetState().primary),
            onContainer = prefs.getInt("on_container", WidgetState().onContainer),
            progress = prefs.getInt("progress", WidgetState().progress),
            dark = prefs.getBoolean("dark", true),
            glassy = prefs.getBoolean("glassy", false),
            playing = prefs.getBoolean("playing", false),
            favorite = prefs.getBoolean("favorite", false),
            shuffleModeEnabled = prefs.getBoolean("shuffle", false),
            repeatMode = prefs.getInt("repeat_mode", 0).coerceIn(0, 2),
            positionMs = prefs.getLong("position", 0L),
            durationMs = prefs.getLong("duration", 1L).coerceAtLeast(1L),
        )
    }

    suspend fun updateFromApp(
        context: Context,
        entry: MediaEntry?,
        palette: PulsePalette,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
        favorite: Boolean,
        glassy: Boolean,
    ) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val previousKey = prefs.getString("media_key", null)
        val sourceSignature = entry?.let {
            val path = it.customCoverPath ?: it.albumCoverPath
            if (path == null) "none" else {
                val file = File(path)
                "file:${file.absolutePath}:${file.length()}:${file.lastModified()}"
            }
        } ?: "none"
        val artworkSignature = WidgetArtworkPolicy.cacheSignature(
            mediaKey = entry?.mediaKey,
            trackUri = entry?.uri?.toString(),
            artworkSignature = sourceSignature,
        )
        val previousSignature = prefs.getString("artwork_signature", null)
        val editor = prefs.edit()
            .putString("media_key", entry?.mediaKey)
            .putString("artwork_signature", artworkSignature)
            .putString("title", entry?.title?.takeIf(String::isNotBlank) ?: "DAWI")
            .putString("artist", entry?.artist?.takeIf(String::isNotBlank) ?: "Tap to listen")
            .putInt(
                "container",
                if (glassy) palette.surface.copy(alpha = 0.88f).toArgb() else palette.surface.toArgb(),
            )
            .putInt("primary", palette.primary.toArgb())
            .putInt("on_container", palette.textPrimary.toArgb())
            .putInt("progress", palette.primary.toArgb())
            .putBoolean("dark", !palette.isLight)
            .putBoolean("glassy", glassy)
            .putBoolean("playing", playing)
            .putLong("position", positionMs.coerceAtLeast(0L))
            .putLong("duration", durationMs.coerceAtLeast(1L))
            .putBoolean("favorite", favorite)
        if (entry != null) {
            val artwork = readArtworkSafely(context, entry)
            if (artwork != null || previousKey != entry.mediaKey || previousSignature != artworkSignature) {
                try {
                    saveArtwork(context, artwork)
                } catch (error: Exception) {
                    Log.w("DAWI_WIDGET", "Could not persist widget artwork for ${entry.mediaKey}", error)
                }
            }
        } else {
            val file = artworkFile(context)
            if (file.exists() && !file.delete()) {
                Log.w("DAWI_WIDGET", "Could not remove stale widget artwork.")
            }
        }
        editor.apply()
        DawiWidgetProvider.refreshAll(context)
    }

    fun setPlayback(context: Context, playing: Boolean, positionMs: Long, durationMs: Long) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putBoolean("playing", playing)
            .putLong("position", positionMs.coerceAtLeast(0L))
            .putLong("duration", durationMs.coerceAtLeast(1L))
            .apply()
    }

    fun updatePlayback(context: Context, playing: Boolean, positionMs: Long, durationMs: Long) {
        setPlayback(context, playing, positionMs, durationMs)
        DawiWidgetProvider.refreshAll(context)
    }

    fun updateServicePlayback(
        context: Context,
        mediaKey: String?,
        title: String,
        artist: String,
        album: String,
        uri: Uri?,
        artworkUri: Uri? = null,
        artworkData: ByteArray? = null,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffleModeEnabled: Boolean,
        repeatMode: Int,
    ) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val isNewTrack = prefs.getString("media_key", null) != mediaKey
        val sourceSignature = artworkUri?.takeIf { it.scheme == "file" }?.let { "file:${it.path}" }
            ?: WidgetArtworkPolicy.bytesSignature(artworkData)
            ?: artworkUri?.let { "uri:$it" }
            ?: "none"
        val artworkSignature = WidgetArtworkPolicy.cacheSignature(
            mediaKey = mediaKey,
            trackUri = uri?.toString(),
            artworkSignature = sourceSignature,
        )
        val artworkChanged = prefs.getString("artwork_signature", null) != artworkSignature
        val editor = prefs.edit()
            .putString("media_key", mediaKey)
            .putString("artwork_signature", if (mediaKey == null) "none" else artworkSignature)
            .putBoolean("playing", playing)
            .putBoolean("shuffle", shuffleModeEnabled)
            .putInt("repeat_mode", repeatMode.coerceIn(0, 2))
            .putLong("position", positionMs.coerceAtLeast(0L))
            .putLong("duration", durationMs.coerceAtLeast(1L))
        if (WidgetArtworkPolicy.shouldReplaceArtwork(isNewTrack, artworkChanged, artworkFile(context).exists())) {
            val bitmap = if (mediaKey != null && uri != null) {
                val id = mediaKey.toLongOrNull() ?: 0L
                readArtworkSafely(
                    context,
                    MediaEntry(id, uri, title, artist, album, durationMs.coerceAtLeast(0L)),
                    artworkUri,
                    artworkData,
                )
            } else null
            try {
                saveArtwork(context, bitmap)
            } catch (error: Exception) {
                Log.w("DAWI_WIDGET", "Could not persist widget artwork for $mediaKey", error)
            }
        }
        if (mediaKey == null) {
            editor.putString("title", "DAWI").putString("artist", "Tap to listen")
        } else {
            val cleanTitle = title.trim().ifBlank { "DAWI" }
            val unknownArtist = artist.trim().let {
                if (it.isBlank() || it.equals("<unknown>", ignoreCase = true)) "Audio" else it
            }
            editor.putString("title", cleanTitle)
                .putString("artist", unknownArtist)
        }
        editor.apply()
        DawiWidgetProvider.refreshAll(context)
    }

    fun setFavorite(context: Context, favorite: Boolean) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite", favorite).apply()
    }

    fun artworkFile(context: Context): File = File(context.filesDir, "widgets/album-art.jpg")

    private fun readArtwork(
        context: Context,
        entry: MediaEntry,
        artworkUri: Uri? = null,
        artworkData: ByteArray? = null,
    ): Bitmap? {
        Log.d("DAWI_WIDGET", "Resolving artwork title=\"${entry.title}\" uri=${entry.uri} mediaKey=${entry.mediaKey}")
        listOfNotNull(entry.customCoverPath, entry.albumCoverPath).distinct().forEach { coverPath ->
            val bitmap = decodeScaledFile(coverPath)
            logArtworkResult("custom cover file $coverPath", entry, bitmap)?.let { return it }
        }

        if (artworkData != null) {
            logArtworkResult("embedded metadata bytes", entry, decodeScaledBytes(artworkData))?.let { return it }
        } else {
            logArtworkResult("embedded metadata bytes", entry, null)
        }
        if (artworkUri != null) {
            val artwork = if (artworkUri.scheme == "file") {
                artworkUri.path?.let(::decodeScaledFile)
            } else {
                decodeScaledUri(context, artworkUri)
            }
            logArtworkResult("metadata artwork URI $artworkUri", entry, artwork)?.let { return it }
        } else {
            logArtworkResult("metadata artwork URI", entry, null)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val albumId = try {
                context.contentResolver.query(
                    entry.uri,
                    arrayOf(MediaStore.Audio.Media.ALBUM_ID),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else null
                }
            } catch (error: Exception) {
                Log.d("DAWI_WIDGET", "MediaStore album lookup failed title=\"${entry.title}\" uri=${entry.uri}", error)
                null
            }
            if (albumId != null && albumId > 0L) {
                val albumUri = ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
                val thumbnail = loadThumbnailSafely(context, albumUri, "MediaStore album thumbnail", entry)
                logArtworkResult("MediaStore album thumbnail", entry, thumbnail)?.let { return scaleBitmap(it) }
            } else {
                Log.d("DAWI_WIDGET", "Artwork source failed: MediaStore album lookup title=\"${entry.title}\" uri=${entry.uri}")
            }
            val trackThumbnail = loadThumbnailSafely(context, entry.uri, "MediaStore track thumbnail", entry)
            logArtworkResult("MediaStore track thumbnail", entry, trackThumbnail)?.let { return scaleBitmap(it) }
        } else {
            Log.d("DAWI_WIDGET", "MediaStore thumbnails unavailable below API 29 for title=\"${entry.title}\" uri=${entry.uri}")
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, entry.uri)
            val embedded = retriever.embeddedPicture
            if (embedded != null) {
                logArtworkResult("MediaMetadataRetriever embedded picture", entry, decodeScaledBytes(embedded))?.let { return it }
            } else {
                logArtworkResult("MediaMetadataRetriever embedded picture", entry, null)
            }
            if (entry.isVideo) {
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { frame ->
                    logArtworkResult("MediaMetadataRetriever video frame", entry, frame)
                    return scaleBitmap(frame)
                }
            }
            Log.d("DAWI_WIDGET", "No artwork found title=\"${entry.title}\" uri=${entry.uri}; using ambient fallback.")
            null
        } catch (error: RuntimeException) {
            Log.w("DAWI_WIDGET", "MediaMetadataRetriever failed title=\"${entry.title}\" uri=${entry.uri}", error)
            null
        } finally {
            retriever.release()
        }
    }

    private fun readArtworkSafely(
        context: Context,
        entry: MediaEntry,
        artworkUri: Uri? = null,
        artworkData: ByteArray? = null,
    ): Bitmap? = try {
        readArtwork(context, entry, artworkUri, artworkData)
    } catch (error: Exception) {
        Log.w("DAWI_WIDGET", "Artwork resolution failed title=\"${entry.title}\" uri=${entry.uri}", error)
        null
    }

    private fun logArtworkResult(source: String, entry: MediaEntry, bitmap: Bitmap?): Bitmap? {
        if (bitmap == null) {
            Log.d("DAWI_WIDGET", "Artwork source failed: $source title=\"${entry.title}\" uri=${entry.uri}")
            return null
        }
        Log.d(
            "DAWI_WIDGET",
            "Artwork source succeeded: $source title=\"${entry.title}\" uri=${entry.uri} dimensions=${bitmap.width}x${bitmap.height}",
        )
        return bitmap
    }

    private fun loadThumbnailSafely(
        context: Context,
        uri: Uri,
        source: String,
        entry: MediaEntry,
    ): Bitmap? = try {
        context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
    } catch (error: Exception) {
        Log.d("DAWI_WIDGET", "$source failed title=\"${entry.title}\" uri=$uri", error)
        null
    }

    private fun decodeScaledStream(context: Context, uri: android.net.Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sample = WidgetArtworkPolicy.inSampleSize(bounds.outWidth, bounds.outHeight)
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            scaleBitmap(decoded)
        } catch (error: Exception) {
            Log.d("DAWI_WIDGET", "Content-stream artwork unavailable for $uri", error)
            null
        }
    }

    private fun decodeScaledUri(context: Context, uri: Uri): Bitmap? =
        decodeScaledStream(context, uri)

    private fun saveArtwork(context: Context, bitmap: Bitmap?) {
        val file = artworkFile(context)
        if (bitmap == null) {
            if (file.exists() && !file.delete()) throw java.io.IOException("Old widget artwork could not be removed.")
            return
        }
        val parent = file.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            bitmap.recycle()
            throw java.io.IOException("The widget artwork folder could not be created.")
        }
        val atomic = AtomicFile(file)
        var stream: FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)) {
                throw java.io.IOException("Album artwork could not be compressed.")
            }
            atomic.finishWrite(stream)
            stream = null
        } catch (error: java.io.IOException) {
            stream?.let(atomic::failWrite)
            throw error
        } catch (error: RuntimeException) {
            stream?.let(atomic::failWrite)
            throw error
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeScaledFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = WidgetArtworkPolicy.inSampleSize(bounds.outWidth, bounds.outHeight)
        val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return scaleBitmap(decoded)
    }

    private fun decodeScaledBytes(data: ByteArray): Bitmap? {
        if (data.size > MAX_EMBEDDED_ARTWORK_BYTES) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = WidgetArtworkPolicy.inSampleSize(bounds.outWidth, bounds.outHeight)
        val decoded = BitmapFactory.decodeByteArray(
            data,
            0,
            data.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        return scaleBitmap(decoded)
    }

    private fun scaleBitmap(bitmap: Bitmap): Bitmap {
        val scale = minOf(1f, 512f / maxOf(bitmap.width, bitmap.height))
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        if (width == bitmap.width && height == bitmap.height) return bitmap
        val scaled = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(scaled).drawBitmap(bitmap, null, android.graphics.Rect(0, 0, width, height), null)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private const val MAX_EMBEDDED_ARTWORK_BYTES = 12 * 1024 * 1024
}

internal object WidgetArtworkPolicy {
    const val MAX_DECODE_EDGE = 512
    val SOURCE_ORDER = listOf(
        "custom or album cover",
        "embedded metadata bytes",
        "metadata artwork URI",
        "MediaStore",
        "retriever",
        "ambient fallback",
    )

    fun inSampleSize(width: Int, height: Int, maxEdge: Int = MAX_DECODE_EDGE): Int {
        val longest = maxOf(width, height)
        if (longest <= 0) return 1
        var sample = 1
        while (longest / sample > maxEdge) sample *= 2
        return sample
    }

    fun shouldReplaceArtwork(isNewTrack: Boolean, artworkChanged: Boolean, fileExists: Boolean): Boolean =
        isNewTrack || artworkChanged || !fileExists

    fun cacheSignature(mediaKey: String?, trackUri: String?, artworkSignature: String): String =
        if (mediaKey == null) "none" else "track:$mediaKey|uri:${trackUri.orEmpty()}|art:$artworkSignature"

    fun bytesSignature(data: ByteArray?): String? {
        if (data == null) return null
        val digest = MessageDigest.getInstance("SHA-256").digest(data)
        return "bytes:" + digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }
}
