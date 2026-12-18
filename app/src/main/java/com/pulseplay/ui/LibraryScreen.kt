@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.library.MediaEntry
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary

enum class LibraryTab(val label: String) {
    Songs("Songs"),
    Albums("Albums"),
    Playlists("Playlists"),
    Videos("Videos"),
}

@Composable
fun LibraryHeader(
    searchOpen: Boolean,
    query: String,
    onSearchToggle: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (searchOpen) {
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 18.sp),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text(tx("Search your library"), color = TextMuted)
                        inner()
                    }
                },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark()
                Spacer(Modifier.size(11.dp))
                Column {
                    Text(
                        "PulsePlay",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                    )
                    Text(
                        tx("YOUR SOUND. YOUR SPACE."),
                        color = TextMuted,
                        fontSize = 8.sp,
                        letterSpacing = 1.6.sp,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = onSearchToggle) {
                Icon(Icons.Rounded.Search, contentDescription = tx("Search"), tint = TextPrimary)
            }
            if (!searchOpen) {
                androidx.compose.material3.IconButton(onClick = onSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = tx("Settings"), tint = TextMuted)
                }
            }
        }
    }
}

@Composable
fun LibraryTabs(selected: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LibraryTab.values().forEach { tab ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (active) Mint else Surface)
                    .combinedClickable(onClick = { onSelect(tab) })
                    .padding(horizontal = 17.dp, vertical = 10.dp),
            ) {
                Text(
                    tx(tab.label),
                    color = if (active) Ink else TextMuted,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    tab: LibraryTab,
    songs: List<MediaEntry>,
    videos: List<MediaEntry>,
    query: String,
    hasPermission: Boolean,
    errorMessage: String?,
    targetPlaylistId: Long?,
    onRequestPermission: () -> Unit,
    onPlay: (List<MediaEntry>, Int) -> Unit,
    onVideo: (MediaEntry) -> Unit,
    onAddToPlaylist: (List<MediaEntry>) -> Unit,
) {
    val visibleItems = remember(tab, songs, videos, query) {
        val source = if (tab == LibraryTab.Videos) videos else songs
        val filtered = if (query.isBlank()) source else source.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
        if (tab == LibraryTab.Albums) filtered.distinctBy(MediaEntry::album) else filtered
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val selection = selectedIds.isNotEmpty()
    val lazyListState = rememberLazyListState()

    when {
        tab == LibraryTab.Playlists -> PlaylistLanding(modifier)
        !hasPermission -> EmptyLibrary(
            title = tx("Your sound, right here"),
            message = tx("PulsePlay only reads media stored on this device."),
            button = tx("Browse local media"),
            errorMessage = errorMessage,
            onAction = onRequestPermission,
            icon = Icons.Rounded.LibraryMusic,
            modifier = modifier,
        )
        visibleItems.isEmpty() -> EmptyLibrary(
            title = if (query.isBlank()) tx("Your library is taking shape") else tx("No local matches"),
            message = if (query.isBlank()) {
                tx("Add audio or video to this device and it will appear here.")
            } else {
                tx("Try another title, artist, or album.")
            },
            button = null,
            errorMessage = errorMessage,
            onAction = null,
            icon = if (tab == LibraryTab.Videos) Icons.Rounded.VideoLibrary else Icons.Rounded.LibraryMusic,
            modifier = modifier,
        )
        else -> Column(modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (selection) "${selectedIds.size} ${tx("selected")}" else "${visibleItems.size} ${tx(tab.label).lowercase()}",
                    color = TextMuted,
                    fontSize = 13.sp,
                )
                if (selection) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            onAddToPlaylist(visibleItems.filter { it.id in selectedIds })
                            selectedIds = emptySet()
                        },
                    ) {
                        Text(tx(if (targetPlaylistId == null) "Add to playlist" else "Add tracks"), color = Mint)
                    }
                    Spacer(Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { selectedIds = emptySet() }) {
                        Text(tx("Clear"), color = Mint)
                    }
                    androidx.compose.material3.TextButton(
                        onClick = {
                            onPlay(
                                visibleItems.filter { it.id in selectedIds },
                                0,
                            )
                            selectedIds = emptySet()
                        },
                    ) {
                        Text(tx("Play"), color = Mint)
                    }
                }
            }
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.weight(1f).pointerInput(visibleItems) {
                    var lastSelectedId: Long? = null
                    fun selectAt(y: Float) {
                        val itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                            val itemTop = item.offset
                            y.toInt() >= itemTop && y.toInt() < itemTop + item.size
                        }
                        val entry = itemInfo?.index?.let(visibleItems::getOrNull)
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 2.dp,
                    bottom = 14.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                itemsIndexed(visibleItems, key = { _, entry -> "${tab.name}:${entry.id}" }) { index, entry ->
                    MediaRow(
                        entry = entry,
                        selected = entry.id in selectedIds,
                        onClick = {
                            if (selection || targetPlaylistId != null) {
                                selectedIds = selectedIds.toggle(entry.id)
                            } else if (tab == LibraryTab.Videos) {
                                onVideo(entry)
                            } else {
                                onPlay(visibleItems, index)
                            }
                        },
                        onLongClick = { selectedIds = selectedIds + entry.id },
                    )
                }
            }
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> =
    if (id in this) this - id else this + id

@Composable
private fun EmptyLibrary(
    title: String,
    message: String,
    button: String?,
    errorMessage: String?,
    onAction: (() -> Unit)?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(Surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(23.dp))
            Text(title, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                errorMessage ?: message,
                color = if (errorMessage == null) TextMuted else Color(0xFFFF9D8F),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (button != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                Button(onClick = onAction) { Text(button) }
            }
        }
    }
}

@Composable
private fun PlaylistLanding(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 12.dp)
                .height(104.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(Surface)
                .combinedClickable(onClick = {}),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = Mint)
            Spacer(Modifier.size(10.dp))
            Text(tx("Create a playlist"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
        }
        Text(tx("YOUR COLLECTION"), color = TextMuted, fontSize = 11.sp, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(10.dp))
        Text(tx("Playlists you make stay on this device."), color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun MediaRow(
    entry: MediaEntry,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Elevated else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.isVideo) {
            Artwork(entry, Modifier.size(width = 91.dp, height = 60.dp))
        } else {
            Box(Modifier.size(58.dp)) {
                Artwork(entry, Modifier.fillMaxSize())
                if (selected) {
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Ink.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Mint)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(
                entry.title.ifBlank { tx("Untitled media") },
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                listOf(entry.artist.ifBlank { if (entry.isVideo) tx("On this device") else "" }, entry.durationLabel)
                    .filter(String::isNotBlank).joinToString(" · "),
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Mint)
        } else if (!entry.isVideo) {
            Icon(Icons.Rounded.MusicNote, contentDescription = "Audio track", tint = TextMuted, modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.Rounded.Album, contentDescription = "Video", tint = TextMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun BrandMark() {
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(Mint, Color(0xFF6BD9B3)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Ink,
            modifier = Modifier.size(24.dp),
        )
    }
}
