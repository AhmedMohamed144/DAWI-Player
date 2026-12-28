package com.dawi.player.playback

import android.content.Context
import androidx.media3.common.PlaybackParameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.sample

data class PlaybackTuning(
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val linkPitchToSpeed: Boolean = false,
) {
    fun normalized() = copy(
        speed = PlaybackTuningRules.speed(speed),
        pitch = PlaybackTuningRules.pitch(pitch),
    )

    fun toPlaybackParameters(): PlaybackParameters {
        val safe = normalized()
        return PlaybackParameters(safe.speed, safe.pitch)
    }
}

object PlaybackTuningStore {
    private const val PREFERENCES = "pulseplay_settings"
    private val state = MutableStateFlow(PlaybackTuning())
    private val committed = MutableSharedFlow<PlaybackTuning>(extraBufferCapacity = 1)
    private var loaded = false

    @Synchronized
    fun observe(context: Context): StateFlow<PlaybackTuning> {
        load(context)
        return state.asStateFlow()
    }

    @Synchronized
    fun read(context: Context): PlaybackTuning {
        load(context)
        return state.value
    }

    @Synchronized
    fun update(context: Context, value: PlaybackTuning): PlaybackTuning {
        val next = publish(value)
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putFloat("playback_speed", next.speed)
            .putFloat("playback_pitch", next.pitch)
            .putBoolean("link_pitch_to_speed", next.linkPitchToSpeed)
            .apply()
        committed.tryEmit(next)
        return next
    }

    @Synchronized
    fun preview(context: Context, value: PlaybackTuning): PlaybackTuning {
        load(context)
        return publish(value)
    }

    @Synchronized
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun liveUpdates(context: Context): Flow<PlaybackTuning> {
        load(context)
        return merge(state.sample(60), committed)
    }

    @Synchronized
    fun restore(context: Context, value: PlaybackTuning) {
        update(context, value)
    }

    private fun load(context: Context) {
        if (loaded) return
        val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        state.value = PlaybackTuning(
            speed = preferences.getFloat("playback_speed", 1f),
            pitch = preferences.getFloat("playback_pitch", 1f),
            linkPitchToSpeed = preferences.getBoolean("link_pitch_to_speed", false),
        ).normalized()
        loaded = true
    }

    private fun publish(value: PlaybackTuning): PlaybackTuning {
        val next = value.normalized()
        state.value = next
        loaded = true
        return next
    }
}
