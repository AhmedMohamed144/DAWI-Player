package com.dawi.player.widget

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.pow

internal object WidgetContrast {
    const val LIGHT_TEXT = 0xFFFFFFFF.toInt()
    const val LIGHT_TEXT_SECONDARY = 0xD9FFFFFF.toInt()
    const val DARK_TEXT = 0xFF160D33.toInt()
    const val DARK_TEXT_SECONDARY = 0xBF160D33.toInt()
    private const val DARK_THRESHOLD = 0.42f

    fun relativeLuminance(rgb: Int): Float {
        fun linear(channel: Int): Float {
            val c = channel / 255f
            return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        }
        return 0.2126f * linear(Color.red(rgb)) +
            0.7152f * linear(Color.green(rgb)) +
            0.0722f * linear(Color.blue(rgb))
    }

    fun isDarkBackdrop(luminance: Float): Boolean = luminance < DARK_THRESHOLD

    fun isDarkBackdrop(hasArtwork: Boolean, containerRgb: Int): Boolean =
        if (hasArtwork) true else isDarkBackdrop(relativeLuminance(containerRgb))

    fun titleColor(isDarkBackdrop: Boolean): Int = if (isDarkBackdrop) LIGHT_TEXT else DARK_TEXT

    fun secondaryColor(isDarkBackdrop: Boolean): Int =
        if (isDarkBackdrop) LIGHT_TEXT_SECONDARY else DARK_TEXT_SECONDARY

    fun iconTint(isDarkBackdrop: Boolean): Int = if (isDarkBackdrop) LIGHT_TEXT else DARK_TEXT

    fun contrastRatio(foreground: Int, background: Int): Float {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    fun backdropLuminance(bitmap: Bitmap): Float {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return 0f
        val stepX = maxOf(1, width / 12)
        val stepY = maxOf(1, height / 12)
        var total = 0f
        var count = 0
        var y = stepY / 2
        while (y < height) {
            var x = stepX / 2
            while (x < width) {
                total += relativeLuminance(bitmap.getPixel(x, y))
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count == 0) 0f else total / count
    }
}