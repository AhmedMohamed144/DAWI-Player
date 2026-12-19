package com.pulseplay.playback

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.flow.MutableStateFlow

object PlaybackAudioSession {
    val sessionId = MutableStateFlow(0)
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (audioSessionId != 0) PlaybackAudioSession.sessionId.value = audioSessionId
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    val session = audioSessionId
                    if (session != 0) PlaybackAudioSession.sessionId.value = session
                }
            })
        }
        if (player.audioSessionId != 0) {
            PlaybackAudioSession.sessionId.value = player.audioSessionId
        }
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        PlaybackAudioSession.sessionId.value = 0
        super.onDestroy()
    }
}
