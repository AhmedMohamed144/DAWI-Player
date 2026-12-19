@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricLine
import com.pulseplay.playback.LyricOrigin
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.ui.theme.ThemePreviewCard
import com.pulseplay.library.MediaEntry

@Composable
fun NowPlayingScreen(
    entry: MediaEntry?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    audioSessionId: Int,
    theme: PulseTheme = PulseTheme.CoverGlow,
    coverAccent: Color = Color(0xFFE15A45),
    blurredBackdrop: Boolean = true,
    queue: List<MediaEntry> = emptyList(),
    lyrics: List<LyricLine>,
    lyricOrigin: LyricOrigin = LyricOrigin.None,
    lyricsFolderConfigured: Boolean = false,
    onClose: () -> Unit,
    onAccent: (Color) -> Unit = {},
    onBlurBackdrop: (Boolean) -> Unit = {},
    onTheme: (PulseTheme) -> Unit = {},
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit = {},
    onRepeat: (Int) -> Unit = {},
    onSpeed: (Float) -> Unit = {},
    onSleep: (Int?) -> Unit = {},
    onQueueJump: (Int) -> Unit = {},
    onQueueReorder: (List<MediaEntry>) -> Unit = {},
    onLoadLyrics: () -> Unit,
    onSetLyricsFolder: () -> Unit = {},
) {
    var showLyrics by remember { mutableStateOf(false) }
    var liked by remember(entry?.id) { mutableStateOf(false) }
    var skipPulse by remember { mutableStateOf(false) }
    var visualizerStyle by remember { mutableStateOf(VisualizerStyle.GlowRing) }
    var showEffects by remember { mutableStateOf(false) }
    var showThemeGallery by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    var lyricFontScale by remember { mutableFloatStateOf(1f) }
    var lyricOffsetMs by remember { mutableStateOf(0L) }
    var sampledAccent by remember(entry?.id) { mutableStateOf(coverAccent) }
    val palette = pulsePalette(theme, sampledAccent)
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
    val maxDuration = durationMs.coerceAtLeast(1L)
    val listState = rememberLazyListState()
    val activeLyric = LrcLyrics.activeLine(lyrics, positionMs - lyricOffsetMs)

    LaunchedEffect(activeLyric, showLyrics, lyrics.size) {
        if (showLyrics && lyrics.isNotEmpty()) {
            listState.animateScrollToItem(activeLyric.coerceIn(0, lyrics.lastIndex))
        }
    }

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
            Row(
                Modifier.fillMaxWidth().height(58.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back to library"), tint = TextPrimary)
                }
                Row(
                    Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tx("Player"),
                        color = if (!showLyrics) palette.primary else TextMuted,
                        modifier = Modifier.clickable { showLyrics = false }.padding(horizontal = 10.dp, vertical = 7.dp),
                        fontSize = 12.sp,
                        fontWeight = if (!showLyrics) FontWeight.Bold else FontWeight.Medium,
                    )
                    Text("|", color = TextMuted, fontSize = 11.sp)
                    Text(
                        tx("Lyrics"),
                        color = if (showLyrics) palette.primary else TextMuted,
                        modifier = Modifier.clickable { showLyrics = true }.padding(horizontal = 10.dp, vertical = 7.dp),
                        fontSize = 12.sp,
                        fontWeight = if (showLyrics) FontWeight.Bold else FontWeight.Medium,
                    )
                }
                Row {
                    IconButton(onClick = { showThemeGallery = true }) {
                        Icon(Icons.Rounded.Palette, contentDescription = tx("Theme gallery"), tint = palette.primary)
                    }
                    IconButton(onClick = {
                        visualizerStyle = VisualizerStyle.entries[(visualizerStyle.ordinal + 1) % VisualizerStyle.entries.size]
                    }) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = tx("Change visualizer style"), tint = palette.primary)
                    }
                }
            }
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
                            lines = lyrics,
                            activeLine = activeLyric,
                            listState = listState,
                            origin = lyricOrigin,
                            folderConfigured = lyricsFolderConfigured,
                            fontScale = lyricFontScale,
                            offsetMs = lyricOffsetMs,
                            onFontScale = { lyricFontScale = it },
                            onOffset = { lyricOffsetMs = it },
                            onLineTap = { onSeek((it + lyricOffsetMs).coerceAtLeast(0L)) },
                            onLoadLyrics = onLoadLyrics,
                            onSetLyricsFolder = onSetLyricsFolder,
                        )
                    } else {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(Modifier.fillMaxWidth(0.82f).aspectRatio(1f)) {
                                Artwork(
                                    entry = entry,
                                    modifier = Modifier.fillMaxSize(0.84f).align(Alignment.Center).clip(CircleShape),
                                    onAccent = {
                                        sampledAccent = it
                                        onAccent(it)
                                    },
                                )
                                if (visualizerStyle == VisualizerStyle.GlowRing) {
                                    MusicVisualizer(
                                        playing = isPlaying,
                                        style = visualizerStyle,
                                        accent = palette.accent,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            if (visualizerStyle != VisualizerStyle.GlowRing) {
                                Spacer(Modifier.height(15.dp))
                                MusicVisualizer(
                                    playing = isPlaying,
                                    style = visualizerStyle,
                                    accent = palette.accent,
                                    modifier = Modifier.fillMaxWidth().height(68.dp),
                                )
                            } else {
                                Spacer(Modifier.height(15.dp))
                            }
                            Text(
                                tx(visualizerStyle.title),
                                color = TextMuted,
                                fontSize = 10.sp,
                            )
                        }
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
                            entry?.title ?: tx("Choose a local track"),
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        )
                        Text(
                            entry?.displayArtist(tx("Unknown artist")) ?: tx("PulsePlay · Offline"),
                            color = TextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        )
                    }
                    IconButton(onClick = { liked = !liked }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = tx(if (liked) "Unlike" else "Like"),
                            tint = if (liked) palette.accent else TextMuted,
                            modifier = Modifier.graphicsLayer(scaleX = heartScale, scaleY = heartScale),
                        )
                    }
                    IconButton(onClick = { showEffects = true }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = tx("Sound studio"), tint = TextMuted)
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 9.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Text(
                        tx("Player"),
                        color = if (!showLyrics) palette.accent else TextMuted,
                        modifier = Modifier.clickable { showLyrics = false }.padding(9.dp),
                    )
                    Text(
                        tx("Lyrics"),
                        color = if (showLyrics) palette.accent else TextMuted,
                        modifier = Modifier.clickable { showLyrics = true }.padding(9.dp),
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ThinSlider(
                    value = (positionMs.toFloat() / maxDuration).coerceIn(0f, 1f),
                    onValueChange = { onSeek((it * maxDuration).toLong()) },
                    modifier = Modifier.fillMaxWidth(),
                    accent = palette.accent,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(positionMs), color = TextMuted, fontSize = 11.sp, style = TextStyle(textDirection = TextDirection.Ltr))
                    Text(if (durationMs > 0) formatTime(durationMs) else "—:—", color = TextMuted, fontSize = 11.sp, style = TextStyle(textDirection = TextDirection.Ltr))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = { shuffleEnabled = !shuffleEnabled; onShuffle() }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = tx("Shuffle"), tint = if (shuffleEnabled) palette.primary else TextMuted)
                    }
                    IconButton(onClick = { skipPulse = !skipPulse; onPrevious() }) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = tx("Previous track"),
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp).graphicsLayer(rotationZ = -skipRotation),
                        )
                    }
                    Box(
                        Modifier.size(72.dp).clip(CircleShape).background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(onClick = onPlayPause, modifier = Modifier.size(72.dp)) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = tx(if (isPlaying) "Pause" else "Play"),
                                tint = palette.onAccent(),
                                modifier = Modifier.size(42.dp).graphicsRotation(playRotation),
                            )
                        }
                    }
                    IconButton(onClick = { skipPulse = !skipPulse; onNext() }) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = tx("Next track"),
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp).graphicsLayer(rotationZ = skipRotation),
                        )
                    }
                    IconButton(onClick = {
                        repeatMode = (repeatMode + 1) % 3
                        onRepeat(repeatMode)
                    }) {
                        Icon(
                            if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = tx(if (repeatMode == 0) "Repeat off" else if (repeatMode == 1) "Repeat all" else "Repeat one"),
                            tint = if (repeatMode == 0) TextMuted else palette.primary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    Triple("Sound studio", Icons.Rounded.GraphicEq) { showEffects = true },
                    Triple("Lyrics", Icons.Rounded.Description) { showLyrics = !showLyrics },
                    Triple("Speed", Icons.Rounded.Speed) {
                        speed = if (speed >= 2f) 0.5f else (speed + 0.25f).coerceAtMost(2f)
                        onSpeed(speed)
                    },
                    Triple("Sleep timer", Icons.Rounded.Timer) { showSleep = true },
                    Triple("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { showQueue = true },
                ).forEach { (label, icon, action) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = action).padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
                        Text(
                            if (label == "Speed") "${tx(label)} ${String.format(java.util.Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')}x" else tx(label),
                            color = TextPrimary,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showThemeGallery) {
        ModalBottomSheet(onDismissRequest = { showThemeGallery = false }, containerColor = palette.background) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(tx("Theme gallery"), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(PulseTheme.entries) { option ->
                        val optionPalette = pulsePalette(option, if (option == PulseTheme.CoverGlow) sampledAccent else null)
                        ThemePreviewCard(
                            title = tx(option.title),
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
                    Text(tx("Blurred artwork backdrop"), color = TextPrimary)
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
                Text(tx("Sleep timer"), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                listOf(15, 30, 45, 60).forEach { minutes ->
                    Text("${minutes}m", color = TextPrimary, modifier = Modifier.fillMaxWidth().clickable {
                        onSleep(minutes); showSleep = false
                    }.padding(vertical = 12.dp))
                }
                Text(tx("End of track"), color = TextPrimary, modifier = Modifier.fillMaxWidth().clickable {
                    onSleep(null); showSleep = false
                }.padding(vertical = 12.dp))
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = palette.background) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(tx("Queue"), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.fillMaxWidth().height(360.dp)) {
                    itemsIndexed(queue) { index, item ->
                        Row(Modifier.fillMaxWidth().clickable { onQueueJump(index); showQueue = false }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = TextPrimary, maxLines = 1)
                                Text(item.artist, color = TextMuted, fontSize = 12.sp)
                            }
                            Text("↑", color = TextMuted, modifier = Modifier.clickable {
                                if (index > 0) {
                                    val reordered = queue.toMutableList()
                                    val moved = reordered.removeAt(index)
                                    reordered.add(index - 1, moved)
                                    onQueueReorder(reordered)
                                }
                            }.padding(8.dp))
                            Text("↓", color = TextMuted, modifier = Modifier.clickable {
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
}

@Composable
private fun LyricsPage(
    lines: List<LyricLine>,
    activeLine: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    origin: LyricOrigin,
    folderConfigured: Boolean,
    fontScale: Float,
    offsetMs: Long,
    onFontScale: (Float) -> Unit,
    onOffset: (Long) -> Unit,
    onLineTap: (Long) -> Unit,
    onLoadLyrics: () -> Unit,
    onSetLyricsFolder: () -> Unit,
) {
    if (lines.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = TextMuted, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(18.dp))
            Text(tx("No synced lyrics yet"), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(tx("Load an .lrc file stored on this device."), color = TextMuted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text(tx("Choose LRC file"), color = TextPrimary, modifier = Modifier.clickable(onClick = onLoadLyrics).padding(10.dp))
            Text(
                tx(if (folderConfigured) "Lyrics folder ready" else "Set Lyrics Folder"),
                color = TextMuted,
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
                        tx(origin.label),
                        color = TextPrimary,
                        fontSize = 10.sp,
                        modifier = Modifier.clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                    Text(
                        tx(if (folderConfigured) "Lyrics folder ready" else "Set Lyrics Folder"),
                        color = TextMuted,
                        modifier = Modifier.clickable(onClick = onSetLyricsFolder).padding(5.dp),
                        fontSize = 10.sp,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "−0.5s",
                        color = TextPrimary,
                        modifier = Modifier.clickable { onOffset(offsetMs - 500L) }.padding(7.dp),
                        fontSize = 11.sp,
                        style = TextStyle(textDirection = TextDirection.Ltr),
                    )
                    Text(
                        ltrIsolate("%+.1fs".format(java.util.Locale.US, offsetMs / 1_000f)),
                        color = TextMuted,
                        fontSize = 11.sp,
                        style = TextStyle(textDirection = TextDirection.Ltr),
                    )
                    Text(
                        "+0.5s",
                        color = TextPrimary,
                        modifier = Modifier.clickable { onOffset(offsetMs + 500L) }.padding(7.dp),
                        fontSize = 11.sp,
                        style = TextStyle(textDirection = TextDirection.Ltr),
                    )
                    Text(
                        "A−",
                        color = TextPrimary,
                        modifier = Modifier.clickable { onFontScale((fontScale - 0.1f).coerceAtLeast(0.8f)) }.padding(6.dp),
                    )
                    Text(
                        "A+",
                        color = TextPrimary,
                        modifier = Modifier.clickable { onFontScale((fontScale + 0.1f).coerceAtMost(1.5f)) }.padding(6.dp),
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(19.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 24.dp),
            ) {
                itemsIndexed(lines) { index, line ->
                    Text(
                        line.text,
                        color = if (index == activeLine) TextPrimary else TextPrimary.copy(alpha = 0.48f),
                        fontSize = (if (index == activeLine) 22f else 17f).times(fontScale).sp,
                        fontWeight = if (index == activeLine) FontWeight.Bold else FontWeight.Medium,
                        lineHeight = 28.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable { onLineTap(line.timeMs) }.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

private fun formatTime(timeMs: Long): String {
    val seconds = (timeMs.coerceAtLeast(0) / 1_000)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun Modifier.graphicsRotation(rotation: Float): Modifier = graphicsLayer(rotationZ = rotation)
