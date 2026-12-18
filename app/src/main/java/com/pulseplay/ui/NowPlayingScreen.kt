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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricLine
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.library.MediaEntry

@Composable
fun NowPlayingScreen(
    entry: MediaEntry?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    audioSessionId: Int,
    theme: PulseTheme = PulseTheme.CoverGlow,
    coverAccent: Color = Color(0xFF31523D),
    blurredBackdrop: Boolean = true,
    queue: List<MediaEntry> = emptyList(),
    lyrics: List<LyricLine>,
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
    var sampledAccent by remember(entry?.id) { mutableStateOf(coverAccent) }
    val palette = pulsePalette(theme, sampledAccent)
    val backdrop by animateColorAsState(
        targetValue = palette.secondary.copy(alpha = 0.42f),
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
    val activeLyric = LrcLyrics.activeLine(lyrics, positionMs)

    LaunchedEffect(activeLyric, showLyrics, lyrics.size) {
        if (showLyrics && lyrics.isNotEmpty()) {
            listState.animateScrollToItem(activeLyric.coerceIn(0, lyrics.lastIndex))
        }
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(palette.background, backdrop, palette.background))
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
                    Icon(Icons.Rounded.ArrowBack, contentDescription = tx("Back to library"), tint = TextPrimary)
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
                            onLineTap = onSeek,
                            onLoadLyrics = onLoadLyrics,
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
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    onAccent = {
                                        sampledAccent = it
                                        onAccent(it)
                                    },
                                )
                                if (visualizerStyle == VisualizerStyle.GlowRing) {
                                    MusicVisualizer(
                                        playing = isPlaying,
                                        style = visualizerStyle,
                                        accent = Mint,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            if (visualizerStyle != VisualizerStyle.GlowRing) {
                                Spacer(Modifier.height(15.dp))
                                MusicVisualizer(
                                    playing = isPlaying,
                                    style = visualizerStyle,
                                    accent = Mint,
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
                        )
                        Text(
                            entry?.artist?.takeIf(String::isNotBlank) ?: tx("PulsePlay · Offline"),
                            color = TextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { liked = !liked }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = tx(if (liked) "Unlike" else "Like"),
                            tint = if (liked) Mint else TextMuted,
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
                        color = if (!showLyrics) Mint else TextMuted,
                        modifier = Modifier.clickable { showLyrics = false }.padding(9.dp),
                    )
                    Text(
                        tx("Lyrics"),
                        color = if (showLyrics) Mint else TextMuted,
                        modifier = Modifier.clickable { showLyrics = true }.padding(9.dp),
                    )
                }
            }
            ThinSlider(
                value = (positionMs.toFloat() / maxDuration).coerceIn(0f, 1f),
                onValueChange = { onSeek((it * maxDuration).toLong()) },
                modifier = Modifier.fillMaxWidth(),
                accent = palette.primary,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextMuted, fontSize = 11.sp)
                Text(if (durationMs > 0) formatTime(durationMs) else "—:—", color = TextMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(13.dp))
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
                    Modifier.size(72.dp).clip(CircleShape).background(Mint),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(72.dp)) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = tx(if (isPlaying) "Pause" else "Play"),
                            tint = Ink,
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
            Row(
                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    "Sound studio" to { showEffects = true },
                    "Lyrics" to { showLyrics = !showLyrics },
                    "Speed" to {
                        speed = if (speed >= 2f) 0.5f else (speed + 0.25f).coerceAtMost(2f)
                        onSpeed(speed)
                    },
                    "Sleep timer" to { showSleep = true },
                    "Queue" to { showQueue = true },
                ).forEach { (label, action) ->
                    val shown = if (label == "Speed") "${tx(label)} ${String.format(java.util.Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')}x"
                    else tx(label)
                    Text(
                        shown,
                        color = if (label == "Sound studio") palette.primary else TextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.06f))
                            .clickable(onClick = action).padding(horizontal = 8.dp, vertical = 8.dp),
                    )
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
                        Column(
                            Modifier.height(78.dp).clip(RoundedCornerShape(16.dp))
                                .background(optionPalette.background)
                                .clickable {
                                    onTheme(option)
                                    showThemeGallery = false
                                }.padding(10.dp),
                        ) {
                            Text(tx(option.title), color = if (optionPalette.isLight) Color(0xFF202428) else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(20.dp).clip(CircleShape).background(optionPalette.primary))
                                Box(Modifier.size(20.dp).clip(CircleShape).background(optionPalette.secondary))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tx("Blurred artwork backdrop"), color = TextPrimary)
                    Switch(checked = blurredBackdrop, onCheckedChange = onBlurBackdrop)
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
        AudioFxSheet(audioSessionId = audioSessionId, onDismiss = { showEffects = false })
    }
}

@Composable
private fun LyricsPage(
    lines: List<LyricLine>,
    activeLine: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onLineTap: (Long) -> Unit,
    onLoadLyrics: () -> Unit,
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
            Text(tx("Choose LRC file"), color = Mint, modifier = Modifier.clickable(onClick = onLoadLyrics).padding(10.dp))
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(19.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 45.dp),
        ) {
            itemsIndexed(lines) { index, line ->
                Text(
                    line.text,
                    color = if (index == activeLine) Mint else TextPrimary.copy(alpha = 0.48f),
                    fontSize = if (index == activeLine) 22.sp else 17.sp,
                    fontWeight = if (index == activeLine) FontWeight.Bold else FontWeight.Medium,
                    lineHeight = 28.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable { onLineTap(line.timeMs) }.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

private fun formatTime(timeMs: Long): String {
    val seconds = (timeMs.coerceAtLeast(0) / 1_000)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun Modifier.graphicsRotation(rotation: Float): Modifier = graphicsLayer(rotationZ = rotation)
