package com.dawi.player.playback

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VolumeBoostOverlayState(
    val percent: Int = 100,
    val visible: Boolean = false,
    val generation: Int = 0,
)

object VolumeBooster {
    private const val LAST_SYSTEM_VOLUME_KEY = "volume_boost_last_system_volume"
    private val mutableOverlayState = MutableStateFlow(VolumeBoostOverlayState())
    val overlayState = mutableOverlayState.asStateFlow()

    fun stepUp(percent: Int): Int = VolumeBoosterRules.stepUp(percent)

    fun stepDown(percent: Int): Int = VolumeBoosterRules.stepDown(percent)

    fun savedPercent(context: Context): Int =
        AudioFxStateStore.read(context).volumeBoostPercent

    fun rememberSystemVolume(context: Context, volume: Int) {
        context.getSharedPreferences("pulseplay_settings", Context.MODE_PRIVATE)
            .edit()
            .putInt(LAST_SYSTEM_VOLUME_KEY, volume)
            .apply()
    }

    fun observeSystemVolume(context: Context, currentVolume: Int, maximum: Int, previousVolume: Int? = null): Int? {
        val preferences = context.getSharedPreferences("pulseplay_settings", Context.MODE_PRIVATE)
        val previous = previousVolume ?: preferences.getInt(LAST_SYSTEM_VOLUME_KEY, currentVolume)
        preferences.edit().putInt(LAST_SYSTEM_VOLUME_KEY, currentVolume).apply()
        return VolumeBoosterRules.resetForExternalVolumeChange(
            boostPercent = savedPercent(context),
            previousSystemVolume = previous,
            currentSystemVolume = currentVolume,
            systemMaximum = maximum,
        )
    }

    fun set(context: Context, percent: Int, showOverlay: Boolean = true) {
        val next = percent.coerceIn(100, 300)
        AudioFxStateStore.update(context) { it.copy(volumeBoostPercent = next) }
        val previous = mutableOverlayState.value
        mutableOverlayState.value = VolumeBoostOverlayState(
            percent = next,
            visible = showOverlay,
            generation = previous.generation + 1,
        )
        context.startService(
            Intent(context, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_SET_VOLUME_BOOST)
                .putExtra(PlaybackService.EXTRA_VOLUME_BOOST_PERCENT, next),
        )
    }

    fun hideOverlay() {
        mutableOverlayState.value = mutableOverlayState.value.copy(visible = false)
    }

}
