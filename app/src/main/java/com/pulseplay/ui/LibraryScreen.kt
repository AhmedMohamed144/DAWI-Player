@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.library.MediaEntry
import com.pulseplay.library.SmartCategory
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.ui.theme.Ink

private const val GOOGLE_MUSIC_SEARCH_ACTION = "com.google.android.googlequicksearchbox.MUSIC_SEARCH"

private fun launchGoogleMusicSearch(context: Context): Boolean =
    try {
        context.startActivity(Intent(GOOGLE_MUSIC_SEARCH_ACTION))
        true
    } catch (error: ActivityNotFoundException) {
        false
    } catch (error: SecurityException) {
        false
    }

enum class LibraryTab(val label: String) {
    Songs("Songs"),
    Albums("Albums"),
    Artists("Artists"),
    Folders("Folders"),
    Playlists("Playlists"),
    Videos("Videos"),
}

data class LibraryHeaderState(
    val searchOpen: Boolean,
    val query: String,
    val isPlaying: Boolean,
    val firstName: String,
    val arabic: Boolean,
    val palette: PulsePalette,
)

data class LibraryHeaderCallbacks(
    val onSearchToggle: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onSettings: () -> Unit,
    val onStats: () -> Unit,
)

data class HomeBannerState(
    val title: String,
    val message: String,
    val action: String,
    val palette: PulsePalette,
)

data class HomeBannerCallbacks(
    val onAction: () -> Unit,
    val onDismiss: () -> Unit,
)

data class EmptyLibraryAction(val label: String, val onClick: () -> Unit)

@Composable
fun HomeBanner(state: HomeBannerState, callbacks: HomeBannerCallbacks) {
    var expanded by remember(state.title) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = state.palette.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, state.palette.textMuted.copy(alpha = 0.18f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).clickable { expanded = !expanded },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(state.title, color = state.palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = tx(if (expanded) "Collapse message" else "Expand message"),
                        tint = state.palette.accent,
                    )
                }
                IconButton(onClick = callbacks.onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tx("Dismiss message"), tint = state.palette.textMuted)
                }
            }
            Text(
                state.message,
                color = state.palette.textMuted,
                fontSize = 13.sp,
                maxLines = if (expanded) 3 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalButton(
                onClick = callbacks.onAction,
                modifier = Modifier.align(Alignment.End).padding(top = 5.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = state.palette.accent,
                    contentColor = state.palette.onAccent(),
                ),
            ) {
                Text(tx(state.action), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun LibraryHeader(
    state: LibraryHeaderState,
    callbacks: LibraryHeaderCallbacks,
) {
    val searchOpen = state.searchOpen
    val query = state.query
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showMusicSearchUnsupported by remember { mutableStateOf(false) }
    val detectSong = {
        if (!launchGoogleMusicSearch(context)) showMusicSearchUnsupported = true
    }
    if (showMusicSearchUnsupported) {
        AlertDialog(
            onDismissRequest = { showMusicSearchUnsupported = false },
            title = { Text(tx("Detect Song unavailable")) },
            text = { Text(tx("Google music search is not supported on this device.")) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showMusicSearchUnsupported = false }) {
                    Text(tx("OK"))
                }
            },
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (searchOpen) {
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = callbacks.onQueryChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = state.palette.textPrimary, fontSize = 18.sp),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text(tx("Search your library"), color = state.palette.textMuted)
                        inner()
                    }
                },
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                DawiCompanionLogo(isPlaying = state.isPlaying, palette = state.palette, onLongPress = detectSong)
                Column {
                    Text(
                        "DAWI",
                        color = state.palette.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                    )
                    Text(
                        greetingSubtitle(state.firstName, state.arabic),
                        color = state.palette.textMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(
                            textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr,
                        ),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = callbacks.onSearchToggle) {
                Icon(Icons.Rounded.Search, contentDescription = tx("Search"), tint = state.palette.textPrimary)
            }
            if (!searchOpen) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = tx("More"), tint = state.palette.textMuted)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(tx("Detect Song")) },
                            onClick = {
                                menuExpanded = false
                                detectSong()
                            },
                            leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text(tx("Stats & Memories")) },
                            onClick = {
                                menuExpanded = false
                                callbacks.onStats()
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text(tx("Settings")) },
                            onClick = {
                                menuExpanded = false
                                callbacks.onSettings()
                            },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryTabs(
    selected: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
    palette: PulsePalette = pulsePalette(PulseTheme.CoverGlow),
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LibraryTab.values().forEach { tab ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (active) palette.accent else palette.surface)
                    .combinedClickable(onClick = { onSelect(tab) })
                    .padding(horizontal = 17.dp, vertical = 10.dp),
            ) {
                Text(
                    tx(tab.label),
                    color = if (active) palette.onAccent() else palette.textMuted,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

data class LibraryScreenState(
    val tab: LibraryTab,
    val songs: List<MediaEntry>,
    val videos: List<MediaEntry>,
    val query: String,
    val hasPermission: Boolean,
    val errorMessage: String?,
    val targetPlaylistId: Long?,
    val palette: PulsePalette,
    val mediaCategories: Map<Long, SmartCategory> = emptyMap(),
    val lyricBadges: Map<Long, String> = emptyMap(),
    val speed: Float = 1f,
    val pitch: Float = 0f,
    val sleepMinutes: Int? = null,
    val linkPitchToSpeed: Boolean = false,
    val initialCollection: String? = null,
)

data class LibraryScreenCallbacks(
    val onRequestPermission: () -> Unit,
    val onPlay: (List<MediaEntry>, Int) -> Unit,
    val onPlayNext: (MediaEntry) -> Unit,
    val onVideo: (MediaEntry) -> Unit,
    val onAddToPlaylist: (List<MediaEntry>) -> Unit,
    val onPlayNextSelected: (List<MediaEntry>) -> Unit,
    val onShareSelected: (List<MediaEntry>) -> Unit,
    val onHideSelected: (List<MediaEntry>) -> Unit,
    val onDeleteSelected: (List<MediaEntry>) -> Unit,
    val onShareTrack: (MediaEntry) -> Unit,
    val onSaveTrackTags: (MediaEntry, String, String, String, Uri?, Boolean) -> Unit,
    val onRestoreTrack: (MediaEntry) -> Unit,
    val onSpeedPitch: (Float, Float, Boolean) -> Unit,
    val onRingtone: (MediaEntry, Int) -> Unit,
    val onSleep: (Int?) -> Unit,
    val onBedside: () -> Unit,
    val onHideTrack: (MediaEntry) -> Unit,
    val onReclassify: (MediaEntry, SmartCategory) -> Unit,
    val onConsumeInitialCollection: () -> Unit = {},
)

private data class MediaRowState(
    val entry: MediaEntry,
    val title: String,
    val subtitle: String?,
    val inlineDuration: String?,
    val palette: PulsePalette,
    val selected: Boolean,
    val lyricBadge: String?,
)

private data class MediaRowCallbacks(
    val onPlayNext: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onInfo: () -> Unit,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
)

@Composable
fun LibraryScreen(
    state: LibraryScreenState,
    callbacks: LibraryScreenCallbacks,
    modifier: Modifier = Modifier,
) {
    val tab = state.tab
    val songs = state.songs
    val videos = state.videos
    val query = state.query
    val hasPermission = state.hasPermission
    val errorMessage = state.errorMessage
    val targetPlaylistId = state.targetPlaylistId
    val palette = state.palette
    val mediaCategories = state.mediaCategories
    val lyricBadges = state.lyricBadges
    val onRequestPermission = callbacks.onRequestPermission
    val onPlay = callbacks.onPlay
    val onPlayNext = callbacks.onPlayNext
    val onVideo = callbacks.onVideo
    val onAddToPlaylist = callbacks.onAddToPlaylist
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var actionEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var selectedCollection by remember(tab) { mutableStateOf<String?>(null) }
    var showSelectionSheet by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Title") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var categoryFilter by remember(tab) { mutableStateOf<SmartCategory?>(null) }
    LaunchedEffect(state.initialCollection, tab) {
        val target = state.initialCollection
        if (target != null) {
            selectedCollection = target
            selectedIds = emptySet()
            callbacks.onConsumeInitialCollection()
        }
    }
    val visibleItems = remember(tab, songs, videos, query, sortBy) {
        val source = if (tab == LibraryTab.Videos) videos else songs
        val filtered = if (query.isBlank()) source else source.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true) ||
                it.libraryFolder().contains(query, ignoreCase = true)
        }
        when (tab) {
            LibraryTab.Albums -> filtered.distinctBy(MediaEntry::album)
                .sortedBy { it.displayAlbum("").lowercase() }
            LibraryTab.Artists -> filtered.distinctBy(MediaEntry::artist)
                .sortedBy { it.displayArtist("").lowercase() }
            LibraryTab.Folders -> filtered.distinctBy(MediaEntry::libraryFolder)
            LibraryTab.Songs -> when (sortBy) {
                "Artist" -> filtered.sortedBy { it.artist.lowercase() }
                "Duration" -> filtered.sortedBy(MediaEntry::durationMs)
                "Date added" -> filtered.sortedByDescending(MediaEntry::dateAddedSec)
                else -> filtered.sortedBy { it.title.lowercase() }
            }
            else -> filtered
        }
    }
    val selection = selectedIds.isNotEmpty()
    val lazyListState = rememberLazyListState()
    var infoEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var confirmDeleteSelection by remember { mutableStateOf<List<MediaEntry>?>(null) }
    val collectionTracks = remember(selectedCollection, tab, songs, query) {
        val group = selectedCollection ?: return@remember emptyList()
        songs.filter { entry ->
            val belongs = when (tab) {
                LibraryTab.Albums -> entry.album == group
                LibraryTab.Artists -> entry.artist == group
                else -> false
            }
            belongs && (query.isBlank() ||
                entry.title.contains(query, ignoreCase = true) ||
                entry.artist.contains(query, ignoreCase = true) ||
                entry.album.contains(query, ignoreCase = true))
        }.sortedBy { it.title.lowercase() }
    }
    val categorizedItems = remember(visibleItems, mediaCategories, categoryFilter, tab) {
        if (tab != LibraryTab.Songs || categoryFilter == null) visibleItems
        else visibleItems.filter { mediaCategories[it.id] == categoryFilter }
    }
    val displayedSongs = if (selectedCollection != null) collectionTracks else categorizedItems

    BackHandler(enabled = selectedCollection != null) {
        selectedCollection = null
        selectedIds = emptySet()
    }

    BackHandler(enabled = selectedIds.isNotEmpty()) {
        showSelectionSheet = false
        selectedIds = emptySet()
    }

    actionEntry?.let { entry ->
        TrackActionSheet(
            state = TrackActionState(
                entry = entry,
                palette = palette,
                category = mediaCategories[entry.id] ?: SmartCategory.MUSIC,
                speed = state.speed,
                pitch = state.pitch,
                sleepMinutes = state.sleepMinutes,
                linkPitchToSpeed = state.linkPitchToSpeed,
            ),
            callbacks = TrackActionCallbacks(
                onDismiss = { actionEntry = null },
                onAddToPlaylist = { actionEntry = null; onAddToPlaylist(listOf(entry)) },
                onPlayNext = { actionEntry = null; callbacks.onPlayNext(entry) },
                onShare = { actionEntry = null; callbacks.onShareTrack(entry) },
                onSaveTags = { title, artist, album, cover, useAlbum ->
                    callbacks.onSaveTrackTags(entry, title, artist, album, cover, useAlbum)
                },
                onRestore = { actionEntry = null; callbacks.onRestoreTrack(entry) },
                onSpeedPitch = callbacks.onSpeedPitch,
                onRingtone = { callbacks.onRingtone(entry, it) },
                onSleep = callbacks.onSleep,
                onBedside = { actionEntry = null; callbacks.onBedside() },
                onHide = { actionEntry = null; callbacks.onHideTrack(entry) },
                onArtist = { actionEntry = null; selectedCollection = entry.artist; selectedIds = emptySet() },
                onAlbum = { actionEntry = null; selectedCollection = entry.album; selectedIds = emptySet() },
                onReclassify = { actionEntry = null; callbacks.onReclassify(entry, it) },
                onDelete = { actionEntry = null; callbacks.onDeleteSelected(listOf(entry)) },
            ),
        )
    }

    confirmDeleteSelection?.let { entries ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSelection = null },
            title = { Text(tx("Delete selected audio?")) },
            text = { Text(tx("DAWI will ask Android to move these files to Recently deleted.")) },
            confirmButton = {
                TextButton(onClick = {
                    callbacks.onDeleteSelected(entries)
                    selectedIds = emptySet()
                    confirmDeleteSelection = null
                }) { Text(tx("Delete"), color = Color(0xFFFF9D8F)) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSelection = null }) { Text(tx("Cancel")) } },
        )
    }

    if (showSelectionSheet && selection) {
        val selectedEntries = displayedSongs.filter { it.id in selectedIds }
        SelectionActionsSheet(
            state = SelectionSheetState(
                count = selectedEntries.size,
                addLabel = if (targetPlaylistId == null) "Add to playlist" else "Add tracks",
                palette = palette,
            ),
            callbacks = SelectionSheetCallbacks(
                onDismiss = { showSelectionSheet = false },
                onAddToPlaylist = {
                    showSelectionSheet = false
                    onAddToPlaylist(selectedEntries)
                    selectedIds = emptySet()
                },
                onPlayNext = {
                    showSelectionSheet = false
                    callbacks.onPlayNextSelected(selectedEntries)
                    selectedIds = emptySet()
                },
                onShare = {
                    showSelectionSheet = false
                    callbacks.onShareSelected(selectedEntries)
                },
                onHide = {
                    showSelectionSheet = false
                    callbacks.onHideSelected(selectedEntries)
                    selectedIds = emptySet()
                },
                onDelete = {
                    showSelectionSheet = false
                    confirmDeleteSelection = selectedEntries
                },
                onClear = {
                    showSelectionSheet = false
                    selectedIds = emptySet()
                },
            ),
        )
    }

    infoEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { infoEntry = null },
            title = { Text(entry.displayTitle(tx("Untitled media"))) },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        "${entry.displayArtist(tx("Unknown artist"))}\n" +
                            "${entry.displayAlbum(tx("Unknown album"))}\n" +
                            ltrIsolate(entry.durationLabel),
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { infoEntry = null }) { Text(tx("Close")) } },
        )
    }

    when {
        tab == LibraryTab.Playlists -> PlaylistLanding(modifier, palette)
        !hasPermission -> EmptyLibrary(
            title = tx("Your sound, right here"),
            message = tx("DAWI only reads media stored on this device."),
            action = EmptyLibraryAction(tx("Browse local media"), onRequestPermission),
            errorMessage = errorMessage,
            icon = Icons.Rounded.LibraryMusic,
            modifier = modifier,
            accent = palette.accent,
        )
        (if (selectedCollection != null) collectionTracks.isEmpty() else visibleItems.isEmpty()) -> {
            if (selectedCollection != null) {
                Column(modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.IconButton(onClick = { selectedCollection = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back"), tint = palette.textPrimary)
                        }
                        Text(
                            if (tab == LibraryTab.Albums) songs.firstOrNull { it.album == selectedCollection }?.displayAlbum(tx("Unknown album")).orEmpty()
                            else songs.firstOrNull { it.artist == selectedCollection }?.displayArtist(tx("Unknown artist")).orEmpty(),
                            color = palette.textMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    EmptyLibrary(
                        title = tx("No local matches"),
                        message = tx("Try another title, artist, or album."),
                        action = null,
                        errorMessage = errorMessage,
                        icon = Icons.Rounded.LibraryMusic,
                        modifier = Modifier.weight(1f),
                        accent = palette.accent,
                    )
                }
            } else {
                EmptyLibrary(
                    title = if (query.isBlank()) tx("Your library is taking shape") else tx("No local matches"),
                    message = if (query.isBlank()) {
                        tx("Add audio or video to this device and it will appear here.")
                    } else {
                        tx("Try another title, artist, or album.")
                    },
                    action = null,
                    errorMessage = errorMessage,
                    icon = if (tab == LibraryTab.Videos) Icons.Rounded.VideoLibrary else Icons.Rounded.LibraryMusic,
                    modifier = modifier,
                    accent = palette.accent,
                )
            }
        }
        else -> Column(modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedCollection != null) {
                    androidx.compose.material3.IconButton(onClick = { selectedCollection = null; selectedIds = emptySet() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back"), tint = palette.textPrimary)
                    }
                    Text(
                        if (tab == LibraryTab.Albums) songs.firstOrNull { it.album == selectedCollection }?.displayAlbum(tx("Unknown album")).orEmpty()
                        else songs.firstOrNull { it.artist == selectedCollection }?.displayArtist(tx("Unknown artist")).orEmpty(),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                } else {
                    Text(
                        if (selection) "${selectedIds.size} ${tx("selected")}" else "${displayedSongs.size} ${tx(tab.label).lowercase()}",
                        color = palette.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (selection) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { showSelectionSheet = true },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent(),
                            ),
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(tx("Actions"), fontSize = 12.sp, maxLines = 1)
                        }
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = tx("Clear"), tint = palette.textMuted)
                        }
                    }
                } else if (tab == LibraryTab.Songs || selectedCollection != null) {
                    FilledTonalButton(
                        onClick = { onPlay(displayedSongs, 0) },
                        enabled = displayedSongs.isNotEmpty(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent(),
                        ),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(tx("Play all"), fontSize = 12.sp)
                    }
                    androidx.compose.material3.IconButton(
                        onClick = { if (displayedSongs.isNotEmpty()) onPlay(displayedSongs.shuffled(), 0) },
                        enabled = displayedSongs.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = tx("Shuffle"), tint = palette.accent)
                    }
                    Box {
                        androidx.compose.material3.IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = tx("Sort"), tint = palette.textPrimary)
                        }
                        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            listOf("Title", "Artist", "Duration", "Date added").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(tx(option)) },
                                    onClick = {
                                        sortBy = option
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
            if (tab == LibraryTab.Songs && selectedCollection == null) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    listOf(
                        null to "All",
                        SmartCategory.MUSIC to "Music",
                        SmartCategory.QURAN to "Quran",
                        SmartCategory.PODCAST to "Podcasts",
                    ).forEach { (category, label) ->
                        FilterChip(
                            selected = categoryFilter == category,
                            onClick = { categoryFilter = category },
                            label = { Text(tx(label), fontSize = 11.sp) },
                        )
                    }
                }
            }
            when {
                tab == LibraryTab.Albums && selectedCollection == null -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(visibleItems, key = { "album:${it.id}" }) { entry ->
                            Column(
                                Modifier.clip(RoundedCornerShape(18.dp)).clickable { selectedCollection = entry.album }.padding(bottom = 5.dp),
                            ) {
                                Artwork(entry, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)), accent = palette.accent, cornerRadius = 0.dp)
                                Text(
                                    entry.displayAlbum(tx("Unknown album")),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                                )
                                Text(
                                    songCountLabel(songs.count { it.album == entry.album }),
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                                )
                            }
                        }
                    }
                }
                tab == LibraryTab.Artists && selectedCollection == null -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(visibleItems, key = { "artist:${it.id}" }) { entry ->
                            Column(
                                Modifier.clip(RoundedCornerShape(18.dp)).clickable { selectedCollection = entry.artist }.padding(horizontal = 2.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Artwork(entry, Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape), accent = palette.accent, cornerRadius = 0.dp)
                                Text(
                                    entry.displayArtist(tx("Unknown artist")),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 7.dp),
                                )
                                Text(
                                    songCountLabel(songs.count { it.artist == entry.artist }),
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.weight(1f).pointerInput(displayedSongs) {
                            var lastSelectedId: Long? = null
                            fun selectAt(y: Float) {
                                val itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                    val itemTop = item.offset
                                    y.toInt() >= itemTop && y.toInt() < itemTop + item.size
                                }
                                val entry = itemInfo?.index?.let(displayedSongs::getOrNull)
                                if (entry != null && entry.id != lastSelectedId) {
                                    selectedIds = selectedIds + entry.id
                                    lastSelectedId = entry.id
                                }
                            }
                            detectDragGesturesAfterLongPress(
                                onDragStart = { selectAt(it.y) },
                                onDrag = { change, _ ->
                                    selectAt(change.position.y)
                                    change.consume()
                                },
                            )
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        itemsIndexed(displayedSongs, key = { _, entry -> "${tab.name}:${entry.id}" }) { index, entry ->
                            val groupedSubtitle = when (tab) {
                                LibraryTab.Folders -> songCountLabel(songs.count { it.libraryFolder() == entry.libraryFolder() })
                                LibraryTab.Videos -> null
                                else -> entry.displayArtist(tx("Unknown artist"))
                            }
                            MediaRow(
                                state = MediaRowState(
                                    entry = entry,
                                    title = if (tab == LibraryTab.Folders) {
                                        entry.libraryFolder().let { if (it == "Unknown folder") tx(it) else it }
                                    } else entry.displayTitle(tx("Untitled media")),
                                    subtitle = groupedSubtitle,
                                    inlineDuration = if (tab == LibraryTab.Songs || selectedCollection != null) entry.durationLabel else null,
                                    palette = palette,
                                    selected = entry.id in selectedIds,
                                    lyricBadge = lyricBadges[entry.id],
                                ),
                                callbacks = MediaRowCallbacks(
                                    onPlayNext = { onPlayNext(entry) },
                                    onAddToPlaylist = { onAddToPlaylist(listOf(entry)) },
                                    onInfo = { actionEntry = entry },
                                    onClick = {
                                        if (selection || targetPlaylistId != null) {
                                            selectedIds = selectedIds.toggle(entry.id)
                                        } else if (tab == LibraryTab.Videos) {
                                            onVideo(entry)
                                        } else if (tab == LibraryTab.Folders) {
                                            onPlay(songs.filter { it.libraryFolder() == entry.libraryFolder() }, 0)
                                        } else {
                                            onPlay(displayedSongs, index)
                                        }
                                    },
                                    onLongClick = { selectedIds = selectedIds + entry.id },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> =
    if (id in this) this - id else this + id

private data class SelectionSheetState(
    val count: Int,
    val addLabel: String,
    val palette: PulsePalette,
)

private data class SelectionSheetCallbacks(
    val onDismiss: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onPlayNext: () -> Unit,
    val onShare: () -> Unit,
    val onHide: () -> Unit,
    val onDelete: () -> Unit,
    val onClear: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionActionsSheet(
    state: SelectionSheetState,
    callbacks: SelectionSheetCallbacks,
) {
    val palette = state.palette
    ModalBottomSheet(
        onDismissRequest = callbacks.onDismiss,
        containerColor = palette.background,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "${state.count} ${tx("selected")}",
                color = palette.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SelectionActionRow(Icons.Rounded.PlaylistAdd, tx(state.addLabel), palette.accent, callbacks.onAddToPlaylist)
            SelectionActionRow(Icons.Rounded.SkipNext, tx("Play next"), palette.accent, callbacks.onPlayNext)
            SelectionActionRow(Icons.Rounded.Share, tx("Share audio"), palette.accent, callbacks.onShare)
            SelectionActionRow(Icons.Rounded.VisibilityOff, tx("Hide"), palette.accent, callbacks.onHide)
            SelectionActionRow(Icons.Rounded.Delete, tx("Delete"), Color(0xFFFF8B80), callbacks.onDelete)
            SelectionActionRow(Icons.Rounded.Close, tx("Clear"), palette.textMuted, callbacks.onClear)
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SelectionActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, color = if (tint == Color(0xFFFF8B80)) tint else MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, modifier = Modifier.padding(start = 13.dp))
    }
}

@Composable
private fun EmptyLibrary(
    title: String,
    message: String,
    action: EmptyLibraryAction?,
    errorMessage: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    accent: Color,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(23.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                errorMessage ?: message,
                color = if (errorMessage == null) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFFF9D8F),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = action.onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                ) { Text(action.label, color = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.64f) Ink else Color.White) }
            }
        }
    }
}

@Composable
private fun PlaylistLanding(modifier: Modifier = Modifier, palette: PulsePalette) {
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 12.dp)
                .height(104.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(palette.surface)
                .combinedClickable(onClick = {}),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = palette.accent)
            Spacer(Modifier.size(10.dp))
            Text(tx("Create a playlist"), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
        }
        Text(tx("YOUR COLLECTION"), color = palette.textMuted, fontSize = 11.sp, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(10.dp))
        Text(tx("Playlists you make stay on this device."), color = palette.textMuted, fontSize = 14.sp)
    }
}

@Composable
private fun MediaRow(
    state: MediaRowState,
    callbacks: MediaRowCallbacks,
) {
    val entry = state.entry
    val title = state.title
    val subtitle = state.subtitle
    val inlineDuration = state.inlineDuration
    val palette = state.palette
    val selected = state.selected
    val lyricBadge = state.lyricBadge
    val onPlayNext = callbacks.onPlayNext
    val onAddToPlaylist = callbacks.onAddToPlaylist
    val onInfo = callbacks.onInfo
    val onClick = callbacks.onClick
    val onLongClick = callbacks.onLongClick
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) palette.elevated else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.isVideo) {
            Artwork(entry, Modifier.size(width = 91.dp, height = 60.dp), accent = palette.accent)
        } else {
            Box(Modifier.size(58.dp)) {
                Artwork(entry, Modifier.fillMaxSize(), accent = palette.accent)
                if (selected) {
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Ink.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(textDirection = TextDirection.ContentOrLtr),
            )
            Spacer(Modifier.height(3.dp))
            if (inlineDuration != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            subtitle ?: entry.displayArtist(tx("Unknown artist")),
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        )
                        if (lyricBadge != null) {
                            Text(
                                tx(lyricBadge),
                                color = palette.primary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.12f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                        Text(" · ", color = palette.textMuted, fontSize = 12.sp)
                        Text(
                            ltrIsolate(inlineDuration),
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                    }
                }
            } else {
                Text(
                    subtitle ?: entry.displayArtist(if (entry.isVideo) tx("On this device") else tx("Unknown artist")),
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                )
            }
            if (subtitle == null && inlineDuration == null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    ltrIsolate(entry.durationLabel),
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
                }
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = palette.accent)
        } else {
            var menuExpanded by remember(entry.id) { mutableStateOf(false) }
            Box {
                androidx.compose.material3.IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = tx("More"), tint = palette.textMuted)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(tx("Play next")) },
                        onClick = { menuExpanded = false; onPlayNext() },
                    )
                    DropdownMenuItem(
                        text = { Text(tx("Add to playlist")) },
                        onClick = { menuExpanded = false; onAddToPlaylist() },
                    )
                    DropdownMenuItem(
                        text = { Text(tx("Track info")) },
                        onClick = { menuExpanded = false; onInfo() },
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark(accent: Color, secondaryAccent: Color) {
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(accent, secondaryAccent))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.64f) Ink else Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}
