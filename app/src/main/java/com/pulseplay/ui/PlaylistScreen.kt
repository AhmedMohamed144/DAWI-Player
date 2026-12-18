@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.data.PlaylistEntity
import com.pulseplay.data.PlaylistTrackEntity
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary

@Composable
fun PlaylistScreen(
    modifier: Modifier = Modifier,
    playlists: List<PlaylistEntity>,
    selectedPlaylist: PlaylistEntity?,
    tracks: List<PlaylistTrackEntity>,
    errorMessage: String?,
    onCreate: (String) -> Unit,
    onOpen: (PlaylistEntity) -> Unit,
    onBack: () -> Unit,
    onDelete: (PlaylistEntity) -> Unit,
    onAddSongs: (Long) -> Unit,
    onPlay: (List<MediaEntry>, Int) -> Unit,
    onMove: (List<PlaylistTrackEntity>) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(tx("New playlist")) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tx("Playlist name")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreate(name)
                        name = ""
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text(tx("Create")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(tx("Cancel")) }
            },
        )
    }

    if (selectedPlaylist == null) {
        Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 12.dp)
                    .height(104.dp).clip(RoundedCornerShape(25.dp)).background(Surface)
                    .combinedClickable(onClick = { showCreateDialog = true }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = Mint)
                Spacer(Modifier.size(10.dp))
                Text(tx("Create a playlist"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }
            Text(tx("YOUR COLLECTION"), color = TextMuted, fontSize = 11.sp, letterSpacing = 1.4.sp)
            if (errorMessage != null) {
                Text(errorMessage, color = Color(0xFFFF9D8F), modifier = Modifier.padding(vertical = 8.dp))
            }
            if (playlists.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(tx("Your playlists live on this device."), color = TextMuted)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(Surface)
                                .combinedClickable(onClick = { onOpen(playlist) })
                                .padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(62.dp).clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF31523D), Elevated))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Mint, modifier = Modifier.size(30.dp))
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(playlist.name, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(tx("Saved offline · tap to open"), color = TextMuted, fontSize = 12.sp)
                            }
                            IconButton(onClick = { onDelete(playlist) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = tx("Delete playlist"), tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = tx("Back to playlists"), tint = TextPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text(selectedPlaylist.name, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${tracks.size} ${tx("tracks · drag to reorder")}", color = TextMuted, fontSize = 12.sp)
                }
                IconButton(onClick = { onAddSongs(selectedPlaylist.id) }) {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = tx("Add songs"), tint = Mint)
                }
            }
            if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tx("A playlist with room to grow."), color = TextMuted)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { onAddSongs(selectedPlaylist.id) }) { Text(tx("Add local songs")) }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 15.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    itemsIndexed(tracks, key = { _, track -> track.mediaId }) { index, track ->
                        PlaylistTrackRow(
                            track = track,
                            index = index,
                            onClick = {
                                val queue = tracks.map {
                                    MediaEntry(
                                        id = it.mediaId,
                                        uri = android.net.Uri.parse(it.uri),
                                        title = it.title,
                                        artist = it.artist,
                                        album = selectedPlaylist.name,
                                        durationMs = it.durationMs,
                                    )
                                }
                                onPlay(queue, index)
                            },
                            onMove = { delta ->
                                val target = (index + delta).coerceIn(0, tracks.lastIndex)
                                if (target != index) {
                                    onMove(tracks.toMutableList().apply {
                                        add(target, removeAt(index))
                                    })
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    track: PlaylistTrackEntity,
    index: Int,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color.Transparent)
            .pointerInput(track.mediaId, index) {
                var dragDistance = 0f
                detectDragGesturesAfterLongPress(
                    onDrag = { change, amount ->
                        dragDistance += amount.y
                        change.consume()
                        if (dragDistance > 50f) {
                            onMove(1)
                            dragDistance = 0f
                        } else if (dragDistance < -50f) {
                            onMove(-1)
                            dragDistance = 0f
                        }
                    },
                )
            }
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Elevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Mint)
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(track.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play track", tint = TextMuted)
    }
}

@Composable
fun PlaylistPickerDialog(
    playlists: List<PlaylistEntity>,
    onChoose: (PlaylistEntity) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tx("Add to playlist")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (playlists.isEmpty()) {
                    Text(tx("Create a playlist to keep selected tracks together."))
                }
                playlists.forEach { playlist ->
                    TextButton(onClick = { onChoose(playlist) }, modifier = Modifier.fillMaxWidth()) {
                        Text(playlist.name, color = TextPrimary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCreate) { Text(tx("New playlist")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tx("Cancel")) } },
    )
}
