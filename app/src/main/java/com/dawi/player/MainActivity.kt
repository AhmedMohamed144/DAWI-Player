package com.dawi.player

import android.os.Bundle
import android.graphics.Color
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import com.dawi.player.ui.DawiApp
import com.dawi.player.ui.theme.DawiTheme
import com.dawi.player.playback.VolumeBooster
import com.dawi.player.playback.VolumeBoosterRules
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : AppCompatActivity() {
    private var deepLinkRequest by mutableStateOf<DeepLinkRequest?>(null)
    private var consumedVolumeKey = KeyEvent.KEYCODE_UNKNOWN
    private var repeatingVolumeKey = KeyEvent.KEYCODE_UNKNOWN
    private val volumeHandler = Handler(Looper.getMainLooper())
    private val volumeRepeat = object : Runnable {
        override fun run() {
            val key = repeatingVolumeKey
            if (key == KeyEvent.KEYCODE_UNKNOWN || !applyVolumeBoostStep(key)) return
            volumeHandler.postDelayed(this, VolumeBoosterRules.HOLD_REPEAT_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkRequest = DeepLinkRequest.from(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { false },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { false },
        )
        setContent {
            DawiTheme {
                DawiApp(
                    deepLink = deepLinkRequest,
                    onDeepLinkConsumed = { request ->
                        if (deepLinkRequest?.id == request.id) deepLinkRequest = null
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkRequest = DeepLinkRequest.from(intent)
    }

    override fun onResume() {
        super.onResume()
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maximum = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (VolumeBooster.observeSystemVolume(this, current, maximum) != null) {
            VolumeBooster.set(this, 100, showOverlay = false)
        }
    }

    override fun onPause() {
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        VolumeBooster.rememberSystemVolume(
            this,
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
        )
        stopVolumeRepeat()
        super.onPause()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return super.onKeyDown(keyCode, event)
        }
        if (consumedVolumeKey == keyCode) return true
        if (!applyVolumeBoostStep(keyCode)) return super.onKeyDown(keyCode, event)
        consumedVolumeKey = keyCode
        if (event.repeatCount == 0) {
            repeatingVolumeKey = keyCode
            volumeHandler.removeCallbacks(volumeRepeat)
            volumeHandler.postDelayed(volumeRepeat, VolumeBoosterRules.HOLD_REPEAT_INTERVAL_MS)
        }
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == consumedVolumeKey) {
            consumedVolumeKey = KeyEvent.KEYCODE_UNKNOWN
            stopVolumeRepeat()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun applyVolumeBoostStep(keyCode: Int): Boolean {
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val volumeUp = keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val maximum = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val currentBoost = VolumeBooster.savedPercent(this)
        val next = VolumeBoosterRules.repeatStep(
            volumeUp = volumeUp,
            systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
            systemMaximum = maximum,
            boostPercent = currentBoost,
        )
        if (next == null || next == currentBoost) {
            if (!volumeUp && repeatingVolumeKey == keyCode) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
                return true
            }
            return false
        }
        VolumeBooster.set(this, next)
        return true
    }

    private fun stopVolumeRepeat() {
        repeatingVolumeKey = KeyEvent.KEYCODE_UNKNOWN
        volumeHandler.removeCallbacks(volumeRepeat)
    }
}
