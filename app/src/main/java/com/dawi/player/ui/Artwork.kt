package com.dawi.player.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dawi.player.library.MediaEntry
import com.dawi.player.ui.theme.Elevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CoverPalette(val bitmap: Bitmap?, val accent: Color)

private val FallbackAccent = Color(0xFFE15A45)
private const val ARTWORK_MAX_EDGE = 512
private val coverCache = object : LruCache<String, CoverPalette>(4 * 1024) {
    override fun sizeOf(key: String, value: CoverPalette): Int =
        (value.bitmap?.allocationByteCount?.div(1024) ?: 1).coerceAtLeast(1)
}

@Composable
fun Artwork(
    entry: MediaEntry?,
    modifier: Modifier = Modifier,
    accent: Color = FallbackAccent,
    cornerRadius: Dp = 18.dp,
    onAccent: (Color) -> Unit = {},
) {
    val context = LocalContext.current
    val cacheKey = buildString {
        append(entry?.uri)
        listOfNotNull(entry?.customCoverPath, entry?.albumCoverPath).forEach { path ->
            val file = java.io.File(path)
            append(':').append(path).append(':').append(file.lastModified())
        }
        append(':').append(accent)
    }
    val cover by produceState(
        initialValue = CoverPalette(null, accent),
        key1 = cacheKey,
    ) {
        value = withContext(Dispatchers.IO) {
            coverCache.get(cacheKey) ?: loadCover(context, entry, accent).also {
                coverCache.put(cacheKey, it)
            }
        }
    }
    LaunchedEffect(cover.accent) { onAccent(cover.accent) }
    val bitmap = cover.bitmap
    val shape = if (cornerRadius <= 0.dp) RectangleShape else RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier.clip(shape)
            .background(Brush.linearGradient(listOf(cover.accent, cover.accent.copy(alpha = 0.35f), Elevated))),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = entry?.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = cover.accent,
                modifier = Modifier.fillMaxSize(0.42f),
            )
        }
    }
}

private fun loadCover(context: android.content.Context, entry: MediaEntry?, fallback: Color): CoverPalette {
    if (entry == null) return CoverPalette(null, fallback)
    listOfNotNull(entry.customCoverPath, entry.albumCoverPath).distinct().forEach { customPath ->
        val customFile = java.io.File(customPath)
        if (customFile.isFile) {
            val bitmap = BitmapFactory.decodeFile(customFile.absolutePath)?.scaledToArtworkBounds()
            if (bitmap != null) return CoverPalette(bitmap, bitmap.sampleAccent())
        }
    }
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, entry.uri)
        val bytes = retriever.embeddedPicture
        val bitmap = if (bytes != null) {
            decodeBounded(bytes)
        } else if (entry.isVideo) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    ARTWORK_MAX_EDGE,
                    ARTWORK_MAX_EDGE,
                )
            } else {
                retriever.getFrameAtTime(0L)?.scaledToArtworkBounds()
            }
        } else {
            null
        }
        CoverPalette(bitmap, bitmap?.sampleAccent() ?: fallback)
    } catch (error: IllegalArgumentException) {
        CoverPalette(null, fallback)
    } catch (error: SecurityException) {
        CoverPalette(null, fallback)
    } finally {
        retriever.release()
    }
}

private fun decodeBounded(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (
        bounds.outWidth / sampleSize > ARTWORK_MAX_EDGE ||
        bounds.outHeight / sampleSize > ARTWORK_MAX_EDGE
    ) {
        sampleSize *= 2
    }
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
    )?.scaledToArtworkBounds()
}

private fun Bitmap.scaledToArtworkBounds(): Bitmap {
    if (width <= ARTWORK_MAX_EDGE && height <= ARTWORK_MAX_EDGE) return this
    val scale = minOf(ARTWORK_MAX_EDGE / width.toFloat(), ARTWORK_MAX_EDGE / height.toFloat())
    val scaled = Bitmap.createScaledBitmap(this, (width * scale).toInt(), (height * scale).toInt(), true)
    if (scaled !== this) recycle()
    return scaled
}

private fun Bitmap.sampleAccent(): Color {
    val sampleWidth = 24.coerceAtMost(width)
    val sampleHeight = 24.coerceAtMost(height)
    val downscaled = Bitmap.createScaledBitmap(this, sampleWidth, sampleHeight, true)
    var redTotal = 0L
    var greenTotal = 0L
    var blueTotal = 0L
    var count = 0
    for (y in 0 until downscaled.height) {
        for (x in 0 until downscaled.width) {
            val pixel = downscaled.getPixel(x, y)
            val red = android.graphics.Color.red(pixel)
            val green = android.graphics.Color.green(pixel)
            val blue = android.graphics.Color.blue(pixel)
            val saturation = kotlin.math.max(red, kotlin.math.max(green, blue)) -
                kotlin.math.min(red, kotlin.math.min(green, blue))
            if (saturation >= 18) {
                redTotal += red
                greenTotal += green
                blueTotal += blue
                count++
            }
        }
    }
    if (downscaled !== this) downscaled.recycle()
    if (count == 0) {
        val pixel = getPixel(width / 2, height / 2)
        return Color(
            red = android.graphics.Color.red(pixel) / 255f,
            green = android.graphics.Color.green(pixel) / 255f,
            blue = android.graphics.Color.blue(pixel) / 255f,
        ).let { sampled -> if (sampled.red + sampled.green + sampled.blue < 0.25f) FallbackAccent else sampled }
    }
    val red = (redTotal / count).toInt()
    val green = (greenTotal / count).toInt()
    val blue = (blueTotal / count).toInt()
    val lift = if ((red + green + blue) / 3 < 58) 1.45f else 1f
    return Color(
        red = (red * lift).toInt().coerceAtMost(255) / 255f,
        green = (green * lift).toInt().coerceAtMost(255) / 255f,
        blue = (blue * lift).toInt().coerceAtMost(255) / 255f,
    )
}
