package com.dawi.player.playback

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioFxState(
    val equalizerEnabled: Boolean = true,
    val preset: String = "Normal",
    val bandLevelsDb: List<Int> = List(10) { 0 },
    val bassEnabled: Boolean = false,
    val bassStrength: Int = 650,
    val reverbEnabled: Boolean = false,
    val reverbStrength: Int = 65,
    val virtualizerEnabled: Boolean = false,
    val virtualizerStrength: Int = 500,
    val volumeBoostPercent: Int = 100,
) {
    fun normalized(): AudioFxState = copy(
        preset = preset.takeIf(AudioFxController.presetNamesPlusCustom::contains) ?: "Normal",
        bandLevelsDb = bandLevelsDb.take(10).map { it.coerceIn(-15, 15) }
            .let { current -> current + List(10 - current.size) { 0 } },
        bassStrength = bassStrength.coerceIn(0, 1000),
        reverbStrength = reverbStrength.coerceIn(0, 100),
        virtualizerStrength = virtualizerStrength.coerceIn(0, 1000),
        volumeBoostPercent = volumeBoostPercent.coerceIn(100, 300),
    )
}

object AudioFxStateStore {
    private const val PREFERENCES = "pulseplay_settings"
    private const val PREFIX = "audio_fx_"
    private val mutableState = MutableStateFlow(AudioFxState())
    private var loaded = false

    @Synchronized
    fun observe(context: Context): StateFlow<AudioFxState> {
        if (!loaded) {
            mutableState.value = readPreferences(context.applicationContext).normalized()
            loaded = true
        }
        return mutableState.asStateFlow()
    }

    @Synchronized
    fun read(context: Context): AudioFxState {
        if (!loaded) {
            mutableState.value = readPreferences(context.applicationContext).normalized()
            loaded = true
        }
        return mutableState.value
    }

    @Synchronized
    fun update(context: Context, transform: (AudioFxState) -> AudioFxState): AudioFxState {
        val next = transform(read(context)).normalized()
        writePreferences(context.applicationContext, next)
        mutableState.value = next
        return next
    }

    @Synchronized
    fun restore(context: Context, state: AudioFxState) {
        val normalized = state.normalized()
        writePreferences(context.applicationContext, normalized)
        mutableState.value = normalized
        loaded = true
    }

    private fun readPreferences(context: Context): AudioFxState {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        return AudioFxState(
            equalizerEnabled = preferences.getBoolean(PREFIX + "equalizer_enabled", true),
            preset = preferences.getString(PREFIX + "preset", "Normal") ?: "Normal",
            bandLevelsDb = List(10) { index ->
                preferences.getInt(PREFIX + "band_$index", 0)
            },
            bassEnabled = preferences.getBoolean(PREFIX + "bass_enabled", false),
            bassStrength = preferences.getInt(PREFIX + "bass_strength", 650),
            reverbEnabled = preferences.getBoolean(PREFIX + "reverb_enabled", false),
            reverbStrength = preferences.getInt(PREFIX + "reverb_strength", 65),
            virtualizerEnabled = preferences.getBoolean(PREFIX + "virtualizer_enabled", false),
            virtualizerStrength = preferences.getInt(PREFIX + "virtualizer_strength", 500),
            volumeBoostPercent = preferences.getInt("volume_boost_percent", 100),
        )
    }

    private fun writePreferences(context: Context, state: AudioFxState) {
        val editor = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putBoolean(PREFIX + "equalizer_enabled", state.equalizerEnabled)
            .putString(PREFIX + "preset", state.preset)
            .putBoolean(PREFIX + "bass_enabled", state.bassEnabled)
            .putInt(PREFIX + "bass_strength", state.bassStrength)
            .putBoolean(PREFIX + "reverb_enabled", state.reverbEnabled)
            .putInt(PREFIX + "reverb_strength", state.reverbStrength)
            .putBoolean(PREFIX + "virtualizer_enabled", state.virtualizerEnabled)
            .putInt(PREFIX + "virtualizer_strength", state.virtualizerStrength)
            .putInt("volume_boost_percent", state.volumeBoostPercent)
        state.bandLevelsDb.forEachIndexed { index, level ->
            editor.putInt(PREFIX + "band_$index", level)
        }
        editor.apply()
    }
}
