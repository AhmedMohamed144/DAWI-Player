package com.pulseplay.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.util.Log
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.ui.graphics.toArgb
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.PulsePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class WidgetState(
    val title: String = "DAWI",
    val artist: String = "Your music, at a glance",
    val container: Int = android.graphics.Color.rgb(24, 18, 54),
    val primary: Int = android.graphics.Color.rgb(47, 245, 168),
    val onContainer: Int = android.graphics.Color.WHITE,
    val progress: Int = android.graphics.Color.rgb(47, 245, 168),
    val dark: Boolean = true,
    val glassy: Boolean = false,
    val playing: Boolean = false,
    val favorite: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 1L,
)

object WidgetStateStore {
    private const val PREFERENCES = "dawi_widget_state"

    fun read(context: Context): WidgetState {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        return WidgetState(
            title = prefs.getString("title", "DAWI").orEmpty(),
            artist = prefs.getString("artist", "Your music, at a glance").orEmpty(),
            container = prefs.getInt("container", WidgetState().container),
            primary = prefs.getInt("primary", WidgetState().primary),
            onContainer = prefs.getInt("on_container", WidgetState().onContainer),
            progress = prefs.getInt("progress", WidgetState().progress),
            dark = prefs.getBoolean("dark", true),
            glassy = prefs.getBoolean("glassy", false),
            playing = prefs.getBoolean("playing", false),
            favorite = prefs.getBoolean("favorite", false),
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
        val editor = prefs.edit()
            .putString("media_key", entry?.mediaKey)
            .putString("title", entry?.title?.takeIf(String::isNotBlank) ?: "DAWI")
            .putString("artist", entry?.artist?.takeIf(String::isNotBlank) ?: "Your music, at a glance")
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
            saveArtwork(context, readArtwork(context, entry))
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
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val isNewTrack = prefs.getString("media_key", null) != mediaKey
        val editor = prefs.edit()
            .putString("media_key", mediaKey)
            .putBoolean("playing", playing)
            .putLong("position", positionMs.coerceAtLeast(0L))
            .putLong("duration", durationMs.coerceAtLeast(1L))
        if (isNewTrack) {
            val bitmap = if (mediaKey != null && uri != null) {
                val id = mediaKey.toLongOrNull() ?: 0L
                readArtwork(context, MediaEntry(id, uri, title, artist, album, durationMs.coerceAtLeast(0L)))
            } else null
            saveArtwork(context, bitmap)
            if (mediaKey == null) {
                editor.putString("title", "DAWI").putString("artist", "Your music, at a glance")
            } else {
                editor.putString("title", title.ifBlank { "DAWI" })
                    .putString("artist", artist.ifBlank { "Your music, at a glance" })
            }
        }
        editor.apply()
        DawiWidgetProvider.refreshAll(context)
    }

    fun setFavorite(context: Context, favorite: Boolean) {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite", favorite).apply()
    }

    fun artworkFile(context: Context): File = File(context.filesDir, "widgets/album-art.jpg")

    private fun readArtwork(context: Context, entry: MediaEntry): Bitmap? {
        val coverPath = entry.customCoverPath ?: entry.albumCoverPath
        if (coverPath != null) decodeScaledFile(coverPath)?.let { return it }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, entry.uri)
            retriever.embeddedPicture?.let(::decodeScaledBytes)
        } catch (error: RuntimeException) {
            Log.w("DawiWidgetState", "Could not read album artwork for widget", error)
            null
        } finally {
            retriever.release()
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
