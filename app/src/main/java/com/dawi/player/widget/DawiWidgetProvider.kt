package com.dawi.player.widget

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.dawi.player.MainActivity
import com.dawi.player.R
import com.dawi.player.playback.PlaybackService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

open class DawiWidgetProvider : AppWidgetProvider() {
    protected open val layoutId: Int = R.layout.widget_bar
    protected open val template: WidgetTemplate = WidgetTemplate.BAR

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        refreshAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_OPEN) {
            Log.d("DAWI_WIDGET", "Opening app from widget.")
            val open = Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(android.net.Uri.parse("dawi://now-playing"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(open)
            return
        }

        if (!PlaybackService.isWidgetCommand(action)) return
        Log.i("DAWI_WIDGET", "Received widget action: $action")
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (!actionDebouncer.shouldAccept(widgetId, action, SystemClock.elapsedRealtime())) return

        val serviceIntent = buildWidgetCommandIntent(context, action)
        try {
            ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
        } catch (error: ForegroundServiceStartNotAllowedException) {
            Log.w(TAG, "Widget command was blocked by foreground-service start limits", error)
            startTrampoline(context, action)
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Widget command could not start playback service", error)
            startTrampoline(context, action)
        } catch (error: SecurityException) {
            Log.e(TAG, "Widget command was denied by the system", error)
            startTrampoline(context, action)
        }
    }

    private fun startTrampoline(context: Context, action: String) {
        try {
            context.startActivity(
                Intent(context, WidgetCommandTrampolineActivity::class.java)
                    .putExtra(WidgetCommandTrampolineActivity.EXTRA_COMMAND, action)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        } catch (error: SecurityException) {
            Log.e(TAG, "Could not open playback start trampoline", error)
        } catch (error: IllegalStateException) {
            Log.e(TAG, "Could not open playback start trampoline", error)
        }
    }

    private fun render(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        renderVersion: Long,
    ) {
        val state = WidgetStateStore.read(context)
        val text = WidgetDisplayText.resolve(state.title, state.artist)
        val bidiTitle = WidgetDisplayText.isolate(text.title)
        val bidiArtist = WidgetDisplayText.isolate(text.artist)
        val views = RemoteViews(context.packageName, layoutId)

        val backdrop = try {
            val options = manager.getAppWidgetOptions(widgetId)
            val bitmapSize = WidgetBitmapBudget.backdropDimensions(context, template, options)
            WidgetBitmapRenderer.render(context, state, template, bitmapSize.first, bitmapSize.second)
        } catch (error: RuntimeException) {
            Log.e(TAG, "Widget backdrop could not be rendered for widget $widgetId", error)
            null
        }
        val darkBackdrop = if (backdrop != null) {
            WidgetContrast.isDarkBackdrop(WidgetContrast.backdropLuminance(backdrop))
        } else {
            WidgetContrast.isDarkBackdrop(
                hasArtwork = WidgetStateStore.artworkFile(context).exists(),
                containerRgb = state.container,
            )
        }
        val textTitleColor = WidgetContrast.titleColor(darkBackdrop)
        val textArtistColor = WidgetContrast.secondaryColor(darkBackdrop)
        val iconTint = WidgetContrast.iconTint(darkBackdrop)

        views.setImageViewResource(R.id.widget_canvas, R.drawable.widget_backdrop_fallback)
        if (backdrop != null) views.setImageViewBitmap(R.id.widget_canvas, backdrop)
        views.setImageViewResource(R.id.widget_cover, R.drawable.widget_fallback_cover)
        views.setTextViewText(R.id.widget_title, bidiTitle)
        views.setTextColor(R.id.widget_title, textTitleColor)
        views.setTextViewText(R.id.widget_artist, bidiArtist)
        views.setTextColor(R.id.widget_artist, textArtistColor)

        views.setImageViewResource(R.id.widget_play, if (state.playing) R.drawable.widget_ic_pause else R.drawable.widget_ic_play)
        views.setInt(R.id.widget_previous, "setColorFilter", iconTint)
        views.setInt(R.id.widget_next, "setColorFilter", iconTint)
        if (template == WidgetTemplate.CARD) {
            val progress = state.positionMs.toDouble().div(state.durationMs.coerceAtLeast(1L).toDouble()).times(1000.0).toInt().coerceIn(0, 1000)
            views.setProgressBar(R.id.widget_progress, 1000, progress, false)
            views.setImageViewResource(
                R.id.widget_favorite,
                if (state.favorite) R.drawable.widget_ic_heart_filled else R.drawable.widget_ic_heart,
            )
            views.setImageViewResource(
                R.id.widget_shuffle,
                if (state.shuffleModeEnabled) R.drawable.widget_ic_shuffle_on else R.drawable.widget_ic_shuffle,
            )
            views.setImageViewResource(
                R.id.widget_repeat,
                if (state.repeatMode == 0) R.drawable.widget_ic_repeat else R.drawable.widget_ic_repeat_on,
            )
            views.setInt(R.id.widget_favorite, "setColorFilter", if (state.favorite) state.primary else iconTint)
            views.setInt(R.id.widget_shuffle, "setColorFilter", if (state.shuffleModeEnabled) state.primary else iconTint)
            views.setInt(R.id.widget_repeat, "setColorFilter", if (state.repeatMode == 0) iconTint else state.primary)
        }

        views.setOnClickPendingIntent(R.id.widget_info, pending(context, widgetId, ACTION_OPEN))
        views.setOnClickPendingIntent(R.id.widget_previous, pending(context, widgetId, PlaybackService.ACTION_WIDGET_PREV))
        views.setOnClickPendingIntent(R.id.widget_play, pending(context, widgetId, PlaybackService.ACTION_WIDGET_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.widget_next, pending(context, widgetId, PlaybackService.ACTION_WIDGET_NEXT))
        if (template == WidgetTemplate.CARD) {
            views.setOnClickPendingIntent(R.id.widget_shuffle, pending(context, widgetId, PlaybackService.ACTION_WIDGET_SHUFFLE))
            views.setOnClickPendingIntent(R.id.widget_favorite, pending(context, widgetId, PlaybackService.ACTION_WIDGET_FAVORITE))
            views.setOnClickPendingIntent(R.id.widget_repeat, pending(context, widgetId, PlaybackService.ACTION_WIDGET_REPEAT))
        }

        var artworkToRecycle: Bitmap? = null
        var thumbnailToRecycle: Bitmap? = null
        try {
            val art = WidgetBitmapRenderer.decodeArtwork(WidgetStateStore.artworkFile(context).absolutePath)
            if (art != null) {
                val thumb = WidgetBitmapRenderer.roundedThumbnail(art)
                if (thumb != null) views.setImageViewBitmap(R.id.widget_cover, thumb)
                artworkToRecycle = art
                thumbnailToRecycle = thumb
            } else if (WidgetStateStore.artworkFile(context).exists()) {
                Log.w("DAWI_WIDGET", "Persisted artwork could not be decoded for widget $widgetId title=\"${state.title}\".")
            }
        } catch (error: RuntimeException) {
            Log.e("DAWI_WIDGET", "Optional widget cover artwork failed for widget $widgetId title=\"${state.title}\"", error)
        }

        synchronized(renderLock) {
            if (renderVersion == currentRenderVersion.get()) {
                try {
                    manager.updateAppWidget(widgetId, views)
                    Log.d(
                        "DAWI_WIDGET",
                        "Updated widget id=$widgetId template=$template title=\"${state.title}\" artworkViewId=${R.id.widget_cover}",
                    )
                } catch (error: RuntimeException) {
                    Log.e("DAWI_WIDGET", "Widget update failed id=$widgetId title=\"${state.title}\"", error)
                }
            }
        }
        artworkToRecycle?.recycle()
        thumbnailToRecycle?.recycle()
        backdrop?.recycle()
    }

    private fun pending(context: Context, widgetId: Int, action: String): PendingIntent {
        val requestCode = widgetPendingRequestCode(widgetId, action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val intent = if (action == ACTION_OPEN) {
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(android.net.Uri.parse("dawi://now-playing"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } else {
            Intent()
                .setClassName(context.packageName, javaClass.name)
                .setAction(action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        return if (action == ACTION_OPEN) {
            PendingIntent.getActivity(context, requestCode, intent, flags)
        } else {
            PendingIntent.getBroadcast(context, requestCode, intent, flags)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    companion object {
        private const val TAG = "DawiWidgetProvider"
        const val ACTION_OPEN = "com.dawi.player.widget.OPEN"
        private val actionDebouncer = WidgetActionDebouncer()
        private val currentRenderVersion = AtomicLong()
        private val renderMutex = Mutex()
        private val renderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val renderLock = Any()
        private var renderJob: Job? = null

        fun widgetPendingRequestCode(widgetId: Int, action: String): Int {
            val actionCode = when (action) {
                ACTION_OPEN -> 1
                PlaybackService.ACTION_WIDGET_PLAY_PAUSE -> 2
                PlaybackService.ACTION_WIDGET_NEXT -> 3
                PlaybackService.ACTION_WIDGET_PREV -> 4
                PlaybackService.ACTION_WIDGET_SHUFFLE -> 5
                PlaybackService.ACTION_WIDGET_REPEAT -> 6
                PlaybackService.ACTION_WIDGET_FAVORITE -> 7
                else -> 8
            }
            return widgetId * 16 + actionCode
        }

        fun buildWidgetCommandIntent(context: Context, action: String): Intent {
            val route = widgetCommandRoute(context.packageName, action)
            return Intent(route.action).setClassName(route.packageName, route.serviceClassName)
        }

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            synchronized(renderLock) {
                val version = currentRenderVersion.incrementAndGet()
                renderJob?.cancel()
                renderJob = renderScope.launch {
                    renderMutex.withLock {
                        val manager = AppWidgetManager.getInstance(appContext)
                        val providers = listOf(
                            BarWidgetProvider(),
                            NowPlayingCardWidgetProvider(),
                            MiniSquareWidgetProvider(),
                        )
                        providers.forEach { provider ->
                            val component = ComponentName(appContext, provider.javaClass)
                            manager.getAppWidgetIds(component).forEach widgetLoop@{ id ->
                                if (version != currentRenderVersion.get()) return@widgetLoop
                                try {
                                    provider.render(appContext, manager, id, version)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: RuntimeException) {
                                    Log.e(TAG, "Widget $id could not be rendered", error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class BarWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_bar
    override val template = WidgetTemplate.BAR
}

class NowPlayingCardWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_card
    override val template = WidgetTemplate.CARD
}

class MiniSquareWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_square
    override val template = WidgetTemplate.SQUARE
}

enum class WidgetTemplate {
    BAR,
    CARD,
    SQUARE,
}

internal data class WidgetCommandRoute(
    val packageName: String,
    val serviceClassName: String,
    val action: String,
)

internal fun widgetCommandRoute(packageName: String, action: String): WidgetCommandRoute =
    WidgetCommandRoute(packageName, PlaybackService::class.java.name, action)

internal data class WidgetText(
    val title: String,
    val artist: String,
)

internal object WidgetDisplayText {
    fun resolve(title: String?, artist: String?): WidgetText {
        val safeTitle = title?.takeIf(String::isNotBlank) ?: "DAWI"
        val safeArtist = artist?.takeIf(String::isNotBlank) ?: "Tap to listen"
        return WidgetText(safeTitle, safeArtist)
    }

    fun isolate(text: String): String =
        if (text.any { it in '\u0600'..'\u06FF' }) "\u2068$text\u2069" else text
}

internal class WidgetActionDebouncer(private val debounceMs: Long = 200L) {
    private val lastAcceptedAt = mutableMapOf<Pair<Int, String>, Long>()

    @Synchronized
    fun shouldAccept(widgetId: Int, action: String, nowMs: Long): Boolean {
        val key = widgetId to action
        val previous = lastAcceptedAt[key]
        if (previous != null && nowMs - previous in 0 until debounceMs) return false
        lastAcceptedAt[key] = nowMs
        if (lastAcceptedAt.size > MAX_TRACKED_ACTIONS) {
            lastAcceptedAt.entries.removeAll { nowMs - it.value >= debounceMs }
            if (lastAcceptedAt.size > MAX_TRACKED_ACTIONS) {
                lastAcceptedAt.minByOrNull { it.value }?.key?.let(lastAcceptedAt::remove)
            }
        }
        return true
    }

    private companion object {
        const val MAX_TRACKED_ACTIONS = 256
    }
}

internal class WidgetCommandSingleFlight {
    private val mutex = Mutex()

    suspend fun <T> run(block: suspend () -> T): T = mutex.withLock { block() }
}

internal object WidgetBitmapBudget {
    const val MAX_PAYLOAD_BYTES = 350 * 1024L
    const val THUMBNAIL_MAX_BYTES = 128 * 128 * 4L

    fun byteCount(width: Int, height: Int, bytesPerPixel: Int = 4): Long =
        width.toLong() * height * bytesPerPixel

    fun byteCount(template: WidgetTemplate): Long {
        val (width, height) = dimensions(template)
        return byteCount(width, height)
    }

    fun dimensions(template: WidgetTemplate): Pair<Int, Int> = when (template) {
        WidgetTemplate.BAR -> 360 to 88
        WidgetTemplate.CARD -> 360 to 176
        WidgetTemplate.SQUARE -> 240 to 240
    }

    fun dimensionsFromDp(widthDp: Int, heightDp: Int, density: Float): Pair<Int, Int> {
        val width = (widthDp.coerceAtLeast(120) * density).toInt().coerceIn(120, 240)
        val height = (heightDp.coerceAtLeast(60) * density).toInt().coerceIn(60, 240)
        return width to height
    }

    fun backdropDimensions(context: Context, template: WidgetTemplate, options: Bundle): Pair<Int, Int> {
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, when (template) {
            WidgetTemplate.BAR -> 250
            WidgetTemplate.CARD -> 250
            WidgetTemplate.SQUARE -> 120
        })
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, when (template) {
            WidgetTemplate.BAR -> 60
            WidgetTemplate.CARD -> 120
            WidgetTemplate.SQUARE -> 120
        })
        val maxWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        val maxHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        val density = context.resources.displayMetrics.density
        return dimensionsFromDp(
            maxOf(widthDp, maxWidthDp),
            maxOf(heightDp, maxHeightDp),
            density,
        )
    }

    fun blurSafetyDimension(width: Int, height: Int): Pair<Int, Int> {
        return width.coerceAtLeast(1) to height.coerceAtLeast(1)
    }

    fun thumbnailDimensions(width: Int, height: Int, maxSize: Int = 128): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return maxSize to maxSize
        val scale = maxSize.toFloat() / maxOf(width, height)
        return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
    }

    fun thumbnailByteCount(maxSize: Int = 128): Long =
        maxSize.toLong() * maxSize * 4L
}

internal object WidgetBitmapRenderer {
    private const val MAX_BITMAP_BYTES = 350 * 1024L

    fun render(
        context: Context,
        state: WidgetState,
        template: WidgetTemplate,
        width: Int,
        height: Int,
    ): Bitmap {
        val safeWidth = width.coerceIn(120, 240)
        val safeHeight = height.coerceIn(60, 240)
        check(safeWidth.toLong() * safeHeight * 4L + WidgetBitmapBudget.THUMBNAIL_MAX_BYTES < MAX_BITMAP_BYTES)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val outer = RectF(1f, 1f, safeWidth - 1f, safeHeight - 1f)
        val radius = if (template == WidgetTemplate.SQUARE) 30f else 24f
        val clip = Path().apply { addRoundRect(outer, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)

        val art = decodeArtwork(WidgetStateStore.artworkFile(context).absolutePath)
        if (art != null) {
            val blurred = blurArtwork(art)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(blurred, null, Rect(0, 0, safeWidth, safeHeight), paint)
            blurred.recycle()
            art.recycle()
        } else {
            val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = state.container }
            canvas.drawRect(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat(), base)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    safeWidth * 0.78f,
                    safeHeight * 0.15f,
                    maxOf(safeWidth, safeHeight) * 0.65f,
                    intArrayOf(withAlpha(state.primary, 90), withAlpha(state.primary, 0)),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat(), glow)
        }

        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (template == WidgetTemplate.SQUARE) {
                android.graphics.LinearGradient(
                    0f, 0f, 0f, safeHeight.toFloat(),
                    intArrayOf(
                        Color.argb(if (state.dark) 65 else 38, 0, 0, 0),
                        Color.argb(if (state.dark) 38 else 22, 0, 0, 0),
                        Color.argb(if (state.dark) 210 else 172, 0, 0, 0),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                android.graphics.LinearGradient(
                    0f, 0f, safeWidth.toFloat(), safeHeight.toFloat(),
                    intArrayOf(
                        Color.argb(if (state.dark) 78 else 48, 0, 0, 0),
                        Color.argb(if (state.dark) 112 else 82, 0, 0, 0),
                        Color.argb(if (state.dark) 150 else 118, 0, 0, 0),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        }
        canvas.drawRect(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat(), scrim)
        canvas.restore()

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.dark) Color.argb(56, 255, 255, 255) else Color.argb(72, 22, 13, 51)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(outer, radius, radius, border)
        return bitmap
    }

    fun decodeArtwork(path: String): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                if (File(path).exists()) Log.w("DAWI_WIDGET", "Persisted widget artwork has invalid image bounds.")
                return null
            }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 256) sample *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }) ?: run {
                Log.w("DAWI_WIDGET", "Persisted widget artwork could not be decoded.")
                null
            }
        } catch (error: RuntimeException) {
            Log.w("DawiWidgetBitmap", "Persisted widget artwork could not be decoded", error)
            null
        }
    }

    fun roundedThumbnail(source: Bitmap?): Bitmap? {
        if (source == null || source.width <= 0 || source.height <= 0) return null
        val size = 128
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val path = Path().apply { addRoundRect(RectF(1f, 1f, 127f, 127f), 18f, 18f, Path.Direction.CW) }
        canvas.clipPath(path)
        val sourceRect = centerCropRect(source, size, size)
        canvas.drawBitmap(source, sourceRect, Rect(0, 0, size, size), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(100, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(RectF(1f, 1f, 127f, 127f), 18f, 18f, edge)
        return result
    }

    fun blurArtwork(source: Bitmap?): Bitmap {
        if (source == null || source.width <= 0 || source.height <= 0) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
        val small = Bitmap.createScaledBitmap(source, 64, 64, true).copy(Bitmap.Config.ARGB_8888, false)
        repeat(3) { boxBlurInPlace(small, 2) }
        return small
    }

    private fun boxBlurInPlace(bitmap: Bitmap, radius: Int) {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 1 && height <= 1) return
        val source = IntArray(width * height)
        val output = IntArray(width * height)
        bitmap.getPixels(source, 0, width, 0, 0, width, height)
        val passRadius = radius.coerceAtLeast(1)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var a = 0L; var r = 0L; var g = 0L; var b = 0L; var count = 0
                for (kx in (x - passRadius).coerceAtLeast(0)..(x + passRadius).coerceAtMost(width - 1)) {
                    val px = source[y * width + kx]
                    a += android.graphics.Color.alpha(px); r += android.graphics.Color.red(px)
                    g += android.graphics.Color.green(px); b += android.graphics.Color.blue(px); count++
                }
                output[y * width + x] = android.graphics.Color.argb((a / count).toInt(), (r / count).toInt(), (g / count).toInt(), (b / count).toInt())
            }
        }
        val vertical = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var a = 0L; var r = 0L; var g = 0L; var b = 0L; var count = 0
                for (ky in (y - passRadius).coerceAtLeast(0)..(y + passRadius).coerceAtMost(height - 1)) {
                    val px = output[ky * width + x]
                    a += android.graphics.Color.alpha(px); r += android.graphics.Color.red(px)
                    g += android.graphics.Color.green(px); b += android.graphics.Color.blue(px); count++
                }
                vertical[y * width + x] = android.graphics.Color.argb((a / count).toInt(), (r / count).toInt(), (g / count).toInt(), (b / count).toInt())
            }
        }
        bitmap.setPixels(vertical, 0, width, 0, 0, width, height)
    }

    private fun centerCropRect(bitmap: Bitmap, destinationWidth: Int, destinationHeight: Int): Rect {
        val sourceRatio = bitmap.width.toFloat() / bitmap.height
        val destinationRatio = destinationWidth.toFloat() / destinationHeight
        return if (sourceRatio > destinationRatio) {
            val cropWidth = bitmap.height * destinationRatio
            val left = ((bitmap.width - cropWidth) / 2f).toInt()
            Rect(left, 0, (left + cropWidth).toInt(), bitmap.height)
        } else {
            val cropHeight = bitmap.width / destinationRatio
            val top = ((bitmap.height - cropHeight) / 2f).toInt()
            Rect(0, top, bitmap.width, (top + cropHeight).toInt())
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}

/*
private object LegacyWidgetBitmapRenderer {
    private const val MAX_BITMAP_BYTES = 300_000L

    fun render(context: Context, state: WidgetState, template: WidgetTemplate): Bitmap {
        val (width, height) = WidgetBitmapBudget.dimensions(template)
        check(WidgetBitmapBudget.byteCount(template) < MAX_BITMAP_BYTES) {
            "Widget canvas bitmap exceeds the parcel byte budget."
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val outer = RectF(1f, 1f, width - 1f, height - 1f)
        val radius = if (template == WidgetTemplate.SQUARE) 30f else 22f
        val clip = Path().apply {
            addRoundRect(outer, radius, radius, Path.Direction.CW)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = state.container }
        canvas.drawRoundRect(outer, radius, radius, fill)
        canvas.save()
        canvas.clipPath(clip)

        val art = decodeArtwork(WidgetStateStore.artworkFile(context).absolutePath)
        try {
            when (template) {
                WidgetTemplate.BAR -> drawBar(canvas, state, art)
                WidgetTemplate.CARD -> drawCard(canvas, state, art)
                WidgetTemplate.SQUARE -> drawSquare(canvas, state, art)
            }
        } finally {
            art?.recycle()
        }

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.dark) Color.argb(56, 255, 255, 255) else Color.argb(72, 22, 13, 51)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(outer, radius, radius, border)
        canvas.restore()
        return bitmap
    }

    private fun drawBar(canvas: Canvas, state: WidgetState, art: Bitmap?) {
        drawBase(canvas, state, 360, 88, art = null, dimArt = false)
        val cover = RectF(12f, 12f, 76f, 76f)
        drawCover(canvas, state, art, cover)
    }

    private fun drawCard(canvas: Canvas, state: WidgetState, art: Bitmap?) {
        drawBase(canvas, state, 360, 176, art, dimArt = art != null)
        val cover = RectF(16f, 18f, 78f, 80f)
        drawCover(canvas, state, art, cover)
        val progressBounds = RectF(22f, 107f, 360f - 22f, 111f)
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(88, Color.red(state.onContainer), Color.green(state.onContainer), Color.blue(state.onContainer))
        }
        canvas.drawRoundRect(progressBounds, 2f, 2f, progressPaint)
        val fraction = (state.positionMs.toDouble() / state.durationMs.coerceAtLeast(1L)).toFloat().coerceIn(0f, 1f)
        progressPaint.color = state.progress
        canvas.drawRoundRect(
            RectF(progressBounds.left, progressBounds.top, progressBounds.left + progressBounds.width() * fraction, progressBounds.bottom),
            2f,
            2f,
            progressPaint,
        )
        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = state.primary }
        canvas.drawRoundRect(RectF(157f, 132f, 203f, 164f), 16f, 16f, pill)
    }

    private fun drawSquare(canvas: Canvas, state: WidgetState, art: Bitmap?) {
        drawBase(canvas, state, 240, 240, art, dimArt = art != null)
        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f,
                0f,
                0f,
                240f,
                intArrayOf(
                    Color.argb(212, if (state.dark) 0 else 255, if (state.dark) 0 else 255, if (state.dark) 0 else 255),
                    Color.argb(236, if (state.dark) 0 else 255, if (state.dark) 0 else 255, if (state.dark) 0 else 255),
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, 240f, 240f, scrim)
    }

    private fun drawBase(canvas: Canvas, state: WidgetState, width: Int, height: Int, art: Bitmap?, dimArt: Boolean) {
        if (art != null) {
            val blurred = Bitmap.createScaledBitmap(art, 32, 32, true)
            canvas.drawBitmap(blurred, null, Rect(0, 0, width, height), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            blurred.recycle()
            if (dimArt) {
                val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (state.dark) {
                        Color.argb(204, 0, 0, 0)
                    } else {
                        Color.argb(210, 255, 255, 255)
                    }
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)
            }
        } else {
            val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = state.container }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), base)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.78f,
                    height * 0.15f,
                    max(width, height) * 0.68f,
                    intArrayOf(withAlpha(state.primary, 76), withAlpha(state.primary, 0)),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glow)
            val lavender = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.12f,
                    height * 0.9f,
                    max(width, height) * 0.48f,
                    intArrayOf(Color.argb(52, 167, 139, 250), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), lavender)
        }
    }

    private fun drawCover(canvas: Canvas, state: WidgetState, art: Bitmap?, bounds: RectF) {
        val coverPath = Path().apply { addRoundRect(bounds, 12f, 12f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(coverPath)
        if (art != null) {
            drawCenterCrop(canvas, art, bounds)
        } else {
            val coverColor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(state.primary, 38) }
            canvas.drawRect(bounds, coverColor)
            drawWaveMark(canvas, bounds, state.primary)
        }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(100, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(bounds, 12f, 12f, edge)
        canvas.restore()
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, destination: RectF) {
        val sourceRatio = bitmap.width.toFloat() / bitmap.height
        val destinationRatio = destination.width() / destination.height()
        val source = if (sourceRatio > destinationRatio) {
            val cropWidth = bitmap.height * destinationRatio
            Rect(((bitmap.width - cropWidth) / 2f).toInt(), 0, ((bitmap.width + cropWidth) / 2f).toInt(), bitmap.height)
        } else {
            val cropHeight = bitmap.width / destinationRatio
            Rect(0, ((bitmap.height - cropHeight) / 2f).toInt(), bitmap.width, ((bitmap.height + cropHeight) / 2f).toInt())
        }
        canvas.drawBitmap(bitmap, source, destination, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawWaveMark(canvas: Canvas, bounds: RectF, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = max(2f, bounds.width() * 0.045f)
            strokeCap = Paint.Cap.ROUND
        }
        val centerX = bounds.centerX()
        val centerY = bounds.centerY()
        val heights = floatArrayOf(0.18f, 0.35f, 0.6f, 0.36f, 0.2f)
        heights.forEachIndexed { index, ratio ->
            val x = centerX + (index - 2) * bounds.width() * 0.12f
            val half = bounds.height() * ratio * 0.5f
            canvas.drawLine(x, centerY - half, x, centerY + half, paint)
        }
    }

    private fun decodeArtwork(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 256) sample *= 2
        return BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            },
        )
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

}
*/
