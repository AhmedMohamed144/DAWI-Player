@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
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
import com.pulseplay.beam.BeamImportResult
import com.pulseplay.beam.DawiBeamClient
import com.pulseplay.beam.DawiBeamServer
import com.pulseplay.beam.DawiBeamProtocol
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.pulseplay.library.isUnknownSentinel
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    val localSongs: List<MediaEntry> = emptyList(),
    val playlistCovers: Map<Long, String> = emptyMap(),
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
    val onBeamImported: (BeamImportResult) -> Unit,
)

private data class PlaylistTrackRowState(
    val track: PlaylistTrackEntity,
    val entry: MediaEntry,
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
    val playlistCovers = state.playlistCovers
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
    val onBeamImported = callbacks.onBeamImported
    val localSongs = state.localSongs
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    fun localEntry(track: PlaylistTrackEntity, album: String): MediaEntry =
        localSongs.firstOrNull { it.id == track.mediaId } ?: MediaEntry(
            id = track.mediaId,
            uri = Uri.parse(track.uri),
            title = track.title,
            artist = track.artist,
            album = album,
            durationMs = track.durationMs,
        )
    val beamScanPrompt = tx("Scan DAWI Beam QR")
    val cameraPermissionMessage = tx("Camera permission is needed to scan a DAWI Beam QR.")
    val addTracksBeforeShareMessage = tx("Add tracks before sharing this playlist.")
    val beamStartFailureMessage = tx("Could not start DAWI Beam.")
    val beamReceiveFailureMessage = tx("Could not receive this playlist.")
    val beamInvalidAddressMessage = tx("Enter a valid Beam IP:Port or address.")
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
    var beamServer by remember { mutableStateOf<DawiBeamServer?>(null) }
    var beamSession by remember { mutableStateOf<com.pulseplay.beam.DawiBeamSession?>(null) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var showQrImporting by remember { mutableStateOf(false) }
    var senderModeQr by remember(beamSession) { mutableStateOf(true) }
    var receiveAddress by remember { mutableStateOf("") }
    var receiveCode by remember { mutableStateOf("") }
    var receiveBusy by remember { mutableStateOf(false) }
    var receiveError by remember { mutableStateOf<String?>(null) }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { scanned ->
            val endpoint = DawiBeamProtocol.normalizeManifestAddress(scanned)
            if (endpoint == null) {
                receiveError = beamInvalidAddressMessage
                showQrImporting = false
                return@let
            }
            receiveBusy = true
            receiveError = null
            showQrImporting = true
            coroutineScope.launch {
                try {
                    val imported = DawiBeamClient.importPlaylist(context, endpoint, null, localSongs)
                    onBeamImported(imported)
                    showQrImporting = false
                    receiveBusy = false
                } catch (error: Exception) {
                    receiveBusy = false
                    showQrImporting = false
                    receiveError = error.message ?: beamReceiveFailureMessage
                }
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scanLauncher.launch(
                ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(beamScanPrompt)
                    .setBeepEnabled(false)
                    .setOrientationLocked(false),
            )
        } else {
            receiveError = cameraPermissionMessage
        }
    }
    val displayedTracks = dragOrder ?: tracks

    DisposableEffect(beamServer) {
        onDispose { beamServer?.stop() }
    }

    fun scanBeamQr() {
        quranSuggestionVisible = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            scanLauncher.launch(
                ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(beamScanPrompt)
                    .setBeepEnabled(false)
                    .setOrientationLocked(false),
            )
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startBeamServer(playlist: PlaylistEntity, playlistTracks: List<PlaylistTrackEntity>) {
        val entries = playlistTracks.map { track ->
            MediaEntry(
                id = track.mediaId,
                uri = Uri.parse(track.uri),
                title = track.title,
                artist = track.artist,
                album = playlist.name,
                durationMs = track.durationMs,
            )
        }
        if (entries.isEmpty()) {
            receiveError = addTracksBeforeShareMessage
            return
        }
        coroutineScope.launch {
            try {
                beamServer?.stop()
                val coverBytes = withContext(Dispatchers.IO) {
                    buildBeamPlaylistCover(context, playlistCovers[playlist.id], playlistTracks, localSongs)
                }
                val server = DawiBeamServer(context, playlist.name, entries, coverBytes)
                beamServer = server
                beamSession = server.start(coroutineScope)
            } catch (error: Exception) {
                beamServer?.stop()
                beamServer = null
                receiveError = error.message ?: beamStartFailureMessage
            }
        }
    }

    fun importBeamPlaylist() {
        if (receiveBusy) return
        val endpoint = DawiBeamProtocol.normalizeManifestAddress(receiveAddress)
        if (endpoint == null) {
            receiveError = beamInvalidAddressMessage
            return
        }
        receiveBusy = true
        receiveError = null
        coroutineScope.launch {
            try {
                val result = DawiBeamClient.importPlaylist(context, endpoint, receiveCode.trim(), localSongs)
                onBeamImported(result)
                showReceiveDialog = false
                receiveBusy = false
            } catch (error: Exception) {
                receiveBusy = false
                receiveError = error.message ?: beamReceiveFailureMessage
            }
        }
    }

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
            },
            confirmButton = { TextButton(onClick = { infoTrack = null }) { Text(tx("Close")) } },
        )
    }
    beamSession?.let { session ->
        val hostEndpoint = remember(session.manifestUrl) {
            runCatching {
                val uri = java.net.URI(session.manifestUrl)
                "${uri.host}:${uri.port}"
            }.getOrDefault(session.manifestUrl)
        }
        AlertDialog(
            onDismissRequest = {
                beamServer?.stop()
                beamServer = null
                beamSession = null
            },
            title = { Text(tx("DAWI Beam")) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("QR Code" to true, "6-digit code" to false).forEach { (label, isQr) ->
                            val selected = senderModeQr == isQr
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) palette.accent else Color.Transparent)
                                    .clickable { senderModeQr = isQr }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    tx(label),
                                    color = if (selected) palette.onAccent() else TextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                    if (senderModeQr) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(12.dp),
                        ) {
                            Image(
                                bitmap = session.qrBitmap.asImageBitmap(),
                                contentDescription = tx("DAWI Beam QR code"),
                                modifier = Modifier.size(220.dp),
                                contentScale = ContentScale.FillBounds,
                                filterQuality = FilterQuality.None,
                            )
                        }
                        Text(tx("Scan this code on the receiving device."), color = TextMuted, fontSize = 12.sp)
                    } else {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface).padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(tx("Beam address"), color = TextMuted, fontSize = 11.sp)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(hostEndpoint, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(tx("Fallback code"), color = TextMuted, fontSize = 11.sp)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    session.fallbackCode.chunked(3).joinToString(" "),
                                    color = palette.accent,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 3.sp,
                                )
                            }
                            Text(tx("Connect both devices to the same Wi-Fi or hotspot."), color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    beamServer?.stop()
                    beamServer = null
                    beamSession = null
                }) { Text(tx("Close")) }
            },
        )
    }
    if (showQrImporting) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(tx("Receive Playlist (QR)")) },
            text = { Text(tx("Receiving…"), color = TextMuted) },
            confirmButton = {},
        )
    }
    if (showReceiveDialog) {
        AlertDialog(
            onDismissRequest = { if (!receiveBusy) showReceiveDialog = false },
            title = { Text(tx("Join with 6-digit code")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tx("Connect both devices to the same Wi-Fi or hotspot."), color = TextMuted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = receiveAddress,
                        onValueChange = { receiveAddress = it },
                        label = { Text(tx("Beam address")) },
                        singleLine = true,
                        enabled = !receiveBusy,
                        placeholder = { Text(tx("IP address or IP:Port")) },
                    )
                    OutlinedTextField(
                        value = receiveCode,
                        onValueChange = { receiveCode = it.filter(Char::isDigit).take(6) },
                        label = { Text(tx("Fallback code")) },
                        singleLine = true,
                        enabled = !receiveBusy,
                    )
                    if (receiveError != null) {
                        Text(receiveError!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = ::importBeamPlaylist,
                    enabled = !receiveBusy && receiveAddress.isNotBlank() && receiveCode.length == 6,
                ) {
                    Text(tx(if (receiveBusy) "Receiving…" else "Receive"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReceiveDialog = false }, enabled = !receiveBusy) {
                    Text(tx("Cancel"))
                }
            },
        )
    }
    if (!showReceiveDialog && !showQrImporting && beamSession == null && receiveError != null) {
        AlertDialog(
            onDismissRequest = { receiveError = null },
            title = { Text(tx("DAWI Beam")) },
            text = { Text(receiveError.orEmpty()) },
            confirmButton = { TextButton(onClick = { receiveError = null }) { Text(tx("OK")) } },
        )
    }
    if (selectedPlaylist == null && quranSuggestionVisible && quranSuggestions.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                quranSuggestionVisible = false
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(
                        painter = painterResource(com.pulseplay.R.drawable.ic_quran_mushaf),
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(tx("Organize Quran audio?"))
                }
            },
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
                }) { Text(tx("Not now")) }
            },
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
            if (quranSuggestions.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp))
                        .background(palette.accent.copy(alpha = 0.10f)).clickable {
                            selectedQuranIds = quranSuggestions.mapTo(mutableSetOf(), MediaEntry::id)
                            quranSuggestionVisible = true
                        }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(com.pulseplay.R.drawable.ic_quran_mushaf),
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(36.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(tx("Organize Quran audio?"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(songCountLabel(quranSuggestions.size), color = TextMuted, fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        onCreateQuran(quranSuggestions)
                        quranSuggestionVisible = false
                    }) { Text(tx("Create قرآنيات"), color = palette.accent) }
                }
            }
            if (errorMessage != null) {
                Text(errorMessage, color = Color(0xFFFF9D8F), modifier = Modifier.padding(vertical = 8.dp))
            }
            OutlinedButton(
                onClick = ::scanBeamQr,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            ) {
                Icon(Icons.Rounded.QrCode, contentDescription = null)
                Spacer(Modifier.size(7.dp))
                Text(tx("Receive Playlist (QR)"))
            }
            TextButton(
                onClick = {
                    quranSuggestionVisible = false
                    receiveAddress = ""
                    receiveCode = ""
                    receiveError = null
                    showReceiveDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tx("Join with 6-digit code"))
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
                                    Artwork(
                                        preview.copy(customCoverPath = playlistCovers[playlist.id] ?: preview.customCoverPath),
                                        Modifier.fillMaxSize(),
                                        accent = palette.accent,
                                        cornerRadius = 0.dp,
                                    )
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
                IconButton(onClick = { startBeamServer(selectedPlaylist, tracks) }) {
                    Icon(Icons.Rounded.QrCode, contentDescription = tx("Share playlist by QR"), tint = palette.accent)
                }
                IconButton(onClick = { onAddSongs(selectedPlaylist.id) }) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = tx("Add songs"), tint = palette.accent)
                }
            }
            PlaylistHero(
                title = selectedPlaylist.name,
                tracks = tracks,
                localSongs = localSongs,
                palette = palette,
                customCoverPath = playlistCovers[selectedPlaylist.id],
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
                                entry = localEntry(track, selectedPlaylist.name),
                                index = index,
                                accent = palette.accent,
                                isDragging = draggingTrackId == track.mediaId,
                                dragActive = draggingTrackId != null,
                            ),
                            callbacks = PlaylistTrackRowCallbacks(
                                onClick = {
                                    val queue = displayedTracks.map { localEntry(it, selectedPlaylist.name) }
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

private fun buildBeamPlaylistCover(
    context: android.content.Context,
    customPath: String?,
    tracks: List<PlaylistTrackEntity>,
    localSongs: List<MediaEntry>,
): ByteArray? {
    customPath?.let { path ->
        val file = java.io.File(path)
        if (file.isFile && file.length() <= 8L * 1024L * 1024L) return file.readBytes()
    }
    val covers = tracks.take(4).mapNotNull { track ->
        val local = localSongs.firstOrNull { it.id == track.mediaId }
        val custom = listOfNotNull(local?.customCoverPath, local?.albumCoverPath)
            .firstNotNullOfOrNull { path -> BitmapFactory.decodeFile(path)?.let(::boundCover) }
        if (custom != null) return@mapNotNull custom
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(track.uri))
            retriever.embeddedPicture?.let(::decodeCoverBytes)
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: SecurityException) {
            null
        } finally {
            retriever.release()
        }
    }
    if (covers.isEmpty()) return null
    val output = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    covers.forEachIndexed { index, bitmap ->
        val cell = 256
        val left = (index % 2) * cell
        val top = (index / 2) * cell
        val side = minOf(bitmap.width, bitmap.height)
        val source = Rect(
            (bitmap.width - side) / 2,
            (bitmap.height - side) / 2,
            (bitmap.width + side) / 2,
            (bitmap.height + side) / 2,
        )
        canvas.drawBitmap(bitmap, source, android.graphics.Rect(left, top, left + cell, top + cell), paint)
    }
    return try {
        java.io.ByteArrayOutputStream().use { outputStream ->
            output.compress(Bitmap.CompressFormat.JPEG, 88, outputStream)
            outputStream.toByteArray()
        }
    } finally {
        covers.forEach(Bitmap::recycle)
        output.recycle()
    }.takeIf { it.size <= 8 * 1024 * 1024 }
}

private fun decodeCoverBytes(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun boundCover(bitmap: Bitmap): Bitmap {
    val scale = minOf(1f, 512f / bitmap.width, 512f / bitmap.height)
    if (scale >= 1f) return bitmap
    val resized = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
    if (resized !== bitmap) bitmap.recycle()
    return resized
}

@Composable
private fun PlaylistHero(
    title: String,
    tracks: List<PlaylistTrackEntity>,
    localSongs: List<MediaEntry>,
    palette: PulsePalette,
    customCoverPath: String?,
    onPlay: (List<MediaEntry>) -> Unit,
    onShuffle: (List<MediaEntry>) -> Unit,
) {
    val queue = remember(tracks, localSongs) {
        tracks.map { track ->
            localSongs.firstOrNull { it.id == track.mediaId } ?: MediaEntry(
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
            } else if (!customCoverPath.isNullOrBlank()) {
                Artwork(
                    uniqueTracks.first().copy(customCoverPath = customCoverPath),
                    Modifier.fillMaxSize(),
                    accent = palette.accent,
                    cornerRadius = 0.dp,
                )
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
    val entry = state.entry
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
