package com.dawi.player.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.ByteArrayInputStream

object CustomCoverStore {
    private const val MAX_EDGE = 1024

    fun save(context: android.content.Context, key: String, uri: Uri): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
            ?: throw java.io.IOException("The selected cover image could not be opened.")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw java.io.IOException("The selected cover image could not be decoded.")
        }
        var sample = 1
        while (bounds.outWidth / sample > MAX_EDGE || bounds.outHeight / sample > MAX_EDGE) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw java.io.IOException("The selected cover image could not be decoded.")
        return saveBitmap(context.filesDir, key, bitmap)
    }

    fun save(context: android.content.Context, key: String, bytes: ByteArray): String {
        require(bytes.size <= 8 * 1024 * 1024) { "The playlist cover is too large." }
        val bitmap = decodeBounded(bytes)
            ?: throw java.io.IOException("The received cover image could not be decoded.")
        return saveBitmap(context.filesDir, key, bitmap)
    }

    private fun saveBitmap(filesDir: File, key: String, bitmap: Bitmap): String {
        val directory = File(filesDir, "custom_covers")
        if (!directory.exists() && !directory.mkdirs()) {
            throw java.io.IOException("The custom covers folder could not be created.")
        }
        val target = File(directory, "${key.filter(Char::isLetterOrDigit)}.jpg")
        try {
            target.outputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                    throw java.io.IOException("The cover image could not be saved.")
                }
            }
        } finally {
            bitmap.recycle()
        }
        return target.absolutePath
    }

    private fun decodeBounded(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_EDGE || bounds.outHeight / sample > MAX_EDGE) sample *= 2
        val decoded = BitmapFactory.decodeStream(
            ByteArrayInputStream(bytes),
            null,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        val scale = minOf(1f, MAX_EDGE / decoded.width.toFloat(), MAX_EDGE / decoded.height.toFloat())
        if (scale >= 1f) return decoded
        val resized = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (resized !== decoded) decoded.recycle()
        return resized
    }
}
