package com.pulseplay.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Mint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CoverPalette(val bitmap: Bitmap?, val accent: Color)

@Composable
fun Artwork(
    entry: MediaEntry?,
    modifier: Modifier = Modifier,
    onAccent: (Color) -> Unit = {},
) {
    val context = LocalContext.current
    val cover by produceState(
        initialValue = CoverPalette(null, Color(0xFF31523D)),
        key1 = entry?.uri,
    ) {
        value = withContext(Dispatchers.IO) { loadCover(context, entry) }
    }
    LaunchedEffect(cover.accent) { onAccent(cover.accent) }
    val bitmap = cover.bitmap

    Box(
        modifier = modifier.clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(cover.accent, Elevated))),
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
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Mint, modifier = Modifier.fillMaxSize(0.28f))
        }
    }
}

private fun loadCover(context: android.content.Context, entry: MediaEntry?): CoverPalette {
    if (entry == null) return CoverPalette(null, Color(0xFF31523D))
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, entry.uri)
        val bytes = retriever.embeddedPicture
        val bitmap = if (bytes != null) {
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } else if (entry.isVideo) {
            retriever.getFrameAtTime(0)
        } else {
            null
        }
        CoverPalette(bitmap, bitmap?.sampleAccent() ?: Color(0xFF31523D))
    } catch (error: IllegalArgumentException) {
        CoverPalette(null, Color(0xFF31523D))
    } catch (error: SecurityException) {
        CoverPalette(null, Color(0xFF31523D))
    } finally {
        retriever.release()
    }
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
        )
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
