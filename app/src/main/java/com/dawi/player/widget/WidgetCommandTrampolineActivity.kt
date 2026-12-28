package com.dawi.player.widget

import android.app.Activity
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.dawi.player.playback.PlaybackService

class WidgetCommandTrampolineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra(EXTRA_COMMAND)
        if (action != null && PlaybackService.isWidgetCommand(action)) {
            try {
                ContextCompat.startForegroundService(
                    applicationContext,
                    DawiWidgetProvider.buildWidgetCommandIntent(applicationContext, action),
                )
            } catch (error: ForegroundServiceStartNotAllowedException) {
                Log.e(TAG, "Playback service start was blocked from the widget trampoline", error)
            } catch (error: IllegalStateException) {
                Log.e(TAG, "Playback service could not be started from the widget trampoline", error)
            } catch (error: SecurityException) {
                Log.e(TAG, "Playback service start was denied from the widget trampoline", error)
            }
        }
        finish()
    }

    companion object {
        const val EXTRA_COMMAND = "widget_command"
        private const val TAG = "WidgetCommandTrampoline"
    }
}
