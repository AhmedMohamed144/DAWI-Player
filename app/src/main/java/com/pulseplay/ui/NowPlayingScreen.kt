@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import androidx.compose.ui.res.stringResource
import com.pulseplay.R

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.collect
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricLine
import com.pulseplay.playback.LyricOrigin
import com.pulseplay.playback.RtlKaraoke
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.ui.theme.ThemePreviewCard
import com.pulseplay.library.MediaEntry
import com.pulseplay.library.SmartCategory

data class NowPlayingState(
    val entry: MediaEntry?,
    val isPlaying: Boolean,
    val playbackPosition: PlaybackPositionState,
    val durationMs: Long,
    val audioSessionId: Int,
    val theme: PulseTheme,
    val isLightMode: Boolean = theme.isLight,
    val coverAccent: Color,
    val blurredBackdrop: Boolean,
    val queue: List<MediaEntry>,
    val isFavorite: Boolean,
    val category: SmartCategory = SmartCategory.MUSIC,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.GlowRing,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val speed: Float = 1f,
    val pitchSemitones: Float = 0f,
    val linkPitchToSpeed: Boolean = false,
    val sleepMinutes: Int? = null,
) {
    val positionMs: Long get() = playbackPosition.value
}

@Stable
class PlaybackPositionState(initialPositionMs: Long = 0L) {
    var value by androidx.compose.runtime.mutableLongStateOf(initialPositionMs)
}

data class NowPlayingLyricsState(
    val lines: List<LyricLine>,
    val origin: LyricOrigin,
    val folderConfigured: Boolean,
)

data class NowPlayingCallbacks(
    val onClose: () -> Unit,
    val onAccent: (Color) -> Unit,
    val onBlurBackdrop: (Boolean) -> Unit,
    val onTheme: (PulseTheme) -> Unit,
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onShuffle: () -> Unit,
    val onRepeat: (Int) -> Unit,
    val onSpeed: (Float) -> Unit,
    val onSleep: (Int?) -> Unit,
    val onQueueJump: (Int) -> Unit,
    val onQueueReorder: (List<MediaEntry>) -> Unit,
    val onLoadLyrics: () -> Unit,
    val onSetLyricsFolder: () -> Unit,
    val onFavorite: (Boolean) -> Unit,
    val onSaveLyrics: (String) -> Unit,
    val onDeleteLyrics: () -> Unit,
    val onShareQuote: (String) -> Unit,
    val onSetAbLoop: (Long?, Long?) -> Unit,
    val onSpeedPitch: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    val onAddToPlaylist: (MediaEntry) -> Unit = {},
    val onPlayNext: (MediaEntry) -> Unit = {},
    val onShareTrack: (MediaEntry) -> Unit = {},
    val onSaveTrackTags: (MediaEntry, String, String, String, android.net.Uri?, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    val onRestoreTrack: (MediaEntry) -> Unit = {},
    val onRingtone: (MediaEntry, Int) -> Unit = { _, _ -> },
    val onBedside: () -> Unit = {},
    val onHideTrack: (MediaEntry) -> Unit = {},
    val onGoToArtist: (String) -> Unit = {},
    val onGoToAlbum: (String) -> Unit = {},
    val onReclassify: (MediaEntry, SmartCategory) -> Unit = { _, _ -> },
    val onDeleteTrack: (MediaEntry) -> Unit = {},
    val onVisualizerStyleChange: (VisualizerStyle) -> Unit = {},
)

private data class PlayerVisualState(
    val visualizerStyle: VisualizerStyle,
    val visualizerVisible: Boolean,
    val visualizerPhase: androidx.compose.runtime.State<Float>,
    val beatEnvelope: androidx.compose.runtime.State<Float>,
    val showVisualizerToast: Boolean,
    val sampledAccent: Color,
)

private data class PlayerVisualCallbacks(val onAccent: (Color) -> Unit)

private data class LyricsPageState(
    val lyricsState: NowPlayingLyricsState,
    val activeLine: Int,
    val activeProgress: Float,
    val listState: androidx.compose.foundation.lazy.LazyListState,
    val primary: Color,
    val bright: Color,
    val fontScale: Float,
    val offsetMs: Long,
    val currentPlaybackPositionMs: Long,
)

private data class LyricsPageCallbacks(
    val onFontScale: (Float) -> Unit,
    val onOffset: (Long) -> Unit,
    val onLineTap: (Long) -> Unit,
    val onLoadLyrics: () -> Unit,
    val onSetLyricsFolder: () -> Unit,
    val onSaveLyrics: (String) -> Unit,
    val onDeleteLyrics: () -> Unit,
    val onShareQuote: (String) -> Unit,
)

private data class TransportControlState(
    val state: NowPlayingState,
    val palette: PulsePalette,
    val playRotation: Float,
    val skipRotation: Float,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val category: SmartCategory,
)

private data class TransportControlCallbacks(
    val onSeek: (Long) -> Unit,
    val onToggleShuffle: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onPlayPause: () -> Unit,
    val onCycleRepeat: () -> Unit,
)

@Composable
fun NowPlayingScreen(
    state: NowPlayingState,
    lyricsState: NowPlayingLyricsState,
    callbacks: NowPlayingCallbacks,
) {
    val entry = state.entry
    val isPlaying = state.isPlaying
    val positionMs = state.positionMs
    val durationMs = state.durationMs
    val audioSessionId = state.audioSessionId
    val theme = state.theme
    val coverAccent = state.coverAccent
    val blurredBackdrop = state.blurredBackdrop
    val queue = state.queue
    val isFavorite = state.isFavorite
    val lyrics = lyricsState.lines
    val lyricOrigin = lyricsState.origin
    val lyricsFolderConfigured = lyricsState.folderConfigured
    val onClose = callbacks.onClose
    val onAccent = callbacks.onAccent
    val onBlurBackdrop = callbacks.onBlurBackdrop
    val onTheme = callbacks.onTheme
    val onPlayPause = callbacks.onPlayPause
    val onPrevious = callbacks.onPrevious
    val onNext = callbacks.onNext
    val onSeek = callbacks.onSeek
    val onShuffle = callbacks.onShuffle
    val onRepeat = callbacks.onRepeat
    val onSpeed = callbacks.onSpeed
    val onSleep = callbacks.onSleep
    val onQueueJump = callbacks.onQueueJump
    val onQueueReorder = callbacks.onQueueReorder
    val onLoadLyrics = callbacks.onLoadLyrics
    val onSetLyricsFolder = callbacks.onSetLyricsFolder
    val onFavorite = callbacks.onFavorite
    val onSaveLyrics = callbacks.onSaveLyrics
    val onDeleteLyrics = callbacks.onDeleteLyrics
    val onShareQuote = callbacks.onShareQuote
    val onSetAbLoop = callbacks.onSetAbLoop
    var showLyrics by remember { mutableStateOf(false) }
    var liked by remember(entry?.id, isFavorite) { mutableStateOf(isFavorite) }
    var skipPulse by remember { mutableStateOf(false) }
    var visualizerStyle by remember(state.visualizerStyle) { mutableStateOf(state.visualizerStyle) }
    var showEffects by remember { mutableStateOf(false) }
    var showTrackActions by remember { mutableStateOf(false) }
    var showSpeedPitch by remember { mutableStateOf(false) }
    var showThemeGallery by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(0) }
    val speed = state.speed.coerceIn(0.25f, 3f)
    var lyricFontScale by remember { mutableFloatStateOf(1f) }
    var lyricOffsetMs by remember { mutableStateOf(0L) }
    var sampledAccent by remember(entry?.id) { mutableStateOf(coverAccent) }
    var showVisualizerToast by remember { mutableStateOf(true) }
    val visualizerPhase = remember { mutableFloatStateOf(0f) }
    val beatEnvelope = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var screenResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val palette = pulsePalette(theme, sampledAccent, if (blurredBackdrop) false else state.isLightMode)
    val overlayColorScheme = if (blurredBackdrop) {
        MaterialTheme.colorScheme.copy(
            onSurface = Color.White,
            onSurfaceVariant = Color(0xD9FFFFFF),
            onBackground = Color.White,
            surface = Color(0xFF171326),
            surfaceContainerLowest = Color(0xFF120F1E),
            surfaceContainerLow = Color(0xFF171326),
            surfaceContainer = Color(0xFF1E1830),
            surfaceContainerHigh = Color(0xFF251E3A),
            surfaceContainerHighest = Color(0xFF2C2444),
        )
    } else {
        MaterialTheme.colorScheme
    }
    val overlayContentColor = if (blurredBackdrop) Color.White else LocalContentColor.current
    val backdrop by animateColorAsState(
        targetValue = palette.accentGlow.copy(alpha = 0.42f),
        label = "cover matched background",
    )
    val playRotation by animateFloatAsState(
        targetValue = if (isPlaying) 0f else -2.5f,
        label = "play control motion",
    )
    val heartScale by animateFloatAsState(
        targetValue = if (liked) 1.18f else 1f,
        label = "heart pulse",
    )
    val skipRotation by animateFloatAsState(
        targetValue = if (skipPulse) 7f else -7f,
        label = "skip pulse",
    )
    val listState = rememberLazyListState()
    val lyricSelection = LrcLyrics.selection(lyrics, positionMs - lyricOffsetMs)
    val activeLyric = lyricSelection.index
    val lyricScrollPosition = remember { Animatable(activeLyric.coerceAtLeast(0).toFloat()) }
    val density = LocalDensity.current
    val lyricSpacingPx = with(density) { 19.dp.roundToPx() }
    val visualizerVisible = screenResumed && !showLyrics

    BackHandler(enabled = showLyrics) { showLyrics = false }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> screenResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> screenResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(visualizerStyle) {
        showVisualizerToast = true
        delay(1_500)
        showVisualizerToast = false
    }

    LaunchedEffect(isPlaying, visualizerVisible, speed) {
        if (isPlaying && visualizerVisible) {
            var lastFrame = 0L
            var beatElapsedMs = 80L
            while (isActive) {
                androidx.compose.runtime.withFrameMillis { frame ->
                    val deltaMs = if (lastFrame == 0L) 0L else (frame - lastFrame).coerceAtLeast(0L)
                    lastFrame = frame
                    visualizerPhase.floatValue += deltaMs * 0.0024f * speed
                    beatElapsedMs += (deltaMs * speed).toLong()
                    val beatTime = beatElapsedMs % 680L
                    beatEnvelope.floatValue = when {
                        beatTime < 80L -> beatTime / 80f
                        else -> (1f - (beatTime - 80L) / 300f).coerceIn(0f, 1f)
                    }
                }
            }
        } else {
            beatEnvelope.floatValue = 0f
        }
    }

    LaunchedEffect(activeLyric, showLyrics, lyrics.size) {
        if (showLyrics && lyrics.isNotEmpty()) {
            lyricScrollPosition.animateTo(
                activeLyric.coerceIn(0, lyrics.lastIndex).toFloat(),
                spring(dampingRatio = 0.8f, stiffness = 300f),
            )
        }
    }
    LaunchedEffect(showLyrics, lyrics.size) {
        if (showLyrics && lyrics.isNotEmpty()) {
            snapshotFlow { lyricScrollPosition.value }.collect { position ->
                val lastIndex = lyrics.lastIndex
                val itemIndex = position.toInt().coerceIn(0, lastIndex)
                val fraction = if (itemIndex == lastIndex) 0f else (position - itemIndex).coerceIn(0f, 1f)
                val itemHeight = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == itemIndex }
                    ?.size ?: with(density) { 28.sp.roundToPx() }
                // LazyColumn has vertical contentPadding = maxHeight / 2, so scrollOffset = 0 places item top at center.
                // Shifting by +itemHeight / 2 anchors the active line's center right at the viewport center while scrolling upward.
                val animatedOffset = (itemHeight / 2) + (fraction * (itemHeight + lyricSpacingPx)).toInt()
                listState.scrollToItem(itemIndex, animatedOffset)
            }
        }
    }

    MaterialTheme(colorScheme = overlayColorScheme) {
    CompositionLocalProvider(LocalContentColor provides overlayContentColor) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(
                    backdrop,
                    palette.accent.copy(alpha = 0.28f),
                    palette.secondary.copy(alpha = 0.18f),
                    palette.background,
                ),
                center = androidx.compose.ui.geometry.Offset.Unspecified,
            ),
        ),
    ) {
        if (blurredBackdrop) {
            Artwork(
                entry = entry,
                modifier = Modifier.fillMaxSize().blur(32.dp),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)))
        }
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NowPlayingTopBar(
                showLyrics = showLyrics,
                palette = palette,
                onClose = onClose,
                onShowLyrics = { showLyrics = it },
                onShowThemeGallery = { showThemeGallery = true },
                onChangeVisualizer = {
                    visualizerStyle = VisualizerStyle.entries[(visualizerStyle.ordinal + 1) % VisualizerStyle.entries.size]
                    callbacks.onVisualizerStyleChange(visualizerStyle)
                },
            )
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .pointerInput(showLyrics) {
                        var dragAmount = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> dragAmount += amount },
                            onDragEnd = {
                                if (dragAmount < -55f) showLyrics = true
                                if (dragAmount > 55f) showLyrics = false
                                dragAmount = 0f
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(targetState = showLyrics, label = "player and lyrics") { lyricsPage ->
                    if (lyricsPage) {
                        LyricsPage(
                            state = LyricsPageState(
                                lyricsState = lyricsState,
                                activeLine = activeLyric,
                                activeProgress = lyricSelection.progress,
                                listState = listState,
                                primary = palette.primary,
                                bright = palette.textPrimary,
                                fontScale = lyricFontScale,
                                offsetMs = lyricOffsetMs,
                                currentPlaybackPositionMs = positionMs,
                            ),
                            callbacks = LyricsPageCallbacks(
                                onFontScale = { lyricFontScale = it },
                                onOffset = { lyricOffsetMs = it },
                                onLineTap = { onSeek((it + lyricOffsetMs).coerceAtLeast(0L)) },
                                onLoadLyrics = onLoadLyrics,
                                onSetLyricsFolder = onSetLyricsFolder,
                                onSaveLyrics = onSaveLyrics,
                                onDeleteLyrics = onDeleteLyrics,
                                onShareQuote = onShareQuote,
                            ),
                        )
                    } else {
                        NowPlayingPlayerContent(
                            state = state,
                            palette = palette,
                            visualState = PlayerVisualState(
                                visualizerStyle = visualizerStyle,
                                visualizerVisible = visualizerVisible,
                                visualizerPhase = visualizerPhase,
                                beatEnvelope = beatEnvelope,
                                showVisualizerToast = showVisualizerToast,
                                sampledAccent = sampledAccent,
                            ),
                            callbacks = PlayerVisualCallbacks(
                                onAccent = {
                                    sampledAccent = it
                                    onAccent(it)
                                },
                            ),
                        )
                    }
                }
            }
            if (!showLyrics) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            entry?.title ?: stringResource(R.string.choose_a_local_track),
                            color = palette.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        )
                        Text(
                            entry?.displayArtist(stringResource(R.string.unknown_artist)) ?: stringResource(R.string.dawi_offline),
                            color = palette.textMuted,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        )
                    }
                    IconButton(onClick = {
                        liked = !liked
                        onFavorite(liked)
                    }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(if (liked) R.string.unlike else R.string.like),
                            tint = if (liked) palette.accent else palette.textMuted,
                            modifier = Modifier.graphicsLayer(scaleX = heartScale, scaleY = heartScale),
                        )
                    }
                    IconButton(
                        onClick = { if (entry != null) showTrackActions = true },
                        enabled = entry != null,
                    ) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = stringResource(R.string.more),
                            tint = if (entry != null) palette.textMuted else palette.textMuted.copy(alpha = 0.4f),
                        )
                    }
                }
                LiveLyricPill(
                    line = lyricSelection.line?.text,
                    progress = lyricSelection.progress,
                    palette = palette,
                    onOpenLyrics = { showLyrics = true },
                )
            }
            NowPlayingTransportControls(
                state = TransportControlState(
                    state,
                    palette,
                    playRotation,
                    skipRotation,
                    shuffleEnabled,
                    repeatMode,
                    state.category,
                ),
                callbacks = TransportControlCallbacks(
                    onSeek = onSeek,
                    onToggleShuffle = { shuffleEnabled = !shuffleEnabled; onShuffle() },
                    onPrevious = { skipPulse = !skipPulse; onPrevious() },
                    onNext = { skipPulse = !skipPulse; onNext() },
                    onPlayPause = onPlayPause,
                    onCycleRepeat = {
                        repeatMode = (repeatMode + 1) % 3
                        onRepeat(repeatMode)
                    },
                ),
            )
            Spacer(Modifier.height(13.dp))
            val utilityButtons = listOf(
                Triple("Sound studio", Icons.Rounded.GraphicEq) { showEffects = true },
                Triple("Lyrics", Icons.Rounded.Description) { showLyrics = !showLyrics },
                Triple("Speed", Icons.Rounded.Speed) { showSpeedPitch = true },
                Triple("Sleep timer", Icons.Rounded.Timer) { showSleep = true },
                Triple("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { showQueue = true },
            ) + listOf(
                Triple("A-B Loop", Icons.Rounded.Repeat) {
                    when {
                        state.abLoopStartMs == null -> onSetAbLoop(positionMs, null)
                        state.abLoopEndMs == null -> onSetAbLoop(state.abLoopStartMs, positionMs)
                        else -> onSetAbLoop(null, null)
                    }
                },
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                utilityButtons.forEach { (label, icon, action) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(
                                if (label == "A-B Loop" && state.abLoopStartMs != null && state.abLoopEndMs != null) {
                                    palette.accent.copy(alpha = 0.14f)
                                } else Color.Transparent,
                            )
                            .clickable(onClick = action).padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        val loopActive = label == "A-B Loop" &&
                            state.abLoopStartMs != null && state.abLoopEndMs != null
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (loopActive) palette.accent else palette.accent.copy(alpha = 0.78f),
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            if (label == "Speed") stringResource(R.string.speed_value_format, stringResource(utilityLabelRes(label)), String.format(java.util.Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')) else stringResource(utilityLabelRes(label)),
                            color = if (loopActive) palette.accent else palette.textPrimary,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (state.abLoopStartMs != null || state.abLoopEndMs != null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(
                            if (state.abLoopStartMs != null && state.abLoopEndMs != null) {
                                palette.accent.copy(alpha = 0.12f)
                            } else palette.surface.copy(alpha = 0.72f),
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.abLoopStartMs != null && state.abLoopEndMs != null) {
                        Text(
                            stringResource(R.string.a_b_on),
                            color = palette.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            "A ${state.abLoopStartMs?.let(::formatTime) ?: "—"}",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                        Text(
                            "B ${state.abLoopEndMs?.let(::formatTime) ?: "—"}",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(R.string.clear),
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onSetAbLoop(null, null) }.padding(4.dp),
                    )
                }
            }
        }
    }

    if (showThemeGallery) {
        ModalBottomSheet(onDismissRequest = { showThemeGallery = false }, containerColor = palette.background) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(stringResource(R.string.theme_gallery), color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(PulseTheme.selectable) { option ->
                        val optionPalette = pulsePalette(option)
                        ThemePreviewCard(
                            title = stringResource(option.titleRes),
                            palette = optionPalette,
                            selected = option == theme,
                            onClick = {
                                onTheme(option)
                                showThemeGallery = false
                            },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.blurred_artwork_backdrop), color = palette.textPrimary)
                    Switch(
                        checked = blurredBackdrop,
                        onCheckedChange = onBlurBackdrop,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent(),
                            checkedTrackColor = palette.accent,
                        ),
                    )
                }
            }
        }
    }

    if (showSleep) {
        ModalBottomSheet(onDismissRequest = { showSleep = false }, containerColor = palette.background) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(stringResource(R.string.sleep_timer), color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                listOf(15, 30, 45, 60).forEach { minutes ->
                    Text(stringResource(R.string.minutes_suffix, minutes), color = palette.textPrimary, modifier = Modifier.fillMaxWidth().clickable {
                        onSleep(minutes); showSleep = false
                    }.padding(vertical = 12.dp))
                }
                Text(stringResource(R.string.end_of_track), color = palette.textPrimary, modifier = Modifier.fillMaxWidth().clickable {
                    onSleep(null); showSleep = false
                }.padding(vertical = 12.dp))
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = palette.background) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(stringResource(R.string.queue), color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.fillMaxWidth().height(360.dp)) {
                    itemsIndexed(queue) { index, item ->
                        Row(Modifier.fillMaxWidth().clickable { onQueueJump(index); showQueue = false }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = palette.textPrimary, maxLines = 1)
                                Text(item.artist, color = palette.textMuted, fontSize = 12.sp)
                            }
                            Text("↑", color = palette.textMuted, modifier = Modifier.clickable {
                                if (index > 0) {
                                    val reordered = queue.toMutableList()
                                    val moved = reordered.removeAt(index)
                                    reordered.add(index - 1, moved)
                                    onQueueReorder(reordered)
                                }
                            }.padding(8.dp))
                            Text("↓", color = palette.textMuted, modifier = Modifier.clickable {
                                if (index < queue.lastIndex) {
                                    val reordered = queue.toMutableList()
                                    val moved = reordered.removeAt(index)
                                    reordered.add(index + 1, moved)
                                    onQueueReorder(reordered)
                                }
                            }.padding(8.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEffects) {
        AudioFxSheet(audioSessionId = audioSessionId, palette = palette, onDismiss = { showEffects = false })
    }

    if (showSpeedPitch) {
        SpeedPitchSheet(
            initialSpeed = speed,
            initialPitch = state.pitchSemitones,
            initialLinked = state.linkPitchToSpeed,
            palette = palette,
            onDismiss = { showSpeedPitch = false },
            onApply = { nextSpeed, nextPitch, linked ->
                callbacks.onSpeedPitch(nextSpeed, nextPitch, linked)
                onSpeed(nextSpeed)
            },
        )
    }

    if (showTrackActions && entry != null) {
        TrackActionSheet(
            state = TrackActionState(
                entry = entry,
                palette = palette,
                category = state.category,
                speed = speed,
                pitch = state.pitchSemitones,
                sleepMinutes = state.sleepMinutes,
                linkPitchToSpeed = state.linkPitchToSpeed,
            ),
            callbacks = TrackActionCallbacks(
                onDismiss = { showTrackActions = false },
                onAddToPlaylist = {
                    showTrackActions = false
                    callbacks.onAddToPlaylist(entry)
                },
                onPlayNext = {
                    showTrackActions = false
                    callbacks.onPlayNext(entry)
                },
                onShare = {
                    showTrackActions = false
                    callbacks.onShareTrack(entry)
                },
                onSaveTags = { title, artist, album, cover, useAlbum ->
                    callbacks.onSaveTrackTags(entry, title, artist, album, cover, useAlbum)
                },
                onRestore = {
                    showTrackActions = false
                    callbacks.onRestoreTrack(entry)
                },
                onSpeedPitch = { nextSpeed, nextPitch, linked ->
                    callbacks.onSpeedPitch(nextSpeed, nextPitch, linked)
                },
                onRingtone = { type ->
                    callbacks.onRingtone(entry, type)
                },
                onSleep = onSleep,
                onBedside = {
                    showTrackActions = false
                    callbacks.onBedside()
                },
                onHide = {
                    showTrackActions = false
                    callbacks.onHideTrack(entry)
                },
                onArtist = {
                    showTrackActions = false
                    callbacks.onGoToArtist(entry.artist)
                },
                onAlbum = {
                    showTrackActions = false
                    callbacks.onGoToAlbum(entry.album)
                },
                onReclassify = { category ->
                    showTrackActions = false
                    callbacks.onReclassify(entry, category)
                },
                onDelete = {
                    showTrackActions = false
                    callbacks.onDeleteTrack(entry)
                },
            ),
        )
    }
}
}
}

@Composable
private fun LiveLyricPill(
    line: String?,
    progress: Float,
    palette: PulsePalette,
    onOpenLyrics: () -> Unit,
) {
    AnimatedVisibility(visible = !line.isNullOrBlank()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.elevated.copy(alpha = 0.78f))
                .clickable(onClick = onOpenLyrics)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(8.dp))
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = line.orEmpty(),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "live lyric line",
                ) { currentLine ->
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            currentLine,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (progress > 0f) {
                            val layoutDirection = LocalLayoutDirection.current
                            Text(
                                currentLine,
                                color = palette.primary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().drawWithContent {
                                    val bounds = RtlKaraoke.revealBounds(
                                        width = size.width,
                                        progress = progress,
                                        layoutIsRtl = layoutDirection == LayoutDirection.Rtl,
                                        text = currentLine,
                                    )
                                    clipRect(left = bounds.left, top = 0f, right = bounds.right, bottom = size.height) {
                                        this@drawWithContent.drawContent()
                                    }
                                },
                            )
                        }
                    }
                }
            }
            Text(stringResource(R.string.lyrics), color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    showLyrics: Boolean,
    palette: PulsePalette,
    onClose: () -> Unit,
    onShowLyrics: (Boolean) -> Unit,
    onShowThemeGallery: () -> Unit,
    onChangeVisualizer: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PlayerIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back_to_library), palette.textPrimary, onClose)
        Row(
            Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(R.string.player to false, R.string.lyrics to true).forEach { (labelRes, lyricsTab) ->
                val selected = showLyrics == lyricsTab
                Box(
                    Modifier.clip(CircleShape)
                        .background(if (selected) palette.accent else Color.Transparent)
                        .clickable { onShowLyrics(lyricsTab) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    Text(
                        stringResource(labelRes),
                        color = if (selected) palette.onAccent() else palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        Row {
            PlayerIconButton(Icons.Rounded.Palette, stringResource(R.string.theme_gallery), palette.primary, onShowThemeGallery)
            PlayerIconButton(Icons.Rounded.GraphicEq, stringResource(R.string.change_visualizer_style), palette.primary, onChangeVisualizer)
        }
    }
}

@Composable
private fun NowPlayingPlayerContent(
    state: NowPlayingState,
    palette: PulsePalette,
    visualState: PlayerVisualState,
    callbacks: PlayerVisualCallbacks,
) {
    val visualizerStyle = visualState.visualizerStyle
    val visualizerVisible = visualState.visualizerVisible
    val visualizerPhase = visualState.visualizerPhase
    val beatEnvelope = visualState.beatEnvelope
    val showVisualizerToast = visualState.showVisualizerToast
    val sampledAccent = visualState.sampledAccent
    val onAccent = callbacks.onAccent
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            val artSize = minOf(maxWidth * 0.82f, 340.dp)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(artSize).graphicsLayer { scaleX = 1.6f; scaleY = 1.6f }
                        .background(
                            Brush.radialGradient(listOf(palette.secondary.copy(alpha = 0.12f), Color.Transparent)),
                            CircleShape,
                        ),
                )
                Box(
                    Modifier.size(artSize).graphicsLayer { scaleX = 1.35f; scaleY = 1.35f }
                        .background(
                            Brush.radialGradient(listOf(palette.accentGlow.copy(alpha = 0.25f), Color.Transparent)),
                            CircleShape,
                        ),
                )
                Box(
                    Modifier.size(artSize).graphicsLayer { scaleX = 1.15f; scaleY = 1.15f }
                        .background(
                            Brush.radialGradient(listOf(sampledAccent.copy(alpha = 0.45f), Color.Transparent)),
                            CircleShape,
                        ),
                )
                Artwork(
                    entry = state.entry,
                    modifier = Modifier.size(artSize).graphicsLayer {
                        val pulse = if (state.category == SmartCategory.QURAN) 0.008f else 0.03f
                        scaleX = 1f + pulse * beatEnvelope.value
                        scaleY = 1f + pulse * beatEnvelope.value
                    }.clip(CircleShape),
                    onAccent = onAccent,
                )
                if (visualizerStyle == VisualizerStyle.GlowRing) {
                    MusicVisualizer(
                        playing = state.isPlaying,
                        visible = visualizerVisible,
                        phase = visualizerPhase,
                        style = visualizerStyle,
                        accent = palette.accent,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (visualizerStyle != VisualizerStyle.GlowRing) {
            Spacer(Modifier.height(15.dp))
            MusicVisualizer(
                playing = state.isPlaying,
                visible = visualizerVisible,
                phase = visualizerPhase,
                style = visualizerStyle,
                accent = palette.accent,
                modifier = Modifier.fillMaxWidth().height(68.dp),
            )
        } else {
            Spacer(Modifier.height(15.dp))
        }
        AnimatedVisibility(
            visible = showVisualizerToast,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Text(
                stringResource(visualizerStyle.titleRes),
                color = palette.textPrimary,
                fontSize = 10.sp,
                modifier = Modifier.clip(CircleShape)
                    .background(palette.elevated.copy(alpha = 0.88f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
    }

@Composable
private fun NowPlayingTransportControls(
    state: TransportControlState,
    callbacks: TransportControlCallbacks,
) {
    val player = state.state
    val palette = state.palette
    val playRotation = state.playRotation
    val skipRotation = state.skipRotation
    val shuffleEnabled = state.shuffleEnabled
    val repeatMode = state.repeatMode
    val onSeek = callbacks.onSeek
    val onToggleShuffle = callbacks.onToggleShuffle
    val onPrevious = callbacks.onPrevious
    val onNext = callbacks.onNext
    val onPlayPause = callbacks.onPlayPause
    val onCycleRepeat = callbacks.onCycleRepeat
    val maxDuration = player.durationMs.coerceAtLeast(1L)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        ThinSlider(
            value = (player.positionMs.toFloat() / maxDuration).coerceIn(0f, 1f),
            onValueChange = { onSeek((it * maxDuration).toLong()) },
            modifier = Modifier.fillMaxWidth(),
            accent = palette.accent,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(player.positionMs), color = palette.textMuted, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
            Text(if (player.durationMs > 0) formatTime(player.durationMs) else "—:—", color = palette.textMuted, fontSize = 12.sp, style = TextStyle(textDirection = TextDirection.Ltr))
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            PlayerIconButton(Icons.Rounded.Shuffle, stringResource(R.string.shuffle), if (shuffleEnabled) palette.primary else palette.textMuted, onToggleShuffle)
            if (state.category == SmartCategory.PODCAST) {
                PlayerIconButton(
                    Icons.Rounded.FastRewind,
                    stringResource(R.string.seek_back_15_seconds),
                    palette.textPrimary,
                    { onSeek((player.positionMs - 15_000L).coerceAtLeast(0L)) },
                )
            } else {
                PlayerIconButton(
                    Icons.Rounded.SkipPrevious,
                    stringResource(R.string.previous_track),
                    palette.textPrimary,
                    onPrevious,
                    Modifier.size(34.dp).graphicsLayer(rotationZ = -skipRotation),
                )
            }
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = palette.onAccent()),
                ) {
                    Icon(
                        if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (player.isPlaying) R.string.pause else R.string.play),
                        tint = palette.onAccent(),
                        modifier = Modifier.size(42.dp).graphicsRotation(playRotation),
                    )
                }
            }
            if (state.category == SmartCategory.PODCAST) {
                PlayerIconButton(
                    Icons.Rounded.FastForward,
                    stringResource(R.string.seek_forward_30_seconds),
                    palette.textPrimary,
                    { onSeek((player.positionMs + 30_000L).coerceAtMost(player.durationMs.coerceAtLeast(1L))) },
                )
            } else {
                PlayerIconButton(
                    Icons.Rounded.SkipNext,
                    stringResource(R.string.next_track),
                    palette.textPrimary,
                    onNext,
                    Modifier.size(34.dp).graphicsLayer(rotationZ = skipRotation),
                )
            }
            PlayerIconButton(
                if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                stringResource(when (repeatMode) { 0 -> R.string.repeat_off; 1 -> R.string.repeat_all; else -> R.string.repeat_one }),
                if (repeatMode == 0) palette.textMuted else palette.primary,
                onCycleRepeat,
            )
        }
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = iconModifier)
    }
}

@Composable
private fun LyricsPage(
    state: LyricsPageState,
    callbacks: LyricsPageCallbacks,
) {
    val lyricsState = state.lyricsState
    val lines = lyricsState.lines
    val activeLine = state.activeLine
    val listState = state.listState
    val origin = lyricsState.origin
    val synced = lines.isNotEmpty() && lines.all { it.timeMs >= 0L }
    val primary = state.primary
    val bright = state.bright
    val folderConfigured = lyricsState.folderConfigured
    val fontScale = state.fontScale
    val offsetMs = state.offsetMs
    val currentPlaybackPositionMs = state.currentPlaybackPositionMs
    val onFontScale = callbacks.onFontScale
    val onOffset = callbacks.onOffset
    val onLineTap = callbacks.onLineTap
    val onLoadLyrics = callbacks.onLoadLyrics
    val onSetLyricsFolder = callbacks.onSetLyricsFolder
    val onSaveLyrics = callbacks.onSaveLyrics
    val onDeleteLyrics = callbacks.onDeleteLyrics
    val onShareQuote = callbacks.onShareQuote
    var showEditor by remember { mutableStateOf(false) }
    var showTapToSync by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }
    val editableSource = remember(lines, origin) {
        lines.joinToString("\n") { line ->
            if (line.timeMs >= 0L) LrcLyrics.formatTimestamp(line.timeMs) + line.text else line.text
        }
    }
    if (lines.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.no_synced_lyrics_yet), color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.load_an_lrc_file_stored_on_this_device), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.choose_lrc_file), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.clickable(onClick = onLoadLyrics).padding(10.dp))
            Text(
                stringResource(if (folderConfigured) R.string.lyrics_folder_ready else R.string.set_lyrics_folder),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onSetLyricsFolder).padding(10.dp),
            )
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(lyricOriginLabelRes(origin)),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp,
                        modifier = Modifier.clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                    Text(
                        stringResource(if (folderConfigured) R.string.lyrics_folder_ready else R.string.set_lyrics_folder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onSetLyricsFolder).padding(5.dp),
                        fontSize = 10.sp,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.edit),
                        color = primary,
                        modifier = Modifier.clickable { showEditor = true }.padding(horizontal = 5.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                    )
                    if (!synced) {
                        Text(
                            stringResource(R.string.tap_to_sync),
                            color = primary,
                            modifier = Modifier.clickable { showTapToSync = true }.padding(horizontal = 5.dp, vertical = 4.dp),
                            fontSize = 10.sp,
                        )
                    }
                    Text(
                        stringResource(R.string.reset_lyrics),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { showResetConfirmation = true }.padding(horizontal = 5.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(R.string.share_quote),
                        color = primary,
                        modifier = Modifier.clickable {
                            onShareQuote(lines.getOrNull(activeLine)?.text ?: lines.first().text)
                        }.padding(horizontal = 5.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (synced) {
                        Text(
                            "−0.5s",
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.clickable { onOffset(offsetMs - 500L) }.padding(7.dp),
                            fontSize = 11.sp,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                        Text(
                            ltrIsolate("%+.1fs".format(java.util.Locale.US, offsetMs / 1_000f)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                        Text(
                            "+0.5s",
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.clickable { onOffset(offsetMs + 500L) }.padding(7.dp),
                            fontSize = 11.sp,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                    }
                    Text(
                        "A−",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onFontScale((fontScale - 0.1f).coerceAtLeast(0.8f)) }.padding(6.dp),
                    )
                    Text(
                        "A+",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onFontScale((fontScale + 0.1f).coerceAtMost(1.5f)) }.padding(6.dp),
                    )
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black, Color.Black, Color.Transparent),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                    verticalArrangement = Arrangement.spacedBy(19.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = maxHeight / 2),
                ) {
                    itemsIndexed(lines) { index, line ->
                    val active = index == activeLine
                    val karaokeFraction = if (active && synced) state.activeProgress else 0f
                    Box(
                        Modifier.fillMaxWidth()
                            .graphicsLayer {
                                alpha = if (active) 1f else 0.42f
                                scaleX = if (active) 1.04f else 0.96f
                                scaleY = if (active) 1.04f else 0.96f
                            }
                            .clickable { onLineTap(line.timeMs) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            line.text,
                            color = if (active) primary else bright,
                            fontSize = (if (active) 22f else 17f).times(fontScale).sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            lineHeight = 28.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(
                                textDirection = TextDirection.ContentOrLtr,
                                shadow = if (active) Shadow(primary.copy(alpha = 0.42f), Offset.Zero, 14f) else null,
                            ),
                        )
                        if (karaokeFraction > 0f) {
                            val layoutDirection = LocalLayoutDirection.current
                            Text(
                                line.text,
                                color = bright,
                                fontSize = (if (active) 22f else 17f).times(fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().drawWithContent {
                                    val bounds = RtlKaraoke.revealBounds(
                                        width = size.width,
                                        progress = karaokeFraction,
                                        layoutIsRtl = layoutDirection == LayoutDirection.Rtl,
                                        text = line.text,
                                    )
                                    clipRect(left = bounds.left, top = 0f, right = bounds.right, bottom = size.height) {
                                        this@drawWithContent.drawContent()
                                    }
                                },
                                style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                            )
                        }
                    }
                }
                }
                if (showEditor) {
                LyricsEditorDialog(
                    source = editableSource,
                    onDismiss = { showEditor = false },
                    onSave = {
                        onSaveLyrics(it)
                        showEditor = false
                    },
                )
                }
                if (showTapToSync) {
                TapToSyncDialog(
                    lines = lines,
                    positionMs = currentPlaybackPositionMs,
                    onDismiss = { showTapToSync = false },
                    onSave = {
                        onSaveLyrics(it)
                        showTapToSync = false
                    },
                )
                }
                if (showResetConfirmation) {
                AlertDialog(
                    onDismissRequest = { showResetConfirmation = false },
                    title = { Text(stringResource(R.string.reset_lyrics)) },
                    text = { Text(stringResource(R.string.delete_the_local_lyric_edit_and_reload_available_lyrics)) },
                    confirmButton = {
                        TextButton(onClick = {
                            onDeleteLyrics()
                            showResetConfirmation = false
                        }) { Text(stringResource(R.string.reset)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showResetConfirmation = false }) { Text(stringResource(R.string.cancel)) }
                    },
                )
                }
            }
        }
    }
}

@Composable
private fun LyricsEditorDialog(
    source: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var editedSource by remember(source) { mutableStateOf(source) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_lyrics)) },
        text = {
            OutlinedTextField(
                value = editedSource,
                onValueChange = { editedSource = it },
                modifier = Modifier.fillMaxWidth().height(300.dp),
                minLines = 8,
                maxLines = 14,
                textStyle = TextStyle(textDirection = TextDirection.ContentOrLtr),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(editedSource) }, enabled = editedSource.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TapToSyncDialog(
    lines: List<LyricLine>,
    positionMs: Long,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val plainLines = remember(lines) { lines.map(LyricLine::text) }
    var lineIndex by remember(lines) { mutableIntStateOf(0) }
    var stampedLines by remember(lines) { mutableStateOf(emptyList<String>()) }
    var currentLine by remember(lines) { mutableStateOf(plainLines.firstOrNull().orEmpty()) }
    val currentPositionMs by rememberUpdatedState(positionMs)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tap_to_sync_studio)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                if (lineIndex < plainLines.size) "${lineIndex + 1} / ${plainLines.size}" else stringResource(R.string.all_lines_synced),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(formatTime(positionMs), color = MaterialTheme.colorScheme.onSurface, style = TextStyle(textDirection = TextDirection.Ltr))
                }
                if (lineIndex < plainLines.size) {
                OutlinedTextField(
                    value = currentLine,
                    onValueChange = { currentLine = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
                TextButton(
                    onClick = {
                        if (currentLine.isNotBlank()) {
                            stampedLines = stampedLines + (LrcLyrics.formatTimestamp(currentPositionMs) + currentLine)
                            lineIndex++
                            currentLine = plainLines.getOrNull(lineIndex).orEmpty()
                        }
                    },
                    enabled = currentLine.isNotBlank(),
                ) { Text(stringResource(R.string.stamp_current_line)) }
                }
                TextButton(
                onClick = {
                    if (stampedLines.isNotEmpty()) {
                        stampedLines = stampedLines.dropLast(1)
                        lineIndex = (lineIndex - 1).coerceAtLeast(0)
                        currentLine = plainLines.getOrNull(lineIndex).orEmpty()
                    }
                },
                enabled = stampedLines.isNotEmpty(),
                ) { Text(stringResource(R.string.undo)) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(stampedLines.joinToString("\n")) },
                enabled = plainLines.isNotEmpty() && lineIndex == plainLines.size,
            ) { Text(stringResource(R.string.save_lrc)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun formatTime(timeMs: Long): String {
    val seconds = (timeMs.coerceAtLeast(0) / 1_000)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun Modifier.graphicsRotation(rotation: Float): Modifier = graphicsLayer(rotationZ = rotation)

private fun utilityLabelRes(label: String): Int = when (label) {
    "Sound studio" -> R.string.sound_studio
    "Lyrics" -> R.string.lyrics
    "Speed" -> R.string.speed
    "Sleep timer" -> R.string.sleep_timer
    "Queue" -> R.string.queue
    else -> R.string.a_b_loop
}
