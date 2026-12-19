@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BedsideState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val sleepMinutes: Int?,
)

data class BedsideCallbacks(
    val onClose: () -> Unit,
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onSleep: (Int?) -> Unit,
)

@Composable
fun BedsideMode(state: BedsideState, callbacks: BedsideCallbacks) {
    var time by remember { mutableStateOf(System.currentTimeMillis()) }
    var drift by remember { mutableIntStateOf(0) }
    var showTimer by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            time = System.currentTimeMillis()
            drift = (drift + 1) % 4
        }
    }
    val x by animateDpAsState(if (drift % 2 == 0) 0.dp else 8.dp, label = "clock x drift")
    val y by animateDpAsState(if (drift < 2) 0.dp else 8.dp, label = "clock y drift")
    Box(Modifier.fillMaxSize().background(Color.Black).padding(24.dp)) {
        IconButton(onClick = callbacks.onClose, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Rounded.Close, contentDescription = tx("Close"), tint = Color(0xFF52645E))
        }
        Column(
            Modifier.align(Alignment.Center).padding(start = x, top = y),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    SimpleDateFormat("HH:mm", Locale.US).format(Date(time)),
                    color = Color(0xFF214A40),
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Light,
                )
                Text(
                    SimpleDateFormat("EEE, d MMM", if (LocalArabic.current) Locale("ar") else Locale.US).format(Date(time)),
                    color = Color(0xFF17362F),
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.size(46.dp))
            Text(state.title.ifBlank { tx("Nothing playing yet") }, color = Color(0xFF71837C), fontSize = 17.sp, maxLines = 1)
            Text(state.artist, color = Color(0xFF43544E), fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.size(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = callbacks.onPrevious) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = tx("Previous track"), tint = Color(0xFF62736D))
                }
                IconButton(
                    onClick = callbacks.onPlayPause,
                    modifier = Modifier.size(58.dp).background(Color(0xFF07110E), CircleShape),
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = tx(if (state.isPlaying) "Pause" else "Play"),
                        tint = Color(0xFF8AAB9F),
                    )
                }
                IconButton(onClick = callbacks.onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = tx("Next track"), tint = Color(0xFF62736D))
                }
            }
            Spacer(Modifier.size(14.dp))
            TextButton(onClick = { showTimer = true }) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFF63766F))
                Text(
                    tx(state.sleepMinutes?.let { "Sleep timer" } ?: "Sleep timer") +
                        (state.sleepMinutes?.let { " · ${ltrIsolate("${it}m")}" } ?: ""),
                    color = Color(0xFF63766F),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
    if (showTimer) {
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text(tx("Sleep timer")) },
            text = { Text(tx("Choose when playback should stop.")) },
            confirmButton = {
                Row {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(onClick = { callbacks.onSleep(minutes); showTimer = false }) {
                            Text(ltrIsolate("${minutes}m"))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { callbacks.onSleep(null); showTimer = false }) { Text(tx("Turn off")) }
            },
        )
    }
}
