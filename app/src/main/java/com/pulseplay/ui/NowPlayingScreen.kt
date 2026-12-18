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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.library.MediaEntry
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricLine
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary

@Composable
fun NowPlayingScreen(
    entry: MediaEntry?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    audioSessionId: Int,
    amoledTheme: Boolean = false,
    lyrics: List<LyricLine>,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onLoadLyrics: () -> Unit,
) {
    var showLyrics by remember { mutableStateOf(false) }
    var liked by remember(entry?.id) { mutableStateOf(false) }
    var skipPulse by remember { mutableStateOf(false) }
    var visualizerStyle by remember { mutableStateOf(VisualizerStyle.GlowRing) }
    var showEffects by remember { mutableStateOf(false) }
    var coverAccent by remember(entry?.id) { mutableStateOf(Color(0xFF31523D)) }
    val backdrop by animateColorAsState(
        targetValue = coverAccent.copy(alpha = 0.3f),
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
            Brush.verticalGradient(
                listOf(
                    if (amoledTheme) Color.Black else backdrop,
                    if (amoledTheme) Color.Black else Color(0xFF141E17),
                    Color.Black,
                ),
            ),
        ),
    ) {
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
                Text(
                    tx(if (showLyrics) "SYNCED LYRICS" else "NOW PLAYING"),
                    color = TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 1.8.sp,
                )
                IconButton(onClick = { visualizerStyle = VisualizerStyle.values()[(visualizerStyle.ordinal + 1) % VisualizerStyle.values().size] }) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = tx("Change visualizer style"), tint = Mint)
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
                                    modifier = Modifier.fillMaxSize(),
                                    onAccent = { coverAccent = it },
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
            Slider(
                value = (positionMs.toFloat() / maxDuration).coerceIn(0f, 1f),
                onValueChange = { onSeek((it * maxDuration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Mint,
                    activeTrackColor = Mint,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
                modifier = Modifier.fillMaxWidth(),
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
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tx("Sound studio"), color = Mint, modifier = Modifier.clickable { showEffects = true }.padding(8.dp))
                Text(
                    tx(if (showLyrics) "Show player" else "Lyrics"),
                    color = TextPrimary,
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
                        .clickable { showLyrics = !showLyrics }
                        .padding(horizontal = 19.dp, vertical = 10.dp),
                )
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = TextMuted)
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
