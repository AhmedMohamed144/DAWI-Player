package com.pulseplay.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.pulsePalette
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    entry: MediaEntry,
    onClose: () -> Unit,
    palette: PulsePalette = pulsePalette(PulseTheme.CoverGlow),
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
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    val originalOrientation = remember(activity) { activity?.requestedOrientation }
    val brightnessText = tx("Brightness")
    val volumeText = tx("Volume")

    DisposableEffect(activity, player) {
        val window = activity?.window
        if (activity != null) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            window?.let {
                WindowCompat.getInsetsController(it, it.decorView)
                    .hide(WindowInsetsCompat.Type.systemBars())
            }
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
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, controlsVisible, playing) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            if (controlsVisible && playing) {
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
    BackHandler(onBack = onClose)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    this.player = player
                    resizeMode = when (aspectMode) {
                        "Fill" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        "Stretch" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    keepScreenOn = true
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = {
                it.player = player
                it.resizeMode = when (aspectMode) {
                    "Fill" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    "Stretch" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                    else -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
        )
        Box(
            Modifier.fillMaxSize().pointerInput(player) {
                detectTapGestures(
                    onTap = { if (!locked) controlsVisible = !controlsVisible },
                    onDoubleTap = { point ->
                        if (locked) return@detectTapGestures
                        val seekBy = if (point.x < size.width / 2f) -10_000L else 10_000L
                        player.seekTo((player.currentPosition + seekBy).coerceIn(0L, player.duration.coerceAtLeast(0L)))
                        gestureLabel = if (seekBy < 0) "−10 sec" else "+10 sec"
                        controlsVisible = true
                    },
                )
            },
        )
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(0.28f).align(Alignment.CenterStart)
                .pointerInput(activity) {
                    var brightness = 0.5f
                    detectVerticalDragGestures(
                        onDragStart = {
                            brightness = activity?.window?.attributes?.screenBrightness
                                ?.takeIf { it >= 0f } ?: 0.5f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (brightness - dragAmount / size.height).coerceIn(0.05f, 1f)
                            brightness = next
                            activity?.window?.let { window ->
                                window.attributes = window.attributes.apply {
                                    screenBrightness = next
                                }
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
                .pointerInput(audioManager) {
                    var volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    detectVerticalDragGestures(
                        onDragStart = { volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) },
                        onVerticalDrag = { change, dragAmount ->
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

        AnimatedVisibility(visible = controlsVisible, modifier = Modifier.fillMaxSize()) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back"), tint = TextPrimary)
                        }
                        Text(entry.title, color = TextPrimary, maxLines = 1)
                    }
                    IconButton(onClick = { enterPictureInPicture(activity, player) }) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = tx("Picture in Picture"), tint = TextPrimary)
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = tx("Seek back"), tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                    IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = tx(if (playing) "Pause" else "Play"),
                            tint = TextPrimary,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    IconButton(onClick = { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(duration)) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = tx("Seek forward"), tint = TextPrimary, modifier = Modifier.size(38.dp))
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
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IconButton(onClick = { locked = !locked }) {
                            Icon(Icons.Rounded.Lock, contentDescription = tx("Screen lock"), tint = if (locked) palette.accent else TextPrimary)
                        }
                        Text(
                            "${tx("Aspect ratio")}: ${tx(aspectMode)}",
                            color = TextPrimary,
                            modifier = Modifier.clickable {
                                aspectMode = when (aspectMode) { "Fit" -> "Fill"; "Fill" -> "Stretch"; else -> "Fit" }
                            }.padding(8.dp),
                            fontSize = 12.sp,
                        )
                        Text(
                            "${tx("Speed")} ${String.format(java.util.Locale.US, "%.2fx", playbackSpeed)}",
                            color = TextPrimary,
                            modifier = Modifier.clickable {
                                playbackSpeed = if (playbackSpeed >= 3f) 0.25f else (playbackSpeed + 0.25f).coerceAtMost(3f)
                                player.setPlaybackSpeed(playbackSpeed)
                            }.padding(8.dp),
                            fontSize = 12.sp,
                        )
                        IconButton(onClick = {
                            val activityInfo = activity ?: return@IconButton
                            activityInfo.requestedOrientation =
                                if (activityInfo.requestedOrientation == android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT)
                                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        }) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = tx("Rotate"), tint = TextPrimary)
                        }
                    }
                }
            }
        }
        if (gestureLabel != null) {
            Text(
                gestureLabel!!,
                color = TextPrimary,
                modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(18.dp),
            )
        }
    }
}

private fun enterPictureInPicture(activity: Activity?, player: ExoPlayer) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val videoSize = player.videoSize
    val aspectRatio = if (videoSize.width > 0 && videoSize.height > 0) {
        val ratio = (videoSize.width.toFloat() / videoSize.height)
            .coerceIn(1f / 2.39f, 2.39f)
        Rational((ratio * 1_000).toInt(), 1_000)
    } else {
        Rational(16, 9)
    }
    activity.enterPictureInPictureMode(
        PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)
            .build(),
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
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
