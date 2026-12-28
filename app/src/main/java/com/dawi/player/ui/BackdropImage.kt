package com.dawi.player.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

fun copyBackdropImage(context: Context, uri: Uri): File {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(uri)
        ?: throw IOException("The selected image could not be opened.")
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("The selected file is not a supported image.")

    val sample = max(bounds.outWidth, bounds.outHeight).let { dimension ->
        var factor = 1
        while (dimension / factor > 2160) factor *= 2
        factor
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("The selected image could not be decoded.")
    val scaled = if (max(decoded.width, decoded.height) > 1080) {
        val ratio = 1080f / max(decoded.width, decoded.height)
        Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt().coerceAtLeast(1), (decoded.height * ratio).toInt().coerceAtLeast(1), true)
            .also { if (it !== decoded) decoded.recycle() }
    } else decoded

    val directory = File(context.filesDir, "custom_bg")
    if (!directory.exists() && !directory.mkdirs()) {
        scaled.recycle()
        throw IOException("The backdrop folder could not be created.")
    }
    val output = File(directory, "backdrop.jpg")
    val atomicOutput = AtomicFile(output)
    var stream: FileOutputStream? = null
    try {
        stream = atomicOutput.startWrite()
        if (!scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)) {
            throw IOException("The backdrop image could not be saved.")
        }
        atomicOutput.finishWrite(stream)
        stream = null
    } catch (error: IOException) {
        stream?.let(atomicOutput::failWrite)
        throw error
    } catch (error: RuntimeException) {
        stream?.let(atomicOutput::failWrite)
        throw error
    } finally {
        scaled.recycle()
    }
    return output
}
