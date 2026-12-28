package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.util.TypedValue
import android.view.SurfaceView
import android.view.PixelCopy
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.dawi.player.library.MediaEntry
import com.dawi.player.playback.SubtitleCue
import com.dawi.player.playback.SubtitleCues
import com.dawi.player.playback.AudioFxController
import com.dawi.player.playback.AudioFxStateStore
import com.dawi.player.playback.PlaybackService
import com.dawi.player.playback.PlaybackAudioSession
import com.dawi.player.playback.VideoNavigationRules
import com.dawi.player.ui.theme.PulsePalette
import com.dawi.player.ui.theme.PulseTheme
import com.dawi.player.ui.theme.TextPrimary
import com.dawi.player.ui.theme.pulsePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val SPEED_PRESETS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

@Composable
fun VideoPlayerScreen(
    entry: MediaEntry,
    videos: List<MediaEntry>,
    onVideoSelected: (MediaEntry) -> Unit,
    onClose: () -> Unit,
    palette: PulsePalette = pulsePalette(PulseTheme.DawiMidnight),
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    val playbackPreferences = remember(context) {
        context.getSharedPreferences("video_playback_positions", Context.MODE_PRIVATE)
    }
    val serviceControllerFuture = remember(context) {
        MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, PlaybackService::class.java)),
        ).buildAsync()
    }
    val resumeKey = "video_position_${entry.id}"
    val player = remember(entry.uri, entry.id) {
        ExoPlayer.Builder(context).build().apply {
            val savedPosition = playbackPreferences.getLong(resumeKey, 0L).coerceAtLeast(0L)
            setMediaItem(MediaItem.fromUri(entry.uri), savedPosition)
            prepare()
            playWhenReady = true
        }
    }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    var pendingScreenshot by remember { mutableStateOf<Bitmap?>(null) }
    var serviceController by remember { mutableStateOf<MediaController?>(null) }
    val controlsVisibleState = remember { mutableStateOf(true) }
    var controlsVisible by controlsVisibleState
    var controlsActivityTick by remember { mutableIntStateOf(0) }
    var gestureLabelRevision by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var locked by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf("Fit") }
    var speedIndex by remember { mutableIntStateOf(1) }
    var immersive by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var showTrackMenu by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showAudioEffects by remember { mutableStateOf(false) }
    var showSubtitleStyle by remember { mutableStateOf(false) }
    var subtitleCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitleOffsetMs by remember { mutableLongStateOf(0L) }
    var subtitleActive by remember { mutableStateOf(false) }
    var subtitleFontSize by remember { mutableFloatStateOf(18f) }
    var subtitleBold by remember { mutableStateOf(true) }
    var subtitleContrast by remember { mutableFloatStateOf(0.62f) }
    var leftRipple by remember { mutableIntStateOf(0) }
    var rightRipple by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var loopStartMs by remember { mutableLongStateOf(-1L) }
    var loopEndMs by remember { mutableLongStateOf(-1L) }
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }
    var seekIntervalSeconds by remember { mutableIntStateOf(10) }
    var playerAudioSessionId by remember { mutableIntStateOf(0) }
    var activeFxController by remember { mutableStateOf<AudioFxController?>(null) }
    var serviceHandoff by remember { mutableStateOf(false) }
    var playInBackground by remember {
        mutableStateOf(playbackPreferences.getBoolean("video_background_audio_enabled", false))
    }
    val audioFxState by AudioFxStateStore.observe(context).collectAsState()
    val serviceAudioSessionId by PlaybackAudioSession.sessionId.collectAsState()
    val originalOrientation = remember(activity) { activity?.requestedOrientation }
    val brightnessText = stringResource(R.string.brightness)
    val volumeText = stringResource(R.string.volume)
    val unsupportedText = stringResource(R.string.video_error_unsupported)
    val subtitleFailedText = stringResource(R.string.video_subtitle_failed)
    val subtitleLoadedText = stringResource(R.string.video_subtitle_loaded)
    val speedText = stringResource(R.string.speed)
    val screenshotFailedText = stringResource(R.string.video_screenshot_failed)
    val screenshotSavedText = stringResource(R.string.video_screenshot_saved)
    val sleepFinishedText = stringResource(R.string.video_sleep_timer_finished)

    fun revealControls() {
        controlsVisible = true
        controlsActivityTick++
    }

    fun showGestureLabel(label: String) {
        gestureLabel = label
        gestureLabelRevision++
    }

    fun saveResumePosition() {
        val currentPosition = player.currentPosition.coerceAtLeast(0L)
        val currentDuration = player.duration
        playbackPreferences.edit().apply {
            if (currentDuration > 0L && currentPosition >= currentDuration - currentDuration / 20L) {
                remove(resumeKey)
            } else {
                putLong(resumeKey, currentPosition)
            }
        }.apply()
    }

    DisposableEffect(serviceControllerFuture) {
        val listener = Runnable {
            serviceController = runCatching { serviceControllerFuture.get() }.getOrNull()
        }
        serviceControllerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose { MediaController.releaseFuture(serviceControllerFuture) }
    }

    DisposableEffect(activity, player) {
        val window = activity?.window
        if (activity != null) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            saveResumePosition()
            if (VideoNavigationRules.shouldPauseLocalPlaybackOnLifecycleLeave(
                    playbackPreferences.getBoolean("video_background_audio_enabled", false),
                )
            ) {
                player.pause()
                serviceController?.pause()
            }
            if (activity != null && originalOrientation != null) {
                activity.requestedOrientation = originalOrientation
                window?.let {
                    WindowCompat.getInsetsController(it, it.decorView)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
            }
            player.release()
        }
    }
    DisposableEffect(activity, immersive) {
        val window = activity?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                if (immersive) hide(WindowInsetsCompat.Type.systemBars())
                else show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                    duration = player.duration.takeIf { it > 0L } ?: 0L
                    position = player.currentPosition.coerceAtLeast(0L)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = unsupportedText
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            delay(250L)
        }
    }
    LaunchedEffect(player) {
        while (true) {
            val sessionId = player.audioSessionId
            if (sessionId != playerAudioSessionId) playerAudioSessionId = sessionId
            delay(500L)
        }
    }
    DisposableEffect(playerAudioSessionId, serviceHandoff) {
        val controller = if (playerAudioSessionId != 0 && !serviceHandoff) {
            AudioFxController(playerAudioSessionId) { message ->
                android.util.Log.w("DAWI_VIDEO_FX", message)
            }
        } else {
            null
        }
        activeFxController = controller
        onDispose {
            controller?.close()
            if (activeFxController === controller) activeFxController = null
        }
    }
    LaunchedEffect(activeFxController, audioFxState) {
        activeFxController?.applyState(audioFxState)
    }
    LaunchedEffect(
        controlsVisible,
        controlsActivityTick,
        locked,
        showQueue,
        showSleepTimer,
        showTrackMenu,
        showSubtitleStyle,
        showAudioEffects,
    ) {
        val overlay = VideoNavigationRules.ControlOverlayState(
            locked = locked,
            queueVisible = showQueue,
            sleepTimerVisible = showSleepTimer,
            trackMenuVisible = showTrackMenu,
            subtitleStyleVisible = showSubtitleStyle,
            audioEffectsVisible = showAudioEffects,
        )
        if (VideoNavigationRules.shouldAutoHideControls(controlsVisible, overlay)) {
            delay(3_000L)
            controlsVisible = false
        }
    }
    LaunchedEffect(player, entry.id) {
        while (true) {
            saveResumePosition()
            delay(5_000L)
        }
    }
    LaunchedEffect(serviceController, player, serviceHandoff) {
        if (!serviceHandoff) serviceController?.pause()
    }
    LaunchedEffect(player, loopStartMs, loopEndMs) {
        if (loopStartMs >= 0L && loopEndMs > loopStartMs) {
            while (true) {
                if (player.isPlaying && player.currentPosition >= loopEndMs) {
                    player.seekTo(loopStartMs)
                }
                delay(100L)
            }
        }
    }
    LaunchedEffect(player, sleepDeadlineMs) {
        if (sleepDeadlineMs > 0L) {
            delay((sleepDeadlineMs - System.currentTimeMillis()).coerceAtLeast(0L))
            player.pause()
            sleepDeadlineMs = 0L
            showGestureLabel(sleepFinishedText)
        }
    }
    LaunchedEffect(gestureLabel, gestureLabelRevision) {
        if (gestureLabel != null) {
            delay(1_200L)
            gestureLabel = null
        }
    }
    LaunchedEffect(entry.uri) {
        subtitleCues = emptyList()
        subtitleOffsetMs = 0L
        subtitleActive = false
        zoomScale = 1f
        loopStartMs = -1L
        loopEndMs = -1L
        sleepDeadlineMs = 0L
    }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
        val mime = context.contentResolver.getType(uri)
        val format = SubtitleCues.detect(displayName, mime)
        if (format == null) {
            showGestureLabel(subtitleFailedText)
            return@rememberLauncherForActivityResult
        }
        val source = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        val cues = source?.let { SubtitleCues.parse(format, it) }.orEmpty()
        if (cues.isEmpty()) {
            showGestureLabel(subtitleFailedText)
            return@rememberLauncherForActivityResult
        }
        subtitleCues = cues
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        subtitleActive = true
        showGestureLabel(subtitleLoadedText)
        revealControls()
    }
    val screenshotPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bitmap = pendingScreenshot
        pendingScreenshot = null
        if (uri == null || bitmap == null) {
            bitmap?.recycle()
            return@rememberLauncherForActivityResult
        }
        val saved = runCatching {
            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open the selected image destination")
            output.use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
        }.isSuccess
        bitmap.recycle()
        showGestureLabel(if (saved) screenshotSavedText else screenshotFailedText)
    }

    fun cycleSpeed() {
        speedIndex = (speedIndex + 1) % SPEED_PRESETS.size
        player.setPlaybackSpeed(SPEED_PRESETS[speedIndex])
        revealControls()
    }

    fun seekBy(offsetMs: Long) {
        val target = VideoNavigationRules.seekTargetMs(player.currentPosition, player.duration, offsetMs)
        player.seekTo(target)
        revealControls()
    }

    val selectedIndex = videos.indexOfFirst { it.id == entry.id }
    fun switchVideo(direction: Int) {
        val index = VideoNavigationRules.neighborIndex(selectedIndex, videos.size, direction) ?: return
        onVideoSelected(videos[index])
    }

    fun saveScreenshot() {
        revealControls()
        val surface = playerView?.videoSurfaceView as? SurfaceView
        if (surface == null || surface.width <= 0 || surface.height <= 0) {
            showGestureLabel(screenshotFailedText)
            return
        }
        val bitmap = Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(surface, bitmap, { result ->
            if (result == PixelCopy.SUCCESS) {
                pendingScreenshot = bitmap
                screenshotPicker.launch("${entry.id}.png")
            } else {
                bitmap.recycle()
                showGestureLabel(screenshotFailedText)
            }
        }, Handler(Looper.getMainLooper()))
    }

    fun startServiceAudio(controller: MediaController, positionMs: Long) {
        val item = MediaItem.Builder()
            .setMediaId(entry.id.toString())
            .setUri(entry.uri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(entry.title).build())
            .build()
        player.pause()
        controller.setMediaItem(item, positionMs.coerceAtLeast(0L))
        controller.prepare()
        controller.play()
        serviceHandoff = true
    }

    fun handoffToService() {
        if (!playInBackground) {
            player.pause()
            serviceController?.pause()
            return
        }
        val controller = serviceController ?: return
        if (!player.isPlaying) return
        startServiceAudio(controller, player.currentPosition)
    }

    fun reclaimFromService() {
        val controller = serviceController ?: return
        if (!serviceHandoff) return
        val servicePosition = controller.currentPosition.coerceAtLeast(0L)
        controller.pause()
        player.seekTo(servicePosition)
        player.play()
        serviceHandoff = false
        revealControls()
    }

    fun closeWithAudioHandoff() {
        if (!playInBackground) {
            player.pause()
            serviceController?.pause()
            onClose()
            return
        }
        val controller = serviceController
        if (!player.isPlaying) {
            onClose()
        } else if (controller != null) {
            startServiceAudio(controller, player.currentPosition)
            onClose()
        } else {
            val savedPosition = player.currentPosition
            player.pause()
            serviceControllerFuture.addListener({
                runCatching { serviceControllerFuture.get() }.getOrNull()?.let { resolved ->
                    serviceController = resolved
                    startServiceAudio(resolved, savedPosition)
                }
                onClose()
            }, ContextCompat.getMainExecutor(context))
        }
    }

    val subtitleCaptionStyle = remember(subtitleBold, subtitleContrast) {
        CaptionStyleCompat(
            android.graphics.Color.WHITE,
            android.graphics.Color.argb((subtitleContrast * 255f).toInt(), 0, 0, 0),
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            android.graphics.Color.BLACK,
            if (subtitleBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT,
        )
    }

    DisposableEffect(lifecycleOwner, serviceController, serviceHandoff, playInBackground, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> if (VideoNavigationRules.shouldPauseLocalPlaybackOnLifecycleLeave(playInBackground)) {
                    player.pause()
                    serviceController?.pause()
                }
                Lifecycle.Event.ON_STOP -> if (VideoNavigationRules.shouldHandOffToBackground(playInBackground)) {
                    handoffToService()
                } else {
                    player.pause()
                    serviceController?.pause()
                }
                Lifecycle.Event.ON_START -> if (VideoNavigationRules.shouldReclaimBackgroundPlayback(playInBackground)) reclaimFromService()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            handoffToService()
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    BackHandler(onBack = ::closeWithAudioHandoff)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    this.player = player
                    resizeMode = resizeFor(aspectMode)
                    keepScreenOn = true
                    subtitleView?.setStyle(subtitleCaptionStyle)
                    subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleFontSize)
                    playerView = this
                }
            },
            modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = zoomScale, scaleY = zoomScale),
            update = {
                it.player = player
                it.resizeMode = resizeFor(aspectMode)
                it.subtitleView?.setStyle(subtitleCaptionStyle)
                it.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleFontSize)
            },
            onRelease = {
                if (playerView === it) playerView = null
            },
        )
        val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
        Box(
            Modifier.fillMaxSize()
                .pointerInput(player, locked, speedIndex, seekIntervalSeconds, duration, activity, audioManager) {
                    var lastTapUptime = Long.MIN_VALUE
                    var speedBoosted = false
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downPosition = down.position
                        var released = false
                        var moved = false
                        var releaseUptime = down.uptimeMillis
                        var gestureMode = 0
                        var dragStartMs = player.currentPosition.coerceAtLeast(0L)
                        var dragOffsetMs = 0f
                        var seekTargetMs = dragStartMs
                        var brightness = activity?.window?.attributes?.screenBrightness
                            ?.takeIf { it >= 0f } ?: 0.5f
                        var volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        var unprocessedVolumeDrag = 0f
                        var pinchStartDistance = 0f
                        var longPressTriggered = false

                        while (!released) {
                            val event = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                awaitPointerEvent(PointerEventPass.Initial)
                            }
                            if (event == null) {
                                if (!locked && !moved && gestureMode == 0 && !longPressTriggered) {
                                    longPressTriggered = true
                                    gestureMode = 4
                                    speedBoosted = true
                                    player.setPlaybackSpeed(2f)
                                    revealControls()
                                    showGestureLabel("$speedText 2.00x")
                                }
                                continue
                            }

                            val pressedPointers = event.changes.filter { it.pressed }
                            if (pressedPointers.size >= 2) {
                                if (gestureMode != 3) {
                                    gestureMode = 3
                                    val first = pressedPointers[0].position
                                    val second = pressedPointers[1].position
                                    pinchStartDistance = kotlin.math.hypot(
                                        (second.x - first.x).toDouble(),
                                        (second.y - first.y).toDouble(),
                                    ).toFloat().coerceAtLeast(1f)
                                }
                                if (!locked && pinchStartDistance > 0f) {
                                    val first = pressedPointers[0].position
                                    val second = pressedPointers[1].position
                                    val currentDistance = kotlin.math.hypot(
                                        (second.x - first.x).toDouble(),
                                        (second.y - first.y).toDouble(),
                                    ).toFloat().coerceAtLeast(1f)
                                    zoomScale = VideoNavigationRules.zoomScaleAfterPinch(
                                        zoomScale,
                                        currentDistance / pinchStartDistance,
                                    )
                                    pinchStartDistance = currentDistance
                                    revealControls()
                                }
                                pressedPointers.forEach { it.consume() }
                                continue
                            }

                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            released = event.changes.none { it.pressed }
                            if (change != null) {
                                val changeDistance = change.positionChange().getDistance()
                                if (changeDistance > viewConfiguration.touchSlop) moved = true

                                if (!locked && gestureMode == 0 && moved) {
                                    val leftThird = size.width * 0.28f
                                    val rightThird = size.width * 0.72f
                                    gestureMode = when {
                                        downPosition.x < leftThird -> 1
                                        downPosition.x >= rightThird -> 2
                                        else -> 5
                                    }
                                    if (gestureMode == 5) {
                                        dragStartMs = player.currentPosition.coerceAtLeast(0L)
                                        dragOffsetMs = 0f
                                        seekTargetMs = dragStartMs
                                        revealControls()
                                    }
                                }

                                if (!locked && gestureMode == 5 && moved) {
                                    dragOffsetMs += change.positionChange().x / size.width * 60_000f
                                    seekTargetMs = VideoNavigationRules.seekTargetMs(
                                        dragStartMs,
                                        duration,
                                        dragOffsetMs.toLong(),
                                    )
                                    showGestureLabel("${formatVideoTime(seekTargetMs)} / ${formatVideoTime(duration)}")
                                    change.consume()
                                } else if (!locked && gestureMode == 1 && moved) {
                                    val next = VideoNavigationRules.brightnessAfterDrag(
                                        brightness,
                                        change.positionChange().y,
                                        size.height.toFloat(),
                                    )
                                    brightness = next
                                    activity?.window?.let { window ->
                                        window.attributes = window.attributes.apply { screenBrightness = next }
                                    }
                                    showGestureLabel("$brightnessText ${(next * 100).toInt()}%")
                                    revealControls()
                                    change.consume()
                                } else if (!locked && gestureMode == 2 && moved) {
                                    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val adjusted = VideoNavigationRules.volumeAfterDrag(
                                        volume,
                                        unprocessedVolumeDrag,
                                        change.positionChange().y,
                                        maxVolume,
                                    )
                                    volume = adjusted.volume
                                    unprocessedVolumeDrag = adjusted.unprocessedDragPx
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                                    showGestureLabel("$volumeText ${(volume * 100 / maxVolume)}%")
                                    revealControls()
                                    change.consume()
                                }
                            }
                            if (!released) {
                                releaseUptime = event.changes.firstOrNull()?.uptimeMillis ?: down.uptimeMillis
                            } else {
                                releaseUptime = change?.uptimeMillis ?: down.uptimeMillis
                            }
                        }

                        if (speedBoosted) {
                            player.setPlaybackSpeed(SPEED_PRESETS[speedIndex])
                            speedBoosted = false
                        }
                        if (gestureMode == 5 && !locked) {
                            player.seekTo(seekTargetMs)
                            gestureLabel = null
                        }
                        if (gestureMode == 0 && !moved) {
                            val gestureDuration = releaseUptime - down.uptimeMillis
                            if (VideoNavigationRules.isSimpleTap(
                                    locked,
                                    moved,
                                    gestureDuration,
                                    viewConfiguration.longPressTimeoutMillis,
                                )
                            ) {
                                val doubleTap = VideoNavigationRules.isDoubleTap(
                                    lastTapUptime,
                                    releaseUptime,
                                    viewConfiguration.doubleTapTimeoutMillis,
                                )
                                if (doubleTap) {
                                    lastTapUptime = Long.MIN_VALUE
                                    if (downPosition.x < size.width / 2f) {
                                        seekBy(-seekIntervalSeconds * 1_000L)
                                        leftRipple++
                                        showGestureLabel(context.getString(R.string.video_seek_back_seconds, seekIntervalSeconds))
                                    } else {
                                        seekBy(seekIntervalSeconds * 1_000L)
                                        rightRipple++
                                        showGestureLabel(context.getString(R.string.video_seek_forward_seconds, seekIntervalSeconds))
                                    }
                                } else {
                                    if (controlsVisibleState.value) controlsVisibleState.value = false else revealControls()
                                    lastTapUptime = releaseUptime
                                }
                            }
                        }
                    }
                },
        )

        SeekRipple(
            leftRipple,
            stringResource(R.string.video_seek_back_seconds, seekIntervalSeconds),
            Modifier.align(Alignment.CenterStart).padding(start = 48.dp),
        )
        SeekRipple(
            rightRipple,
            stringResource(R.string.video_seek_forward_seconds, seekIntervalSeconds),
            Modifier.align(Alignment.CenterEnd).padding(end = 48.dp),
        )

        val activeCue = SubtitleCues.active(subtitleCues, position, subtitleOffsetMs)
        if (activeCue != null) {
            Text(
                activeCue.text,
                color = Color.White,
                fontSize = subtitleFontSize.sp,
                fontWeight = if (subtitleBold) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                style = TextStyle(textDirection = TextDirection.Content),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible) 132.dp else 40.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = subtitleContrast))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = ::closeWithAudioHandoff) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = TextPrimary)
                }
                Text(entry.title, color = TextPrimary, maxLines = 1, modifier = Modifier.widthIn(max = 140.dp))
                IconButton(onClick = {
                    playInBackground = !playInBackground
                    playbackPreferences.edit().putBoolean("video_background_audio_enabled", playInBackground).apply()
                    if (!playInBackground && serviceHandoff) {
                        serviceController?.pause()
                        serviceHandoff = false
                    }
                    revealControls()
                }) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.video_play_in_background),
                        tint = if (playInBackground) palette.accent else TextPrimary,
                    )
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = stringResource(R.string.video_queue), tint = TextPrimary)
                }
                IconButton(onClick = { showSleepTimer = true }) {
                    Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.video_sleep_timer), tint = if (sleepDeadlineMs > 0L) palette.accent else TextPrimary)
                }
                IconButton(onClick = ::saveScreenshot) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = stringResource(R.string.video_screenshot), tint = TextPrimary)
                }
                IconButton(onClick = { subtitlePicker.launch(arrayOf("text/plain", "application/x-subrip", "text/vtt", "application/octet-stream")) }) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.video_subtitles), tint = if (subtitleActive) palette.accent else TextPrimary)
                }
                IconButton(onClick = { showSubtitleStyle = true }) {
                    Icon(Icons.Rounded.ClosedCaption, contentDescription = stringResource(R.string.video_subtitle_style), tint = TextPrimary)
                }
                IconButton(onClick = { showAudioEffects = true }) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = stringResource(R.string.sound_studio), tint = TextPrimary)
                }
                IconButton(onClick = { showTrackMenu = true }) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = stringResource(R.string.video_tracks), tint = TextPrimary)
                }
                IconButton(onClick = {
                    immersive = !immersive
                    revealControls()
                }) {
                    Icon(
                        if (immersive) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(if (immersive) R.string.video_exit_fullscreen else R.string.video_fullscreen),
                        tint = TextPrimary,
                    )
                }
                IconButton(onClick = { enterPictureInPicture(activity, player) }) {
                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.picture_in_picture), tint = TextPrimary)
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Row(
                Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.58f)).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconButton(
                    onClick = { switchVideo(-1) },
                    enabled = VideoNavigationRules.neighborIndex(selectedIndex, videos.size, -1) != null,
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.previous_track), tint = TextPrimary, modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                        tint = TextPrimary,
                        modifier = Modifier.size(56.dp),
                    )
                }
                IconButton(
                    onClick = { switchVideo(1) },
                    enabled = VideoNavigationRules.neighborIndex(selectedIndex, videos.size, 1) != null,
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.next_track), tint = TextPrimary, modifier = Modifier.size(38.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    ThinSlider(
                        value = (position.toFloat() / duration.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        onValueChange = {
                            player.seekTo((it * duration).toLong())
                            revealControls()
                        },
                        accent = palette.accent,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatVideoTime(position), color = TextPrimary, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
                        Text(formatVideoTime(duration), color = TextPrimary, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
                    }
                }
                if (subtitleActive) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "${stringResource(R.string.video_subtitles)} ${String.format(java.util.Locale.US, "%+.1f", subtitleOffsetMs / 1_000f)}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                        )
                        TextButton(onClick = {
                            subtitleOffsetMs = (subtitleOffsetMs - 500L).coerceAtLeast(-10_000L)
                            revealControls()
                        }) {
                            Text("−", color = TextPrimary)
                        }
                        TextButton(onClick = {
                            subtitleOffsetMs = (subtitleOffsetMs + 500L).coerceAtMost(10_000L)
                            revealControls()
                        }) {
                            Text("+", color = TextPrimary)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = { locked = true }) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = stringResource(R.string.screen_lock), tint = TextPrimary)
                    }
                    Text(
                        "${stringResource(R.string.aspect_ratio)}: ${stringResource(when (aspectMode) { "Fill" -> R.string.aspect_fill; "Zoom" -> R.string.video_aspect_zoom; else -> R.string.aspect_fit })}",
                        color = TextPrimary,
                        modifier = Modifier.clickable {
                            aspectMode = when (aspectMode) { "Fit" -> "Fill"; "Fill" -> "Zoom"; else -> "Fit" }
                            revealControls()
                        }.padding(8.dp),
                        fontSize = 12.sp,
                    )
                    Text(
                        "${stringResource(R.string.speed)} ${String.format(java.util.Locale.US, "%.2fx", SPEED_PRESETS[speedIndex])}",
                        color = TextPrimary,
                        modifier = Modifier.clickable { cycleSpeed() }.padding(8.dp),
                        fontSize = 12.sp,
                    )
                    Text(
                        stringResource(R.string.video_seek_interval, seekIntervalSeconds),
                        color = TextPrimary,
                        modifier = Modifier.clickable {
                            seekIntervalSeconds = when (seekIntervalSeconds) {
                                5 -> 10
                                10 -> 15
                                else -> 5
                            }
                            revealControls()
                        }.padding(8.dp),
                        fontSize = 12.sp,
                    )
                    IconButton(onClick = {
                        val target = activity ?: return@IconButton
                        target.requestedOrientation =
                            if (target.requestedOrientation == android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT)
                                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        revealControls()
                    }) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = stringResource(R.string.rotate), tint = TextPrimary)
                    }
                    TextButton(onClick = {
                        loopStartMs = player.currentPosition.coerceAtLeast(0L)
                        loopEndMs = -1L
                        revealControls()
                    }) {
                        Text(
                            "${stringResource(R.string.video_ab_point_a)}${if (loopStartMs >= 0L) "✓" else ""}",
                            color = if (loopStartMs >= 0L) palette.accent else TextPrimary,
                        )
                    }
                    TextButton(onClick = {
                        val loopPosition = player.currentPosition.coerceAtLeast(0L)
                        if (loopStartMs < 0L || loopPosition <= loopStartMs) {
                            showGestureLabel(context.getString(R.string.video_ab_set_a_first))
                        } else {
                            loopEndMs = loopPosition
                        }
                        revealControls()
                    }) {
                        Text(
                            "${stringResource(R.string.video_ab_point_b)}${if (loopEndMs >= 0L) "✓" else ""}",
                            color = if (loopEndMs >= 0L) palette.accent else TextPrimary,
                        )
                    }
                    if (loopStartMs >= 0L || loopEndMs >= 0L) {
                        IconButton(onClick = {
                            loopStartMs = -1L
                            loopEndMs = -1L
                            revealControls()
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.video_ab_clear), tint = TextPrimary)
                        }
                    }
                }
            }
        }

        if (locked) {
            IconButton(
                onClick = { locked = false },
                modifier = Modifier.align(Alignment.CenterEnd).padding(24.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.screen_lock), tint = palette.accent)
            }
        }

        if (gestureLabel != null) {
            Text(
                gestureLabel!!,
                color = TextPrimary,
                modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(18.dp),
            )
        }

        playerError?.let { message ->
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = palette.accent, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(message, color = TextPrimary, textAlign = TextAlign.Center, fontSize = 15.sp)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = {
                            playerError = null
                            player.prepare()
                            player.play()
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accent)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.video_retry), color = palette.accent)
                        }
                        TextButton(onClick = ::closeWithAudioHandoff) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.video_close), color = TextPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showTrackMenu) {
        TrackSelectionDialog(
            player = player,
            accent = palette.accent,
            onDismiss = { showTrackMenu = false },
            onClearSubtitles = {
                subtitleCues = emptyList()
                subtitleOffsetMs = 0L
                subtitleActive = false
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            },
            onUseEmbeddedSubtitles = {
                subtitleCues = emptyList()
                subtitleOffsetMs = 0L
                subtitleActive = false
            },
        )
    }
    if (showQueue) {
        AlertDialog(
            onDismissRequest = { showQueue = false },
            confirmButton = {
                TextButton(onClick = { showQueue = false }) {
                    Text(stringResource(R.string.video_close), color = palette.accent)
                }
            },
            title = { Text(stringResource(R.string.video_queue)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    videos.forEachIndexed { index, video ->
                        Text(
                            "${index + 1}. ${video.title}",
                            color = TextPrimary,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().clickable {
                                showQueue = false
                                if (video.id != entry.id) onVideoSelected(video)
                            }.padding(vertical = 10.dp),
                        )
                    }
                }
            },
        )
    }
    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            confirmButton = {
                TextButton(onClick = { showSleepTimer = false }) {
                    Text(stringResource(R.string.video_close), color = palette.accent)
                }
            },
            title = { Text(stringResource(R.string.video_sleep_timer)) },
            text = {
                Column {
                    listOf(15, 30, 60, 90).forEach { minutes ->
                        Text(
                            stringResource(R.string.video_sleep_timer_minutes, minutes),
                            color = TextPrimary,
                            modifier = Modifier.fillMaxWidth().clickable {
                                sleepDeadlineMs = System.currentTimeMillis() + minutes * 60_000L
                                showSleepTimer = false
                            }.padding(vertical = 10.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.video_sleep_timer_cancel),
                        color = TextPrimary,
                        modifier = Modifier.fillMaxWidth().clickable {
                            sleepDeadlineMs = 0L
                            showSleepTimer = false
                        }.padding(vertical = 10.dp),
                    )
                }
            },
        )
    }
    if (showSubtitleStyle) {
        AlertDialog(
            onDismissRequest = { showSubtitleStyle = false },
            confirmButton = {
                TextButton(onClick = { showSubtitleStyle = false }) {
                    Text(stringResource(R.string.video_close), color = palette.accent)
                }
            },
            title = { Text(stringResource(R.string.video_subtitle_style)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.video_subtitle_font_size, subtitleFontSize.toInt()),
                        color = TextPrimary,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ThinSlider(
                            value = ((subtitleFontSize - 14f) / 20f).coerceIn(0f, 1f),
                            onValueChange = { subtitleFontSize = 14f + it * 20f },
                            accent = palette.accent,
                        )
                    }
                    Text(
                        stringResource(R.string.video_subtitle_contrast, (subtitleContrast * 100f).toInt()),
                        color = TextPrimary,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ThinSlider(
                            value = ((subtitleContrast - 0.25f) / 0.7f).coerceIn(0f, 1f),
                            onValueChange = { subtitleContrast = 0.25f + it * 0.7f },
                            accent = palette.accent,
                        )
                    }
                    TextButton(onClick = { subtitleBold = !subtitleBold }) {
                        Text(
                            stringResource(if (subtitleBold) R.string.video_subtitle_bold else R.string.video_subtitle_regular),
                            color = palette.accent,
                        )
                    }
                }
            },
        )
    }
    if (showAudioEffects) {
        AudioFxSheet(
            audioSessionId = if (serviceHandoff && serviceAudioSessionId != 0) {
                serviceAudioSessionId
            } else {
                playerAudioSessionId
            },
            palette = palette,
            onDismiss = { showAudioEffects = false },
        )
    }
}

@Composable
private fun SeekRipple(trigger: Int, text: String, modifier: Modifier = Modifier) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.7f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            alpha.snapTo(0.6f)
            scale.snapTo(0.7f)
            launch { alpha.animateTo(0f, tween(550)) }
            scale.animateTo(1.25f, tween(550))
        }
    }
    if (alpha.value > 0.01f) {
        Box(
            modifier.graphicsLayer(scaleX = scale.value, scaleY = scale.value, alpha = alpha.value),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun TrackSelectionDialog(
    player: Player,
    accent: Color,
    onDismiss: () -> Unit,
    onClearSubtitles: () -> Unit,
    onUseEmbeddedSubtitles: () -> Unit,
) {
    val groups = player.currentTracks.groups
    val audioOptions = mutableListOf<Triple<Int, Int, String>>()
    val textOptions = mutableListOf<Triple<Int, Int, String>>()
    groups.forEachIndexed { groupIndex, group ->
        for (trackIndex in 0 until group.length) {
            if (!group.isTrackSupported(trackIndex)) continue
            val format = group.getTrackFormat(trackIndex)
            val label = format.label
                ?: format.language
                ?: format.sampleMimeType
                ?: stringResource(R.string.video_track_number, trackIndex + 1)
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> audioOptions += Triple(groupIndex, trackIndex, label)
                C.TRACK_TYPE_TEXT -> textOptions += Triple(groupIndex, trackIndex, label)
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.video_close), color = accent) } },
        title = { Text(stringResource(R.string.video_tracks)) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.video_audio_track), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (audioOptions.isEmpty()) {
                    Text(stringResource(R.string.video_default_track), fontSize = 13.sp)
                }
                audioOptions.forEach { (groupIndex, trackIndex, label) ->
                    Text(
                        label,
                        modifier = Modifier.fillMaxWidth().clickable {
                            val group = player.currentTracks.groups[groupIndex]
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                .build()
                            onDismiss()
                        }.padding(vertical = 9.dp),
                        fontSize = 14.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.video_subtitle_track), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    stringResource(R.string.video_subtitle_off),
                    modifier = Modifier.fillMaxWidth().clickable { onClearSubtitles(); onDismiss() }.padding(vertical = 9.dp),
                    fontSize = 14.sp,
                )
                textOptions.forEach { (groupIndex, trackIndex, label) ->
                    Text(
                        label,
                        modifier = Modifier.fillMaxWidth().clickable {
                            onUseEmbeddedSubtitles()
                            val group = player.currentTracks.groups[groupIndex]
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .build()
                            onDismiss()
                        }.padding(vertical = 9.dp),
                        fontSize = 14.sp,
                    )
                }
            }
        },
    )
}

private fun resizeFor(aspectMode: String): Int = when (aspectMode) {
    "Fill" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    "Zoom" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
}

private fun enterPictureInPicture(activity: Activity?, player: ExoPlayer) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val videoSize = player.videoSize
    val aspectRatio = if (videoSize.width > 0 && videoSize.height > 0) {
        val ratio = (videoSize.width.toFloat() / videoSize.height).coerceIn(1f / 2.39f, 2.39f)
        Rational((ratio * 1_000).toInt(), 1_000)
    } else {
        Rational(16, 9)
    }
    activity.enterPictureInPictureMode(
        PictureInPictureParams.Builder().setAspectRatio(aspectRatio).build(),
    )
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private fun formatVideoTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0L) / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}