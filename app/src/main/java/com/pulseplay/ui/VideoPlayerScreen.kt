package com.pulseplay.ui

import androidx.compose.ui.res.stringResource
import com.pulseplay.R

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.pulseplay.library.MediaEntry
import com.pulseplay.playback.SubtitleCue
import com.pulseplay.playback.SubtitleCues
import com.pulseplay.playback.SubtitleFormat
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.pulsePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SPEED_PRESETS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

@Composable
fun VideoPlayerScreen(
    entry: MediaEntry,
    onClose: () -> Unit,
    palette: PulsePalette = pulsePalette(PulseTheme.DawiMidnight),
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val player = remember(entry.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(entry.uri))
            prepare()
            playWhenReady = true
        }
    }
    var controlsVisible by remember { mutableStateOf(true) }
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
    var tracksTick by remember { mutableIntStateOf(0) }
    var subtitleConfig by remember { mutableStateOf<MediaItem.SubtitleConfiguration?>(null) }
    var lrcCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitleActive by remember { mutableStateOf(false) }
    var leftRipple by remember { mutableIntStateOf(0) }
    var rightRipple by remember { mutableIntStateOf(0) }
    val originalOrientation = remember(activity) { activity?.requestedOrientation }
    val brightnessText = stringResource(R.string.brightness)
    val volumeText = stringResource(R.string.volume)
    val unsupportedText = stringResource(R.string.video_error_unsupported)
    val subtitleFailedText = stringResource(R.string.video_subtitle_failed)
    val subtitleLoadedText = stringResource(R.string.video_subtitle_loaded)

    DisposableEffect(activity, player) {
        val window = activity?.window
        if (activity != null) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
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

            override fun onTracksChanged(tracks: Tracks) {
                tracksTick++
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                    -> unsupportedText
                    else -> error.message ?: unsupportedText
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, controlsVisible, playing) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            if (controlsVisible && playing && !locked) {
                delay(3_000L)
                controlsVisible = false
            } else {
                delay(300L)
            }
        }
    }
    LaunchedEffect(gestureLabel) {
        if (gestureLabel != null) {
            delay(1_200L)
            gestureLabel = null
        }
    }
    LaunchedEffect(player, subtitleConfig) {
        val config = subtitleConfig ?: return@LaunchedEffect
        val resumePosition = player.currentPosition.coerceAtLeast(0L)
        val resumePlay = player.playWhenReady
        val item = MediaItem.Builder()
            .setUri(entry.uri)
            .setMediaId(entry.id.toString())
            .setSubtitleConfigurations(listOf(config))
            .build()
        player.setMediaItem(item, resumePosition)
        player.playWhenReady = resumePlay
        player.prepare()
    }
    LaunchedEffect(player, subtitleConfig, tracksTick) {
        val config = subtitleConfig ?: return@LaunchedEffect
        val textGroup = player.currentTracks.groups.firstOrNull {
            it.type == C.TRACK_TYPE_TEXT && it.isSupported
        } ?: return@LaunchedEffect
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(textGroup.mediaTrackGroup, 0))
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        subtitleActive = true
    }
    BackHandler(onBack = onClose)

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
            gestureLabel = subtitleFailedText
            return@rememberLauncherForActivityResult
        }
        val source = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        val cues = source?.let { SubtitleCues.parse(format, it) }.orEmpty()
        if (cues.isEmpty()) {
            gestureLabel = subtitleFailedText
            return@rememberLauncherForActivityResult
        }
        when (format) {
            SubtitleFormat.LRC -> {
                subtitleConfig = null
                lrcCues = cues
                subtitleActive = true
            }
            SubtitleFormat.SRT, SubtitleFormat.VTT -> {
                lrcCues = emptyList()
                val mimeType = if (format == SubtitleFormat.SRT) MimeTypes.APPLICATION_SUBRIP else MimeTypes.TEXT_VTT
                subtitleConfig = MediaItem.SubtitleConfiguration.Builder(uri)
                    .setMimeType(mimeType)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .setLabel(displayName ?: "Subtitle")
                    .build()
            }
        }
        gestureLabel = subtitleLoadedText
        controlsVisible = true
    }

    fun cycleSpeed() {
        speedIndex = (speedIndex + 1) % SPEED_PRESETS.size
        player.setPlaybackSpeed(SPEED_PRESETS[speedIndex])
    }

    fun seekBy(offsetMs: Long) {
        val target = (player.currentPosition + offsetMs).coerceIn(0L, player.duration.coerceAtLeast(0L))
        player.seekTo(target)
        controlsVisible = true
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    this.player = player
                    resizeMode = resizeFor(aspectMode)
                    keepScreenOn = true
                    subtitleView?.setStyle(
                        CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            android.graphics.Color.BLACK,
                            Typeface.DEFAULT_BOLD,
                        ),
                    )
                    subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = {
                it.player = player
                it.resizeMode = resizeFor(aspectMode)
            },
        )
        Box(
            Modifier.fillMaxSize().pointerInput(player, locked) {
                detectTapGestures(
                    onTap = { if (!locked) controlsVisible = !controlsVisible },
                    onDoubleTap = { point ->
                        if (locked) return@detectTapGestures
                        val left = point.x < size.width / 2f
                        if (left) {
                            seekBy(-10_000L)
                            leftRipple++
                            gestureLabel = context.getString(R.string.seek_back_10)
                        } else {
                            seekBy(10_000L)
                            rightRipple++
                            gestureLabel = context.getString(R.string.seek_forward_10)
                        }
                    },
                )
            },
        )
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(0.28f).align(Alignment.CenterStart)
                .pointerInput(activity, locked) {
                    var brightness = 0.5f
                    detectVerticalDragGestures(
                        onDragStart = {
                            brightness = activity?.window?.attributes?.screenBrightness
                                ?.takeIf { it >= 0f } ?: 0.5f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (locked) return@detectVerticalDragGestures
                            val next = (brightness - dragAmount / size.height).coerceIn(0.05f, 1f)
                            brightness = next
                            activity?.window?.let { window ->
                                window.attributes = window.attributes.apply { screenBrightness = next }
                            }
                            gestureLabel = "$brightnessText ${(next * 100).toInt()}%"
                            controlsVisible = true
                            change.consume()
                        },
                    )
                },
        )
        val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(0.28f).align(Alignment.CenterEnd)
                .pointerInput(audioManager, locked) {
                    var volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    detectVerticalDragGestures(
                        onDragStart = { volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) },
                        onVerticalDrag = { change, dragAmount ->
                            if (locked) return@detectVerticalDragGestures
                            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            volume = (volume - (dragAmount / 35f).toInt()).coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                            gestureLabel = "$volumeText ${(volume * 100 / maxVolume)}%"
                            controlsVisible = true
                            change.consume()
                        },
                    )
                },
        )

        SeekRipple(leftRipple, "-10s", Modifier.align(Alignment.CenterStart).padding(start = 48.dp))
        SeekRipple(rightRipple, "+10s", Modifier.align(Alignment.CenterEnd).padding(end = 48.dp))

        val activeCue = SubtitleCues.active(lrcCues, position)
        if (activeCue != null) {
            Text(
                activeCue.text,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = TextStyle(textDirection = TextDirection.Content),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible) 132.dp else 40.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }

        AnimatedVisibility(visible = controlsVisible && !locked, modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 24.dp, vertical = 17.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = TextPrimary)
                        }
                        Text(entry.title, color = TextPrimary, maxLines = 1)
                    }
                    IconButton(onClick = { subtitlePicker.launch(arrayOf("text/plain", "application/x-subrip", "text/vtt", "application/octet-stream")) }) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.video_subtitles), tint = if (subtitleActive) palette.accent else TextPrimary)
                    }
                    IconButton(onClick = { showTrackMenu = true }) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = stringResource(R.string.video_tracks), tint = TextPrimary)
                    }
                    IconButton(onClick = { immersive = !immersive }) {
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
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = { seekBy(-10_000L) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.seek_back), tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                    IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = TextPrimary,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    IconButton(onClick = { seekBy(10_000L) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.seek_forward), tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                }
                Column {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ThinSlider(
                            value = (position.toFloat() / duration.coerceAtLeast(1L)).coerceIn(0f, 1f),
                            onValueChange = { player.seekTo((it * duration).toLong()) },
                            accent = palette.accent,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatVideoTime(position), color = TextPrimary, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
                            Text(formatVideoTime(duration), color = TextPrimary, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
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
                            }.padding(8.dp),
                            fontSize = 12.sp,
                        )
                        Text(
                            "${stringResource(R.string.speed)} ${String.format(java.util.Locale.US, "%.2fx", SPEED_PRESETS[speedIndex])}",
                            color = TextPrimary,
                            modifier = Modifier.clickable { cycleSpeed() }.padding(8.dp),
                            fontSize = 12.sp,
                        )
                        IconButton(onClick = {
                            val target = activity ?: return@IconButton
                            target.requestedOrientation =
                                if (target.requestedOrientation == android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT)
                                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        }) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = stringResource(R.string.rotate), tint = TextPrimary)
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
                        TextButton(onClick = onClose) {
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
                subtitleConfig = null
                lrcCues = emptyList()
                subtitleActive = false
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            },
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
                ?: "Track ${trackIndex + 1}"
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