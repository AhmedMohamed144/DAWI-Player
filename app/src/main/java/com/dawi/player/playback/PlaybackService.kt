package com.dawi.player.playback

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaMetadata
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.MediaSession.ControllerInfo
import androidx.media3.session.MediaSession.ConnectionResult.AcceptedResultBuilder
import androidx.media3.common.util.UnstableApi
import androidx.annotation.MainThread
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.room.withTransaction
import androidx.media3.common.MediaItem
import com.dawi.player.data.PlaylistRepository
import com.dawi.player.library.LocalMediaRepository
import com.dawi.player.library.LibraryFilter
import com.dawi.player.library.MediaEntry
import com.dawi.player.widget.DawiWidgetProvider
import com.dawi.player.widget.WidgetCommandSingleFlight
import com.dawi.player.data.PlayEventEntity
import com.dawi.player.data.PlayRules
import com.dawi.player.data.DawiDatabase
import com.dawi.player.data.TrackStatsEntity
import com.dawi.player.MainActivity
import com.dawi.player.R
import com.dawi.player.widget.WidgetStateStore
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.AudioManager
import android.database.ContentObserver
import android.os.Handler
import android.provider.Settings
import android.net.Uri
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.Locale

object PlaybackAudioSession {
    val sessionId = MutableStateFlow(0)
}

@UnstableApi
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var audioFxController: AudioFxController? = null
    private val audioFxPreferences by lazy {
        getSharedPreferences("pulseplay_settings", MODE_PRIVATE)
    }
    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private var lastMusicVolume = -1
    private val musicVolumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maximum = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val reset = VolumeBooster.observeSystemVolume(
                this@PlaybackService,
                currentVolume = current,
                maximum = maximum,
                previousVolume = lastMusicVolume,
            )
            lastMusicVolume = current
            if (reset != null) {
                AudioFxStateStore.update(this@PlaybackService) { it.copy(volumeBoostPercent = reset) }
            }
        }
    }
    private val audioFxPreferenceListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("audio_fx_") || key == "volume_boost_percent") {
                audioFxController?.applyState(AudioFxStateStore.read(this))
            }
        }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null
    private var widgetUpdateJob: Job? = null
    private var playbackTuningJob: Job? = null
    private val widgetUpdateMutex = Mutex()
    private val widgetCommandSingleFlight = WidgetCommandSingleFlight()
    private var listenedMs = 0L
    private var sessionStartedAt = 0L
    private var currentMediaKey: String? = null
    private var currentTitle = ""
    private var currentArtist = ""
    private var currentAlbum = ""
    private var currentDurationMs = 0L
    private var currentFavorite = false
    private var favoriteGeneration = 0L

    override fun onCreate() {
        super.onCreate()
        audioFxPreferences.registerOnSharedPreferenceChangeListener(audioFxPreferenceListener)
        lastMusicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        VolumeBooster.rememberSystemVolume(this, lastMusicVolume)
        contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, musicVolumeObserver)
        val notificationProvider = DefaultMediaNotificationProvider(this)
        notificationProvider.setSmallIcon(R.drawable.ic_dawi_wave)
        setMediaNotificationProvider(notificationProvider)
        val sessionActivity = PendingIntent.getActivity(
            this,
            SESSION_ACTIVITY_REQUEST,
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(android.net.Uri.parse("dawi://now-playing"))
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(PcmEnergyProcessor()))
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build()
        }
        val player = ExoPlayer.Builder(this, renderersFactory).build()
        applyPlaybackTuning(player)
        player.setAudioAttributes(AudioAttributes.DEFAULT, true)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) {
                    PlaybackAudioSession.sessionId.value = audioSessionId
                    attachAudioFx(audioSessionId)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val session = player.audioSessionId
                if (session != 0) PlaybackAudioSession.sessionId.value = session
                if (playbackState == Player.STATE_ENDED) flushSession()
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                applyPlaybackTuning(player)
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
                    refreshFavoriteState(player, it)
                    if (metadata.artworkUri == null && metadata.artworkData == null) {
                        loadEmbeddedArtwork(player, it)
                    }
                }
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val item = player.currentMediaItem
                if (item != null) {
                    val displayName = item.localConfiguration?.uri?.lastPathSegment.orEmpty()
                    val title = mediaMetadata.title?.toString()
                        ?.takeIf { it.isNotBlank() }
                        ?: displayName.substringBeforeLast('.').trim().takeIf { it.isNotEmpty() }
                        ?: "DAWI"
                    val artist = mediaMetadata.artist?.toString()
                        ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                        ?: "Audio"
                    currentTitle = title
                    currentArtist = artist
                }
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                persistPlaybackState(player)
                updateWidgetState(player)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                persistPlaybackState(player)
                mediaSession?.setMediaButtonPreferences(mediaButtonPreferences(player))
                updateWidgetState(player)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                persistPlaybackState(player)
                updateWidgetState(player)
            }
        })
        if (player.audioSessionId != 0) {
            PlaybackAudioSession.sessionId.value = player.audioSessionId
            attachAudioFx(player.audioSessionId)
        }
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(sessionCallback)
            .setMediaButtonPreferences(mediaButtonPreferences(player))
            .build()
        playbackTuningJob = scope.launch {
            PlaybackTuningStore.liveUpdates(applicationContext).collect { tuning ->
                (mediaSession?.player as? ExoPlayer)
                    ?.setPlaybackParameters(tuning.toPlaybackParameters())
            }
        }
        startTicker(player)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_SET_VOLUME_BOOST) {
            val percent = intent.getIntExtra(EXTRA_VOLUME_BOOST_PERCENT, VolumeBooster.savedPercent(this))
            audioFxController?.applyState(
                AudioFxStateStore.update(this) { it.copy(volumeBoostPercent = percent) },
            )
        }
        if (action != null && isWidgetCommand(action)) {
            android.util.Log.i("DAWI_WIDGET", "Service received widget action: $action")
        }
        val result = super.onStartCommand(intent, flags, startId)
        if (action != null && isWidgetCommand(action)) {
            scope.launch(Dispatchers.Main.immediate) {
                widgetCommandSingleFlight.run {
                    handleWidgetCommand(action)
                }
            }
        }
        return result
    }

    @MainThread
    private suspend fun handleWidgetCommand(action: String) {
        val player = mediaSession?.player as? ExoPlayer ?: return
        if (player.currentMediaItem == null && !restoreLastSession(player)) {
            android.util.Log.w(TAG, "Widget action $action has no restorable playback queue.")
            return
        }
        when (action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    player.play()
                }
            }
            ACTION_WIDGET_NEXT -> {
                if (player.hasNextMediaItem()) player.seekToNextMediaItem()
                else player.seekTo(0, 0L)
            }
            ACTION_WIDGET_PREV -> {
                if (player.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
                    player.seekTo(0L)
                } else if (player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                } else {
                    player.seekTo(0L)
                }
            }
            ACTION_WIDGET_SHUFFLE -> player.shuffleModeEnabled = !player.shuffleModeEnabled
            ACTION_WIDGET_REPEAT -> {
                player.repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }
            ACTION_WIDGET_FAVORITE -> toggleWidgetFavorite(player)
        }
        android.util.Log.i("DAWI_WIDGET", "Executed widget action: $action")
        updateWidgetState(player)
    }

    @MainThread
    private suspend fun restoreLastSession(player: Player): Boolean {
        return try {
            val restored = withContext(Dispatchers.IO) {
                val saved = PlaybackSessionStore.read(applicationContext)
                val repository = LocalMediaRepository(contentResolver)
                val entries = repository.songs(
                    LibraryFilter(
                        minDurationMs = 0L,
                        excludeWhatsApp = false,
                        excludeTelegram = false,
                        hideWhatsAppVideos = false,
                    ),
                ).filter(repository::isAccessible)
                val byId = entries.associateBy { it.id.toString() }
                val queue = PlaybackSessionRules.resolveQueue(
                    savedTrackId = saved.trackId?.takeIf { id ->
                        byId[id]?.uri?.toString() == saved.trackUri
                    },
                    savedQueueIds = saved.queueIds,
                    savedIndex = saved.index,
                    savedPositionMs = saved.positionMs,
                    availableIds = byId.keys,
                )
                val queueEntries = queue?.mediaIds?.mapNotNull(byId::get)
                    ?: entries.firstOrNull()?.let(::listOf)
                    ?: emptyList()
                if (queueEntries.isEmpty()) {
                    null
                } else {
                    Triple(
                        queueEntries.map { it.toMediaItem() },
                        queue?.startIndex ?: 0,
                        if (queue == null) 0L else queue.startPositionMs,
                    ) to saved
                }
            } ?: return false

            val (itemsAndPosition, saved) = restored
            val (items, startIndex, startPositionMs) = itemsAndPosition
            player.repeatMode = saved.repeatMode
            player.shuffleModeEnabled = saved.shuffleModeEnabled
            player.setMediaItems(items, startIndex, startPositionMs)
            player.prepare()
            true
        } catch (error: Exception) {
            android.util.Log.e(TAG, "Could not restore a session for the widget play command", error)
            false
        }
    }

    @MainThread
    private suspend fun toggleWidgetFavorite(player: Player) {
        val item = player.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri ?: return
        val mediaId = item.mediaId.toLongOrNull() ?: return
        val metadata = item.mediaMetadata
        val entry = MediaEntry(
            id = mediaId,
            uri = uri,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString().orEmpty(),
            durationMs = player.duration.coerceAtLeast(0L),
        )
        val nextFavorite = !currentFavorite
        favoriteGeneration++
        currentFavorite = nextFavorite
        WidgetStateStore.setFavorite(applicationContext, nextFavorite)
        mediaSession?.setMediaButtonPreferences(mediaButtonPreferences(player))
        DawiWidgetProvider.refreshAll(applicationContext)
        try {
            withContext(Dispatchers.IO) {
                val repository = PlaylistRepository(DawiDatabase.get(applicationContext))
                repository.setFavorite(entry, nextFavorite)
            }
        } catch (error: Exception) {
            android.util.Log.e(TAG, "Could not toggle the current track's widget favorite", error)
            if (player.currentMediaItem?.mediaId == item.mediaId) {
                favoriteGeneration++
                currentFavorite = !nextFavorite
                WidgetStateStore.setFavorite(applicationContext, !nextFavorite)
                mediaSession?.setMediaButtonPreferences(mediaButtonPreferences(player))
                DawiWidgetProvider.refreshAll(applicationContext)
            }
        }
    }

    private val favoriteCommand = SessionCommand(CUSTOM_ACTION_FAVORITE, android.os.Bundle.EMPTY)
    private val setFavoriteCommand = SessionCommand(ACTION_SET_FAVORITE, android.os.Bundle.EMPTY)

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: ControllerInfo): ConnectionResult {
            val commands = ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(favoriteCommand)
                .add(setFavoriteCommand)
                .build()
            return AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .setMediaButtonPreferences(mediaButtonPreferences(session.player))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: ControllerInfo,
            customCommand: SessionCommand,
            args: android.os.Bundle,
        ): ListenableFuture<SessionResult> {
            val action = customCommand.customAction
            if (action != CUSTOM_ACTION_FAVORITE &&
                action != ACTION_SET_FAVORITE
            ) {
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
            }
            val requestedFavorite = args.getBoolean(EXTRA_FAVORITE)
            val result = SettableFuture.create<SessionResult>()
            scope.launch(Dispatchers.Main.immediate) {
                val entry = try {
                    val item = session.player.currentMediaItem
                        ?: throw IllegalStateException("No track is loaded.")
                    val uri = item.localConfiguration?.uri
                        ?: throw IllegalStateException("The current track URI is missing.")
                    val id = item.mediaId.toLongOrNull()
                        ?: throw IllegalStateException("The current track ID is invalid.")
                    val metadata = item.mediaMetadata
                    MediaEntry(
                        id = id,
                        uri = uri,
                        title = metadata.title?.toString().orEmpty(),
                        artist = metadata.artist?.toString().orEmpty(),
                        album = metadata.albumTitle?.toString().orEmpty(),
                        durationMs = session.player.duration.coerceAtLeast(0L),
                    )
                } catch (error: Exception) {
                    result.setException(error)
                    return@launch
                }
                favoriteGeneration++
                ioScope.launch {
                    try {
                        val repository = PlaylistRepository(DawiDatabase.get(applicationContext))
                        val currentlyFavorite = repository.isFavorite(entry)
                        val nextFavorite = if (action == CUSTOM_ACTION_FAVORITE) {
                            !currentlyFavorite
                        } else {
                            requestedFavorite
                        }
                        repository.setFavorite(entry, nextFavorite)
                        WidgetStateStore.setFavorite(applicationContext, nextFavorite)
                        DawiWidgetProvider.refreshAll(applicationContext)
                        scope.launch(Dispatchers.Main.immediate) {
                            currentFavorite = nextFavorite
                            mediaSession?.let { activeSession ->
                                activeSession.setMediaButtonPreferences(mediaButtonPreferences(activeSession.player))
                            }
                            result.set(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                    } catch (error: Exception) {
                        result.setException(error)
                    }
                }
            }

            return result
        }

        override fun onPlaybackResumption(
            session: MediaSession,
            controller: ControllerInfo,
        ): ListenableFuture<MediaItemsWithStartPosition> {
            val result = SettableFuture.create<MediaItemsWithStartPosition>()
            ioScope.launch {
                try {
                    val saved = PlaybackSessionStore.read(applicationContext)
                    val repository = LocalMediaRepository(contentResolver)
                    val entries = repository.songs(
                        LibraryFilter(
                            minDurationMs = 0L,
                            excludeWhatsApp = false,
                            excludeTelegram = false,
                            hideWhatsAppVideos = false,
                        ),
                    ).filter(repository::isAccessible)
                    val byId = entries.associateBy { it.id.toString() }
                    val restored = PlaybackSessionRules.resolveQueue(
                        savedTrackId = saved.trackId?.takeIf { id ->
                            byId[id]?.uri?.toString() == saved.trackUri
                        },
                        savedQueueIds = saved.queueIds,
                        savedIndex = saved.index,
                        savedPositionMs = saved.positionMs,
                        availableIds = byId.keys,
                    )
                    val queueEntries = restored?.mediaIds?.mapNotNull(byId::get)
                        ?: entries.firstOrNull()?.let(::listOf)
                        ?: emptyList()
                    if (queueEntries.isEmpty()) {
                        throw IllegalStateException("No accessible audio tracks are available for playback resumption.")
                    }
                    val startIndex = restored?.startIndex ?: 0
                    val startPosition = PlaybackSessionRules.startPositionMs(
                        isColdStartRestore = restored != null,
                        savedPositionMs = restored?.startPositionMs ?: 0L,
                    )
                    scope.launch {
                        session.player.repeatMode = saved.repeatMode
                        session.player.shuffleModeEnabled = saved.shuffleModeEnabled
                        result.set(
                            MediaItemsWithStartPosition(
                                queueEntries.map { it.toMediaItem() },
                                startIndex,
                                startPosition,
                            ),
                        )
                    }
                } catch (error: Exception) {
                    result.setException(error)
                }
            }
            return result
        }
    }

    private fun MediaEntry.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .apply {
                        val artwork = customCoverPath ?: albumCoverPath
                        if (artwork != null && java.io.File(artwork).isFile) {
                            setArtworkUri(Uri.fromFile(java.io.File(artwork)))
                        }
                    }
                    .build(),
            )
            .build()

    @MainThread
    private fun mediaButtonPreferences(player: Player): List<CommandButton> = listOf(
        CommandButton.Builder(CommandButton.ICON_PREVIOUS)
            .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
            .setDisplayName("Previous")
            .setSlots(CommandButton.SLOT_BACK)
            .build(),
        CommandButton.Builder(CommandButton.ICON_PLAY)
            .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
            .setDisplayName("Play or pause")
            .setSlots(CommandButton.SLOT_CENTRAL)
            .build(),
        CommandButton.Builder(CommandButton.ICON_NEXT)
            .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
            .setDisplayName("Next")
            .setSlots(CommandButton.SLOT_FORWARD)
            .build(),
        CommandButton.Builder(if (currentFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setCustomIconResId(R.drawable.ic_notification_heart)
            .setSessionCommand(favoriteCommand)
            .setDisplayName("Favorite")
            .setSlots(CommandButton.SLOT_BACK_SECONDARY)
            .build(),
        CommandButton.Builder(if (player.shuffleModeEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF)
            .setCustomIconResId(R.drawable.ic_notification_shuffle)
            .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE)
            .setDisplayName("Shuffle")
            .setSlots(CommandButton.SLOT_FORWARD_SECONDARY)
            .build(),
    )

    @MainThread
    private fun persistPlaybackState(player: Player, synchronous: Boolean = false) {
        if (!PlaybackSessionStore.persist(this, player, synchronous)) {
            android.util.Log.e(TAG, "Playback session state could not be persisted.")
        }
    }

    private fun refreshFavoriteState(player: Player, item: MediaItem) {
        val mediaId = item.mediaId.toLongOrNull() ?: return
        val generation = favoriteGeneration
        ioScope.launch {
            val favorite = try {
                DawiDatabase.get(applicationContext)
                    .playlistDao()
                    .getTrackStats(mediaId.toString())
                    ?.isFavorite == true
            } catch (error: RuntimeException) {
                android.util.Log.e(TAG, "Could not read the current track's favorite state", error)
                return@launch
            }
            scope.launch {
                if (generation == favoriteGeneration && player.currentMediaItem?.mediaId == item.mediaId) {
                    currentFavorite = favorite
                    WidgetStateStore.setFavorite(applicationContext, favorite)
                    mediaSession?.setMediaButtonPreferences(mediaButtonPreferences(player))
                    DawiWidgetProvider.refreshAll(applicationContext)
                }
            }
        }
    }

    private fun loadEmbeddedArtwork(player: Player, item: MediaItem) {
        val uri = item.localConfiguration?.uri ?: return
        ioScope.launch {
            try {
                val artwork = readEmbeddedArtwork(uri) ?: return@launch
                scope.launch {
                    val index = player.currentMediaItemIndex
                    val current = player.currentMediaItem
                    if (current?.mediaId == item.mediaId && index >= 0) {
                        val metadata = current.mediaMetadata.buildUpon()
                            .setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                            .build()
                        player.replaceMediaItem(index, current.buildUpon().setMediaMetadata(metadata).build())
                    }
                }
            } catch (error: RuntimeException) {
                android.util.Log.w(TAG, "Could not load notification artwork", error)
            }
        }
    }

    private fun readEmbeddedArtwork(uri: Uri): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(this, uri)
            val embedded = retriever.embeddedPicture ?: return null
            if (embedded.size > MAX_EMBEDDED_ARTWORK_BYTES) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(embedded, 0, embedded.size, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_NOTIFICATION_ART_DIMENSION) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(
                embedded,
                0,
                embedded.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                },
            ) ?: return null
            ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)) return null
                bitmap.recycle()
                output.toByteArray()
            }
        } finally {
            retriever.release()
        }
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

    @MainThread
    private fun updateWidgetState(player: ExoPlayer) {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = scope.launch(Dispatchers.Main.immediate) {
            dispatchWidgetSnapshot(
                captureDispatcher = Dispatchers.Main.immediate,
                ioDispatcher = Dispatchers.IO,
                capture = { captureWidgetPlaybackSnapshot(player) },
                update = { snapshot ->
                    widgetUpdateMutex.withLock {
                        WidgetStateStore.updateServicePlayback(
                            context = this@PlaybackService,
                            mediaKey = snapshot.mediaKey,
                            title = snapshot.title,
                            artist = snapshot.artist,
                            album = snapshot.album,
                            uri = snapshot.uri,
                            artworkUri = snapshot.artworkUri,
                            artworkData = snapshot.artworkData,
                            playing = snapshot.playing,
                            positionMs = snapshot.positionMs,
                            durationMs = snapshot.durationMs,
                            shuffleModeEnabled = snapshot.shuffleModeEnabled,
                            repeatMode = snapshot.repeatMode,
                        )
                    }
                },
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
            val database = DawiDatabase.get(applicationContext)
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
        mediaSession?.player?.let { persistPlaybackState(it, synchronous = true) }
        super.onTaskRemoved(rootIntent)
    }

    private fun attachAudioFx(audioSessionId: Int) {
        audioFxController?.close()
        audioFxController = AudioFxController(audioSessionId) { message ->
            android.util.Log.w(TAG, message)
        }.also { it.applyState(AudioFxStateStore.read(this)) }
    }

    private fun applyPlaybackTuning(player: ExoPlayer) {
        player.setPlaybackParameters(PlaybackTuningStore.read(this).toPlaybackParameters())
    }

    override fun onDestroy() {
        flushSession()
        mediaSession?.player?.let { persistPlaybackState(it, synchronous = true) }
        tickerJob?.cancel()
        widgetUpdateJob?.cancel()
        playbackTuningJob?.cancel()
        scope.cancel()
        ioScope.cancel()
        audioFxPreferences.unregisterOnSharedPreferenceChangeListener(audioFxPreferenceListener)
        contentResolver.unregisterContentObserver(musicVolumeObserver)
        audioFxController?.close()
        audioFxController = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        PlaybackAudioSession.sessionId.value = 0
        super.onDestroy()
    }

    companion object {
        const val ACTION_SET_VOLUME_BOOST = "com.dawi.player.action.SET_VOLUME_BOOST"
        const val EXTRA_VOLUME_BOOST_PERCENT = "volume_boost_percent"
        const val ACTION_WIDGET_PLAY_PAUSE = "com.dawi.player.widget.action.PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.dawi.player.widget.action.NEXT"
        const val ACTION_WIDGET_PREV = "com.dawi.player.widget.action.PREV"
        const val ACTION_WIDGET_SHUFFLE = "com.dawi.player.widget.action.SHUFFLE"
        const val ACTION_WIDGET_REPEAT = "com.dawi.player.widget.action.REPEAT"
        const val ACTION_WIDGET_FAVORITE = "com.dawi.player.widget.action.FAVORITE"
        const val ACTION_SET_FAVORITE = "com.dawi.player.action.SET_FAVORITE"
        const val EXTRA_FAVORITE = "favorite"
        private const val SESSION_ACTIVITY_REQUEST = 701
        private const val MAX_NOTIFICATION_ART_DIMENSION = 512
        private const val MAX_EMBEDDED_ARTWORK_BYTES = 12 * 1024 * 1024
        private const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
        private const val TAG = "PlaybackService"
        private const val CUSTOM_ACTION_FAVORITE = "com.dawi.player.action.TOGGLE_FAVORITE"

        fun isWidgetCommand(action: String): Boolean = action in setOf(
            ACTION_WIDGET_PLAY_PAUSE,
            ACTION_WIDGET_NEXT,
            ACTION_WIDGET_PREV,
            ACTION_WIDGET_SHUFFLE,
            ACTION_WIDGET_REPEAT,
            ACTION_WIDGET_FAVORITE,
        )
    }
}
