@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.data.PlaylistEntity
import com.pulseplay.data.PlaylistTrackEntity
import com.pulseplay.library.MediaEntry
import com.pulseplay.library.isUnknownSentinel
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette

data class PlaylistSummary(val trackCount: Int, val totalDurationMs: Long)

data class SmartPlaylist(val name: String, val tracks: List<MediaEntry>)

data class PlaylistScreenState(
    val modifier: Modifier,
    val playlists: List<PlaylistEntity>,
    val previews: Map<Long, MediaEntry>,
    val summaries: Map<Long, PlaylistSummary>,
    val selectedPlaylist: PlaylistEntity?,
    val tracks: List<PlaylistTrackEntity>,
    val errorMessage: String?,
    val palette: PulsePalette,
    val smartPlaylists: List<SmartPlaylist>,
    val trackPreviews: Map<Long, List<String>> = emptyMap(),
    val quranSuggestions: List<MediaEntry> = emptyList(),
)

data class PlaylistScreenCallbacks(
    val onCreate: (String) -> Unit,
    val onOpen: (PlaylistEntity) -> Unit,
    val onBack: () -> Unit,
    val onDelete: (PlaylistEntity) -> Unit,
    val onAddSongs: (Long) -> Unit,
    val onPlay: (List<MediaEntry>, Int) -> Unit,
    val onMove: (List<PlaylistTrackEntity>) -> Unit,
    val onPlayNext: (MediaEntry) -> Unit,
    val onAddTrack: (MediaEntry) -> Unit,
    val onRemoveTrack: (PlaylistTrackEntity) -> Unit,
    val onOpenSmart: (SmartPlaylist) -> Unit,
    val onCreateQuran: (List<MediaEntry>) -> Unit,
    val onDismissQuranSuggestion: () -> Unit,
)

private data class PlaylistTrackRowState(
    val track: PlaylistTrackEntity,
    val index: Int,
    val accent: Color,
    val isDragging: Boolean,
    val dragActive: Boolean,
)

private data class PlaylistTrackRowCallbacks(
    val onClick: () -> Unit,
    val onDragStart: (Long) -> Unit,
    val onDragMove: (Long, Int) -> Unit,
    val onDragEnd: () -> Unit,
    val onInfo: (PlaylistTrackEntity) -> Unit,
    val onPlayNext: (MediaEntry) -> Unit,
    val onAddTrack: (MediaEntry) -> Unit,
    val onRemove: (PlaylistTrackEntity) -> Unit,
)

@Composable
fun PlaylistScreen(
    state: PlaylistScreenState,
    callbacks: PlaylistScreenCallbacks,
) {
    val modifier = state.modifier
    val playlists = state.playlists
    val previews = state.previews
    val summaries = state.summaries
    val selectedPlaylist = state.selectedPlaylist
    val tracks = state.tracks
    val errorMessage = state.errorMessage
    val palette = state.palette
    val smartPlaylists = state.smartPlaylists
    val trackPreviews = state.trackPreviews
    val quranSuggestions = state.quranSuggestions
    val onCreate = callbacks.onCreate
    val onOpen = callbacks.onOpen
    val onBack = callbacks.onBack
    val onDelete = callbacks.onDelete
    val onAddSongs = callbacks.onAddSongs
    val onPlay = callbacks.onPlay
    val onMove = callbacks.onMove
    val onPlayNext = callbacks.onPlayNext
    val onAddTrack = callbacks.onAddTrack
    val onRemoveTrack = callbacks.onRemoveTrack
    val onOpenSmart = callbacks.onOpenSmart
    val onCreateQuran = callbacks.onCreateQuran
    val onDismissQuranSuggestion = callbacks.onDismissQuranSuggestion
    var showCreateDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var pendingRemove by remember { mutableStateOf<PlaylistTrackEntity?>(null) }
    var infoTrack by remember { mutableStateOf<PlaylistTrackEntity?>(null) }
    var dragOrder by remember(selectedPlaylist?.id) { mutableStateOf<List<PlaylistTrackEntity>?>(null) }
    var draggingTrackId by remember(selectedPlaylist?.id) { mutableStateOf<Long?>(null) }
    var quranSuggestionVisible by remember(quranSuggestions) { mutableStateOf(quranSuggestions.isNotEmpty()) }
    var selectedQuranIds by remember(quranSuggestions) {
        mutableStateOf<Set<Long>>(quranSuggestions.mapTo(mutableSetOf(), MediaEntry::id))
    }
    val displayedTracks = dragOrder ?: tracks

    LaunchedEffect(tracks, dragOrder, draggingTrackId) {
        if (draggingTrackId == null && dragOrder?.map(PlaylistTrackEntity::mediaId) == tracks.map(PlaylistTrackEntity::mediaId)) {
            dragOrder = null
        }
    }

    pendingDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tx("Delete this playlist?")) },
            text = { Text(tx("This removes the playlist from this device. Audio files stay where they are.")) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(playlist)
                    pendingDelete = null
                }) { Text(tx("Delete"), color = Color(0xFFFF9D8F)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(tx("Cancel")) } },
        )
    }

    infoTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { infoTrack = null },
            title = { Text(track.title) },
            text = {
                val artist = if (isUnknownSentinel(track.artist)) tx("Unknown artist") else track.artist
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text("$artist\n${tx("Duration")}: ${ltrIsolate(com.pulseplay.library.formatClock(track.durationMs))}")
                }
                if (quranSuggestionVisible && quranSuggestions.isNotEmpty()) {
                    AlertDialog(
                        onDismissRequest = {
                            quranSuggestionVisible = false
                            onDismissQuranSuggestion()
                        },
                        title = { Text(tx("Organize Quran audio?")) },
                        text = {
                            Column(
                                Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                            ) {
                                Text(tx("Choose local tracks to add to قرآنيات."), color = TextMuted, fontSize = 12.sp)
                                quranSuggestions.forEach { entry ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = entry.id in selectedQuranIds,
                                            onCheckedChange = { checked ->
                                                selectedQuranIds = if (checked) selectedQuranIds + entry.id else selectedQuranIds - entry.id
                                            },
                                        )
                                        Text(
                                            entry.displayTitle(tx("Untitled media")),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    onCreateQuran(quranSuggestions.filter { it.id in selectedQuranIds })
                                    quranSuggestionVisible = false
                                },
                                enabled = selectedQuranIds.isNotEmpty(),
                            ) { Text(tx("Create قرآنيات")) }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                quranSuggestionVisible = false
                                onDismissQuranSuggestion()
                            }) { Text(tx("Not now")) }
                        },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { infoTrack = null }) { Text(tx("Close")) } },
        )
    }
    pendingRemove?.let { track ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(tx("Remove")) },
            text = { Text(track.title) },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveTrack(track)
                    pendingRemove = null
                }) { Text(tx("Remove")) }
            },
            dismissButton = { TextButton(onClick = { pendingRemove = null }) { Text(tx("Cancel")) } },
        )
    }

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
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tx("YOUR COLLECTION"), color = TextMuted, fontSize = 11.sp, letterSpacing = 1.4.sp, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent(),
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onAccent())
                    Spacer(Modifier.size(4.dp))
                    Text(tx("Create a playlist"), color = palette.onAccent())
                }
            }
            if (errorMessage != null) {
                Text(errorMessage, color = Color(0xFFFF9D8F), modifier = Modifier.padding(vertical = 8.dp))
            }
            if (smartPlaylists.isNotEmpty()) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(smartPlaylists.take(5), key = { it.name }) { smart ->
                        Column(
                            Modifier.width(176.dp).clip(RoundedCornerShape(16.dp))
                                .background(Surface).combinedClickable(onClick = { onOpenSmart(smart) })
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                val icon = when (smart.name) {
                                    "Favorites" -> Icons.Rounded.Favorite
                                    "Recently Played" -> Icons.Rounded.History
                                    "Recently Added" -> Icons.Rounded.NewReleases
                                    "Most Played" -> Icons.Rounded.Whatshot
                                    else -> Icons.Rounded.AutoAwesome
                                }
                                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Text(
                                    tx(smart.name),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(songCountLabel(smart.tracks.size), color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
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
                                    .background(Brush.linearGradient(listOf(palette.accent, palette.secondary, Elevated))),
                                contentAlignment = Alignment.Center,
                            ) {
                                val preview = previews[playlist.id]
                                if (playlist.name == "قرآنيات") {
                                    Icon(
                                        painter = painterResource(com.pulseplay.R.drawable.ic_quran_mushaf),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(0.7f).align(Alignment.Center),
                                    )
                                } else if (preview != null) {
                                    Artwork(preview, Modifier.fillMaxSize(), accent = palette.accent, cornerRadius = 0.dp)
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
                                }
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(playlist.name, color = TextPrimary, fontWeight = FontWeight.Bold)
                                val summary = summaries[playlist.id] ?: PlaylistSummary(0, 0L)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        playlistSummaryLabel(summary.trackCount, summary.totalDurationMs, LocalArabic.current),
                                        color = TextMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                                trackPreviews[playlist.id].orEmpty().take(2).forEach { title ->
                                    Text(
                                        title,
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            var menuExpanded by remember(playlist.id) { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = tx("More"), tint = TextMuted)
                                }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text(tx("Delete playlist")) },
                                        onClick = {
                                            menuExpanded = false
                                            pendingDelete = playlist
                                        },
                                    )
                                }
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back to playlists"), tint = TextPrimary)
                }
                Text(tx("Back to playlists"), color = TextMuted, modifier = Modifier.weight(1f))
                IconButton(onClick = { onAddSongs(selectedPlaylist.id) }) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = tx("Add songs"), tint = palette.accent)
                }
            }
            PlaylistHero(
                title = selectedPlaylist.name,
                tracks = tracks,
                palette = palette,
                onPlay = { queue ->
                    if (queue.isNotEmpty()) onPlay(queue, 0)
                },
                onShuffle = { queue ->
                    if (queue.isNotEmpty()) onPlay(queue.shuffled(), 0)
                },
            )
            if (displayedTracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tx("A playlist with room to grow."), color = TextMuted)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { onAddSongs(selectedPlaylist.id) }) { Text(tx("Add local songs")) }
                    }
                }
            } else {
                Text(
                    tx("tracks · drag to reorder"),
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 22.dp, top = 7.dp, bottom = 2.dp),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 15.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    itemsIndexed(displayedTracks, key = { _, track -> track.mediaId }) { index, track ->
                        PlaylistTrackRow(
                            modifier = Modifier.animateItem(),
                            state = PlaylistTrackRowState(
                                track = track,
                                index = index,
                                accent = palette.accent,
                                isDragging = draggingTrackId == track.mediaId,
                                dragActive = draggingTrackId != null,
                            ),
                            callbacks = PlaylistTrackRowCallbacks(
                                onClick = {
                                    val queue = displayedTracks.map {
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
                                onDragStart = { mediaId ->
                                    draggingTrackId = mediaId
                                    dragOrder = tracks
                                },
                                onDragMove = { mediaId, delta ->
                                    val current = dragOrder ?: tracks
                                    val source = current.indexOfFirst { it.mediaId == mediaId }
                                    val target = (source + delta).coerceIn(0, current.lastIndex)
                                    if (source >= 0 && target != source) {
                                        dragOrder = current.toMutableList().apply {
                                            add(target, removeAt(source))
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val finalOrder = dragOrder
                                    if (finalOrder != null && finalOrder.map(PlaylistTrackEntity::mediaId) != tracks.map(PlaylistTrackEntity::mediaId)) {
                                        onMove(finalOrder)
                                    } else {
                                        dragOrder = null
                                    }
                                    draggingTrackId = null
                                },
                                onInfo = { infoTrack = it },
                                onPlayNext = { onPlayNext(it) },
                                onAddTrack = { onAddTrack(it) },
                                onRemove = { pendingRemove = it },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistHero(
    title: String,
    tracks: List<PlaylistTrackEntity>,
    palette: PulsePalette,
    onPlay: (List<MediaEntry>) -> Unit,
    onShuffle: (List<MediaEntry>) -> Unit,
) {
    val queue = remember(tracks) {
        tracks.map { track ->
            MediaEntry(
                id = track.mediaId,
                uri = android.net.Uri.parse(track.uri),
                title = track.title,
                artist = track.artist,
                album = "",
                durationMs = track.durationMs,
            )
        }
    }
    val uniqueTracks = remember(queue) { queue.distinctBy(MediaEntry::id).take(4) }
    val totalDuration = tracks.sumOf { it.durationMs }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(174.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.26f), Surface, palette.secondary.copy(alpha = 0.14f))))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(138.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(palette.accent, palette.secondary))),
        ) {
            if (uniqueTracks.isEmpty()) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onAccent(), modifier = Modifier.fillMaxSize(0.42f).align(Alignment.Center))
            } else {
                Column(Modifier.fillMaxSize()) {
                    for (row in 0..1) {
                        Row(Modifier.weight(1f)) {
                            for (column in 0..1) {
                                val index = row * 2 + column
                                Box(Modifier.weight(1f).fillMaxSize().padding(0.5.dp)) {
                                    val entry = uniqueTracks.getOrNull(index)
                                    if (entry != null) {
                                        Artwork(entry, Modifier.fillMaxSize(), accent = palette.accent, cornerRadius = 0.dp)
                                    } else {
                                        Box(Modifier.fillMaxSize().background(palette.elevated))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)))))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                title,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    playlistSummaryLabel(tracks.size, totalDuration, LocalArabic.current),
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FilledTonalButton(
                    onClick = { onPlay(queue) },
                    enabled = queue.isNotEmpty(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(3.dp))
                    Text(tx("Play"), fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { onShuffle(queue) },
                    enabled = queue.isNotEmpty(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.elevated, contentColor = TextPrimary),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(3.dp))
                    Text(tx("Shuffle"), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    modifier: Modifier = Modifier,
    state: PlaylistTrackRowState,
    callbacks: PlaylistTrackRowCallbacks,
) {
    val track = state.track
    val index = state.index
    val accent = state.accent
    val onClick = callbacks.onClick
    val latestCallbacks = rememberUpdatedState(callbacks)
    val onInfo = callbacks.onInfo
    val onPlayNext = callbacks.onPlayNext
    val onAddTrack = callbacks.onAddTrack
    val onRemove = callbacks.onRemove
    val entry = remember(track) {
        MediaEntry(
            id = track.mediaId,
            uri = android.net.Uri.parse(track.uri),
            title = track.title,
            artist = track.artist,
            album = "",
            durationMs = track.durationMs,
        )
    }
    var menuExpanded by remember(track.mediaId) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (state.isDragging) 1.03f else 1f, label = "playlist drag scale")
    val elevation by animateDpAsState(if (state.isDragging) 12.dp else 0.dp, label = "playlist drag elevation")
    val alpha by animateFloatAsState(
        if (state.dragActive && !state.isDragging) 0.65f else 1f,
        label = "playlist drag dim",
    )
    Row(
        modifier.fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = elevation.toPx()
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(17.dp)).background(Color.Transparent)
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "≡",
            color = if (state.isDragging) accent else TextMuted,
            fontSize = 19.sp,
            modifier = Modifier.padding(end = 7.dp).pointerInput(Unit) {
                var dragDistance = 0f
                val threshold = 52.dp.toPx()
                detectDragGestures(
                    onDragStart = {
                        latestCallbacks.value.onDragStart(track.mediaId)
                        dragDistance = 0f
                    },
                    onDragEnd = { latestCallbacks.value.onDragEnd() },
                    onDragCancel = { latestCallbacks.value.onDragEnd() },
                    onDrag = { change, amount ->
                        dragDistance += amount.y
                        change.consume()
                        if (dragDistance >= threshold) {
                            latestCallbacks.value.onDragMove(track.mediaId, 1)
                            dragDistance -= threshold
                        } else if (dragDistance <= -threshold) {
                            latestCallbacks.value.onDragMove(track.mediaId, -1)
                            dragDistance += threshold
                        }
                    },
                )
            },
        )
        Artwork(entry, Modifier.size(52.dp), accent = accent)
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(entry.displayTitle(tx("Untitled media")), color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr))
            Text(entry.displayArtist(tx("Unknown artist")), color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr))
        }
        Box {
            androidx.compose.material3.IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = tx("More"), tint = TextMuted)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(tx("Play next")) },
                    onClick = { menuExpanded = false; onPlayNext(entry) },
                )
                DropdownMenuItem(
                    text = { Text(tx("Add to playlist")) },
                    onClick = { menuExpanded = false; onAddTrack(entry) },
                )
                DropdownMenuItem(
                    text = { Text(tx("Remove")) },
                    onClick = { menuExpanded = false; onRemove(track) },
                )
                DropdownMenuItem(
                    text = { Text(tx("Track info")) },
                    onClick = { menuExpanded = false; onInfo(track) },
                )
            }
        }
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
