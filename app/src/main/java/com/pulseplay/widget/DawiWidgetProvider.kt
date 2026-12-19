package com.pulseplay.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.BroadcastReceiver.PendingResult
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import android.content.ComponentName as AndroidComponentName
import com.pulseplay.MainActivity
import com.pulseplay.R
import com.pulseplay.data.PlaylistRepository
import com.pulseplay.data.PulsePlayDatabase
import com.pulseplay.library.MediaEntry
import com.pulseplay.playback.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

open class DawiWidgetProvider : AppWidgetProvider() {
    protected open val layoutId: Int = R.layout.widget_compact_accent
    protected open val backgroundId: Int = R.drawable.widget_background_accent

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        widgetIds.forEach { id -> render(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PLAY, ACTION_PAUSE, ACTION_PREVIOUS, ACTION_NEXT,
            ACTION_SHUFFLE, ACTION_FAVORITE, ACTION_REPEAT -> controlPlayback(context, intent.action.orEmpty())
            ACTION_OPEN -> {
                val open = Intent(context, MainActivity::class.java)
                    .setAction(Intent.ACTION_VIEW)
                    .setData(android.net.Uri.parse("dawi://now-playing"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                context.startActivity(open)
            }
            ACTION_REFRESH -> refreshAll(context)
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val state = WidgetStateStore.read(context)
        val views = RemoteViews(context.packageName, layoutId)
        views.setInt(
            R.id.widget_root,
            "setBackgroundResource",
            if (state.glassy) R.drawable.widget_background_glassy else backgroundId,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(state.container))
        } else {
            views.setInt(R.id.widget_root, "setBackgroundColor", state.container)
        }
        views.setTextViewText(R.id.widget_title, state.title)
        views.setTextViewText(R.id.widget_artist, state.artist)
        views.setTextColor(R.id.widget_title, state.onContainer)
        views.setTextColor(R.id.widget_artist, state.onContainer)
        views.setTextColor(R.id.widget_play, state.onContainer)
        views.setTextColor(R.id.widget_previous, state.onContainer)
        views.setTextColor(R.id.widget_next, state.onContainer)
        views.setTextColor(R.id.widget_shuffle, state.primary)
        views.setTextColor(R.id.widget_favorite, if (state.favorite) state.primary else state.onContainer)
        views.setTextColor(R.id.widget_repeat, state.primary)
        views.setTextColor(R.id.widget_extra, state.onContainer)
        views.setTextViewText(R.id.widget_play, if (state.playing) "Ⅱ" else "▶")
        views.setTextViewText(R.id.widget_favorite, if (state.favorite) "♥" else "♡")
        views.setImageViewBitmap(R.id.widget_progress, progressBitmap(state))
        val artFile = WidgetStateStore.artworkFile(context)
        val bitmap = if (artFile.isFile) decodeBounded(artFile.absolutePath) else null
        if (bitmap != null) views.setImageViewBitmap(R.id.widget_artwork, bitmap)
        else views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_dawi_mark)
        views.setOnClickPendingIntent(R.id.widget_root, pending(context, widgetId, ACTION_OPEN))
        views.setOnClickPendingIntent(R.id.widget_play, pending(context, widgetId, ACTION_PLAY))
        views.setOnClickPendingIntent(R.id.widget_previous, pending(context, widgetId, ACTION_PREVIOUS))
        views.setOnClickPendingIntent(R.id.widget_next, pending(context, widgetId, ACTION_NEXT))
        views.setOnClickPendingIntent(R.id.widget_shuffle, pending(context, widgetId, ACTION_SHUFFLE))
        views.setOnClickPendingIntent(R.id.widget_favorite, pending(context, widgetId, ACTION_FAVORITE))
        views.setOnClickPendingIntent(R.id.widget_repeat, pending(context, widgetId, ACTION_REPEAT))
        views.setOnClickPendingIntent(R.id.widget_extra, pending(context, widgetId, ACTION_OPEN))
        manager.updateAppWidget(widgetId, views)
    }

    private fun pending(context: Context, widgetId: Int, action: String): PendingIntent {
        val intent = Intent(context, javaClass).setAction(action).setPackage(context.packageName)
        return PendingIntent.getBroadcast(
            context,
            widgetId * 31 + action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun controlPlayback(context: Context, action: String) {
        val token = SessionToken(context, AndroidComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val executor = ContextCompat.getMainExecutor(context)
        val pendingResult = goAsync()
        future.addListener({
            val controller = try {
                future.get()
            } catch (error: Exception) {
                Log.e(TAG, "Widget playback action could not connect to Media3", error)
                MediaController.releaseFuture(future)
                pendingResult.finish()
                return@addListener
            }
            if (action == ACTION_FAVORITE) {
                updateFavorite(context, controller, future, pendingResult)
                return@addListener
            }
            try {
                when (action) {
                    ACTION_PLAY -> if (controller.isPlaying) controller.pause() else controller.play()
                    ACTION_PAUSE -> controller.pause()
                    ACTION_PREVIOUS -> controller.seekToPreviousMediaItem()
                    ACTION_NEXT -> controller.seekToNextMediaItem()
                    ACTION_SHUFFLE -> controller.shuffleModeEnabled = !controller.shuffleModeEnabled
                    ACTION_REPEAT -> controller.repeatMode = (controller.repeatMode + 1) % 3
                }
                WidgetStateStore.setPlayback(context, controller.isPlaying, controller.currentPosition, controller.duration)
                refreshAll(context)
                controller.release()
            } catch (error: Exception) {
                Log.e(TAG, "Widget playback action failed", error)
            } finally {
                MediaController.releaseFuture(future)
                pendingResult.finish()
            }
        }, executor)
    }

    private fun updateFavorite(
        context: Context,
        controller: MediaController,
        future: com.google.common.util.concurrent.ListenableFuture<MediaController>,
        pendingResult: PendingResult,
    ) {
        val item = controller.currentMediaItem
        val itemUri = item?.localConfiguration?.uri
        val mediaId = item?.mediaId?.toLongOrNull()
        if (item == null || itemUri == null || mediaId == null) {
            Log.w(TAG, "Cannot favorite the current widget track because media metadata is missing")
            controller.release()
            MediaController.releaseFuture(future)
            pendingResult.finish()
            return
        }
        val metadata = item.mediaMetadata
        val entry = MediaEntry(
            id = mediaId,
            uri = itemUri,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString().orEmpty(),
            durationMs = controller.duration.coerceAtLeast(0L),
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = PlaylistRepository(PulsePlayDatabase.get(context))
                val nextFavorite = !repository.isFavorite(entry)
                repository.setFavorite(entry, nextFavorite)
                WidgetStateStore.setFavorite(context, nextFavorite)
            } catch (error: RuntimeException) {
                Log.e(TAG, "Could not update the current track's favorite state", error)
            } finally {
                withContext(Dispatchers.Main) {
                    refreshAll(context)
                    controller.release()
                    MediaController.releaseFuture(future)
                    pendingResult.finish()
                }
            }
        }
    }

    private fun decodeBounded(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (largest / sample > 512) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun progressBitmap(state: WidgetState): Bitmap {
        val bitmap = Bitmap.createBitmap(600, 8, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val track = Color.argb(
            64,
            Color.red(state.onContainer),
            Color.green(state.onContainer),
            Color.blue(state.onContainer),
        )
        paint.color = track
        canvas.drawRoundRect(RectF(0f, 0f, 600f, 8f), 4f, 4f, paint)
        val progress = (state.positionMs.toDouble() / state.durationMs.coerceAtLeast(1L)).toFloat().coerceIn(0f, 1f)
        paint.color = state.progress
        canvas.drawRoundRect(RectF(0f, 0f, 600f * progress, 8f), 4f, 4f, paint)
        return bitmap
    }

    companion object {
        private const val TAG = "DawiWidgetProvider"
        const val ACTION_OPEN = "com.dawi.player.widget.OPEN"
        const val ACTION_PLAY = "com.dawi.player.widget.PLAY"
        const val ACTION_PAUSE = "com.dawi.player.widget.PAUSE"
        const val ACTION_PREVIOUS = "com.dawi.player.widget.PREVIOUS"
        const val ACTION_NEXT = "com.dawi.player.widget.NEXT"
        const val ACTION_SHUFFLE = "com.dawi.player.widget.SHUFFLE"
        const val ACTION_FAVORITE = "com.dawi.player.widget.FAVORITE"
        const val ACTION_REPEAT = "com.dawi.player.widget.REPEAT"
        const val ACTION_REFRESH = "com.dawi.player.widget.REFRESH"
        private val UPDATE_EXECUTOR = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "DawiWidgetUpdate")
        }

        fun refreshAll(context: Context) {
            val applicationContext = context.applicationContext
            UPDATE_EXECUTOR.execute {
                try {
                    val manager = AppWidgetManager.getInstance(applicationContext)
                    listOf(
                        HeroWidgetProvider(),
                        MediumWidgetProvider(),
                        CompactDarkWidgetProvider(),
                        CompactLightWidgetProvider(),
                        CompactAccentWidgetProvider(),
                    ).forEach { provider ->
                        val component = ComponentName(applicationContext, provider.javaClass)
                        val ids = manager.getAppWidgetIds(component)
                        ids.forEach { id -> provider.render(applicationContext, manager, id) }
                    }
                } catch (error: RuntimeException) {
                    Log.e(TAG, "Widget views could not be refreshed", error)
                }
            }
        }
    }
}

class HeroWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_hero
    override val backgroundId = R.drawable.widget_background_dark
}

class MediumWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_medium
    override val backgroundId = R.drawable.widget_background_dark
}

class CompactDarkWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_compact_dark
    override val backgroundId = R.drawable.widget_background_dark
}

class CompactLightWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_compact_light
    override val backgroundId = R.drawable.widget_background_light
}

class CompactAccentWidgetProvider : DawiWidgetProvider() {
    override val layoutId = R.layout.widget_compact_accent
    override val backgroundId = R.drawable.widget_background_accent
}
