package com.pulseplay.playback

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.room.withTransaction
import androidx.media3.common.MediaItem
import com.pulseplay.data.PlayEventEntity
import com.pulseplay.data.PlayRules
import com.pulseplay.data.PulsePlayDatabase
import com.pulseplay.data.TrackStatsEntity
import com.pulseplay.widget.WidgetStateStore
import java.util.Calendar
import java.util.Locale

object PlaybackAudioSession {
    val sessionId = MutableStateFlow(0)
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null
    private var listenedMs = 0L
    private var sessionStartedAt = 0L
    private var currentMediaKey: String? = null
    private var currentTitle = ""
    private var currentArtist = ""
    private var currentAlbum = ""
    private var currentDurationMs = 0L

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build()
        player.setAudioAttributes(AudioAttributes.DEFAULT, true)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) PlaybackAudioSession.sessionId.value = audioSessionId
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val session = player.audioSessionId
                if (session != 0) PlaybackAudioSession.sessionId.value = session
                if (playbackState == Player.STATE_ENDED) flushSession()
                updateWidgetState(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateWidgetState(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                flushSession()
                mediaItem?.let {
                    currentMediaKey = it.mediaId
                    val metadata = it.mediaMetadata
                    currentTitle = metadata.title?.toString().orEmpty()
                    currentArtist = metadata.artist?.toString().orEmpty()
                    currentAlbum = metadata.albumTitle?.toString().orEmpty()
                    currentDurationMs = player.duration.coerceAtLeast(0L)
                    sessionStartedAt = System.currentTimeMillis()
                    listenedMs = 0L
                }
                updateWidgetState(player)
            }
        })
        if (player.audioSessionId != 0) {
            PlaybackAudioSession.sessionId.value = player.audioSessionId
        }
        mediaSession = MediaSession.Builder(this, player).build()
        startTicker(player)
    }

    private fun startTicker(player: ExoPlayer) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastTick = System.currentTimeMillis()
            var widgetUpdateAt = lastTick
            while (isActive) {
                delay(1_000)
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTick).coerceIn(0L, 2_000L)
                lastTick = now
                if (player.isPlaying &&
                    player.playWhenReady &&
                    player.playbackState == Player.STATE_READY &&
                    currentMediaKey != null
                ) {
                    listenedMs += elapsed
                }
                if (now - widgetUpdateAt >= 10_000L) {
                    widgetUpdateAt = now
                    updateWidgetState(player)
                }
            }
        }
    }

    private fun updateWidgetState(player: ExoPlayer) {
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val playing = player.isPlaying
        val positionMs = player.currentPosition
        val durationMs = player.duration
        ioScope.launch {
            WidgetStateStore.updateServicePlayback(
                context = this@PlaybackService,
                mediaKey = item?.mediaId,
                title = metadata?.title?.toString().orEmpty(),
                artist = metadata?.artist?.toString().orEmpty(),
                album = metadata?.albumTitle?.toString().orEmpty(),
                uri = item?.localConfiguration?.uri,
                playing = playing,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }

    private fun flushSession() {
        val key = currentMediaKey ?: return
        val listened = listenedMs
        if (!PlayRules.shouldFlush(listened)) {
            listenedMs = 0L
            sessionStartedAt = 0L
            return
        }
        val counted = PlayRules.counted(listened, currentDurationMs)
        val skipped = PlayRules.skipped(listened, counted)
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = sessionStartedAt.coerceAtLeast(1L)
        val dayKey = calendar.get(Calendar.YEAR) * 10000 +
            (calendar.get(Calendar.MONTH) + 1) * 100 +
            calendar.get(Calendar.DAY_OF_MONTH)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val event = PlayEventEntity(
            mediaKey = key,
            title = currentTitle,
            artist = currentArtist,
            album = currentAlbum,
            durationMs = currentDurationMs,
            listenedMs = listened,
            startedAt = sessionStartedAt,
            dayKey = dayKey,
            hourOfDay = hour,
            dayOfWeek = dayOfWeek,
            counted = counted,
            skipped = skipped,
        )
        ioScope.launch {
            val database = PulsePlayDatabase.get(applicationContext)
            val dao = database.playlistDao()
            database.withTransaction {
                dao.insertPlayEvent(event)
                val existing = dao.getTrackStats(key)
                dao.upsertTrackStats(
                    (existing ?: TrackStatsEntity(mediaKey = key)).copy(
                        playCount = existing?.playCount?.plus(if (counted) 1 else 0) ?: if (counted) 1 else 0,
                        skipCount = existing?.skipCount?.plus(if (skipped) 1 else 0) ?: if (skipped) 1 else 0,
                        totalListenedMs = (existing?.totalListenedMs ?: 0L) + listened,
                        lastPlayedAt = if (counted) event.startedAt else existing?.lastPlayedAt,
                        firstPlayedAt = existing?.firstPlayedAt ?: if (counted) event.startedAt else null,
                    ),
                )
            }
        }
        listenedMs = 0L
        sessionStartedAt = System.currentTimeMillis()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        flushSession()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        flushSession()
        tickerJob?.cancel()
        scope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        PlaybackAudioSession.sessionId.value = 0
        super.onDestroy()
    }
}
