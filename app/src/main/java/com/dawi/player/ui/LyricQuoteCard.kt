package com.dawi.player.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextDirectionHeuristics
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

fun shareLyricQuoteCard(
    context: Context,
    title: String,
    quote: String,
    primary: Color,
    secondary: Color,
    shareLabel: String,
) {
    val directory = File(context.cacheDir, "shared")
    if (!directory.isDirectory && !directory.mkdirs()) {
        throw IOException("The quote-card cache folder could not be created.")
    }
    val file = File(directory, "dawi-lyric-${System.currentTimeMillis()}.png")
    val bitmap = Bitmap.createBitmap(1_080, 1_920, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(bitmap)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                1_080f,
                1_920f,
                intArrayOf(primary.toArgb(), 0xFF100D1C.toInt(), secondary.toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, 1_080f, 1_920f, background)
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 66f
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        val quoteLayout = StaticLayout.Builder.obtain(quote, 0, quote.length, quotePaint, 860)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setLineSpacing(18f, 1.05f)
            .setIncludePad(false)
            .build()
        val quoteTop = ((1_920 - quoteLayout.height) / 2f).coerceIn(280f, 1_220f)
        canvas.save()
        canvas.translate(110f, quoteTop)
        quoteLayout.draw(canvas)
        canvas.restore()

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        }
        labelPaint.textSize = 34f
        canvas.drawText(title.take(48), 540f, 1_560f, labelPaint)
        labelPaint.textSize = 44f
        labelPaint.typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD)
        canvas.drawText("DAWI", 540f, 1_760f, labelPaint)
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IOException("The lyric quote card could not be encoded.")
            }
        }
    } finally {
        bitmap.recycle()
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val sendIntent = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(sendIntent, shareLabel))
}
