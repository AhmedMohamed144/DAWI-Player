package com.pulseplay.widget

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
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.PulsePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
        val editor = prefs.edit()
            .putString("media_key", entry?.mediaKey)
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
            val artwork = readArtwork(context, entry)
            if (artwork != null || previousKey != entry.mediaKey) {
                try {
                    saveArtwork(context, artwork)
                } catch (error: Exception) {
                    Log.w("DAWI_WIDGET", "Could not persist widget artwork for ${entry.mediaKey}", error)
                }
            }
        } else {
            artworkFile(context).delete()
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
        artworkData: ByteArray? = null,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffleModeEnabled: Boolean,
        repeatMode: Int,
    ) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val isNewTrack = prefs.getString("media_key", null) != mediaKey
        val editor = prefs.edit()
            .putString("media_key", mediaKey)
            .putBoolean("playing", playing)
            .putBoolean("shuffle", shuffleModeEnabled)
            .putInt("repeat_mode", repeatMode.coerceIn(0, 2))
            .putLong("position", positionMs.coerceAtLeast(0L))
            .putLong("duration", durationMs.coerceAtLeast(1L))
        if (isNewTrack || !artworkFile(context).exists()) {
            val bitmap = if (mediaKey != null && uri != null) {
                val id = mediaKey.toLongOrNull() ?: 0L
                readArtwork(
                    context,
                    MediaEntry(id, uri, title, artist, album, durationMs.coerceAtLeast(0L)),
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

    private fun readArtwork(context: Context, entry: MediaEntry, artworkData: ByteArray? = null): Bitmap? {
        val coverPath = entry.customCoverPath ?: entry.albumCoverPath
        if (coverPath != null) decodeScaledFile(coverPath)?.let {
            Log.i("DAWI_WIDGET", "Artwork source: custom cover for ${entry.mediaKey}")
            return it
        }
        artworkData?.let(::decodeScaledBytes)?.let {
            Log.i("DAWI_WIDGET", "Artwork source: embedded metadata bytes for ${entry.mediaKey}")
            return it
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val albumId = context.contentResolver.query(
                    entry.uri,
                    arrayOf(MediaStore.Audio.Media.ALBUM_ID),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else null
                }
                if (albumId != null && albumId > 0L) {
                    val albumUri = ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
                    context.contentResolver.loadThumbnail(albumUri, Size(512, 512), null)?.let {
                        Log.i("DAWI_WIDGET", "Artwork source: MediaStore album thumbnail for ${entry.mediaKey}")
                        return it
                    }
                }
                context.contentResolver.loadThumbnail(entry.uri, Size(512, 512), null)?.let {
                    Log.i("DAWI_WIDGET", "Artwork source: MediaStore track thumbnail for ${entry.mediaKey}")
                    return it
                }
            } catch (error: Exception) {
                Log.d("DAWI_WIDGET", "MediaStore artwork thumbnail unavailable for ${entry.mediaKey}", error)
            }
        }
        decodeScaledStream(context, entry.uri)?.let {
            Log.i("DAWI_WIDGET", "Artwork source: content stream for ${entry.mediaKey}")
            return it
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, entry.uri)
            retriever.embeddedPicture?.let(::decodeScaledBytes)?.also {
                Log.i("DAWI_WIDGET", "Artwork source: retriever embedded picture for ${entry.mediaKey}")
            } ?: if (entry.isVideo) {
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { frame ->
                    Log.i("DAWI_WIDGET", "Artwork source: video frame for ${entry.mediaKey}")
                    scaleBitmap(frame)
                }
            } else {
                Log.i("DAWI_WIDGET", "No artwork found for ${entry.mediaKey}; ambient fallback will be used.")
                null
            }
        } catch (error: RuntimeException) {
            Log.w("DawiWidgetState", "Could not read album artwork for widget", error)
            null
        } finally {
            retriever.release()
        }
    }

    private fun decodeScaledStream(context: Context, uri: android.net.Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            scaleBitmap(decoded)
        } catch (error: Exception) {
            Log.d("DAWI_WIDGET", "Content-stream artwork unavailable for $uri", error)
            null
        }
    }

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
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
        val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return scaleBitmap(decoded)
    }

    private fun decodeScaledBytes(data: ByteArray): Bitmap? {
        if (data.size > MAX_EMBEDDED_ARTWORK_BYTES) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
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
        val scaled = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(scaled).drawBitmap(bitmap, null, android.graphics.Rect(0, 0, width, height), null)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private const val MAX_EMBEDDED_ARTWORK_BYTES = 12 * 1024 * 1024
}
