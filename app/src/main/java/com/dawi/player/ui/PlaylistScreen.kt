@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawi.player.data.PlaylistEntity
import com.dawi.player.data.PlaylistCategory
import com.dawi.player.data.PlaylistCoverStyle
import com.dawi.player.data.PlaylistTrackEntity
import com.dawi.player.library.MediaEntry
import com.dawi.player.beam.BeamDiscoveredSender
import com.dawi.player.beam.BeamImportResult
import com.dawi.player.beam.BeamPreview
import com.dawi.player.beam.BeamTransferProgress
import com.dawi.player.beam.DawiBeamClient
import com.dawi.player.beam.DawiBeamDiscovery
import com.dawi.player.beam.DawiBeamErrorCode
import com.dawi.player.beam.DawiBeamException
import com.dawi.player.beam.DawiBeamNetwork
import com.dawi.player.beam.DawiBeamServer
import com.dawi.player.beam.DawiBeamProtocol
import java.util.Locale
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.dawi.player.library.isUnknownSentinel
import com.dawi.player.ui.theme.PulsePalette
import com.dawi.player.ui.theme.PulseTheme
import com.dawi.player.ui.theme.pulsePalette
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    val speed: Float = 1f,
)

data class PlaylistScreenCallbacks(
    val onCreate: (String, PlaylistCategory, PlaylistCoverStyle, Uri?) -> Unit,
    val onUpdatePlaylist: (PlaylistEntity, Boolean) -> Unit,
    val onSetPlaylistCover: (Long, Uri) -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onSpeedChange: (Float) -> Unit,
    val onOpen: (PlaylistEntity) -> Unit,
    val onBack: () -> Unit,
    val onDelete: (PlaylistEntity) -> Unit,
    val onAddSongs: (Long) -> Unit,
    val onPlay: (List<MediaEntry>, Int) -> Unit,
    val onMove: (List<PlaylistTrackEntity>) -> Unit,
    val onPlayNext: (MediaEntry) -> Unit,
    val onAddTrack: (MediaEntry) -> Unit,
    val onRemoveTrack: (PlaylistTrackEntity) -> Unit,
    val onDeleteFromDevice: (MediaEntry) -> Unit,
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
    val onDeleteFromDevice: (PlaylistTrackEntity) -> Unit,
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
    val onUpdatePlaylist = callbacks.onUpdatePlaylist
    val onSetPlaylistCover = callbacks.onSetPlaylistCover
    val onSeekBy = callbacks.onSeekBy
    val onSpeedChange = callbacks.onSpeedChange
    val onOpen = callbacks.onOpen
    val onBack = callbacks.onBack
    val onDelete = callbacks.onDelete
    val onAddSongs = callbacks.onAddSongs
    val onPlay = callbacks.onPlay
    val onMove = callbacks.onMove
    val onPlayNext = callbacks.onPlayNext
    val onAddTrack = callbacks.onAddTrack
    val onRemoveTrack = callbacks.onRemoveTrack
    val onDeleteFromDevice = callbacks.onDeleteFromDevice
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
    val beamScanPrompt = stringResource(R.string.scan_dawi_beam_qr)
    val cameraPermissionMessage = stringResource(R.string.camera_permission_is_needed_to_scan_a_dawi_beam_qr)
    val addTracksBeforeShareMessage = stringResource(R.string.add_tracks_before_sharing_this_playlist)
    val beamStartFailureMessage = stringResource(R.string.could_not_start_dawi_beam)
    val beamReceiveFailureMessage = stringResource(R.string.could_not_receive_this_playlist)
    val beamInvalidAddressMessage = stringResource(R.string.enter_a_valid_beam_ip_port_or_address)
    val beamNotSameLanMessage = stringResource(R.string.beam_not_same_lan)
    val beamInvalidCodeMessage = stringResource(R.string.beam_invalid_code)
    val beamCancelledMessage = stringResource(R.string.transfer_cancelled)
    val beamCancelledKeptMessage = stringResource(R.string.transfer_cancelled_completed_tracks_were_kept)
    fun localizeBeamError(error: Throwable, fallback: String): String = when {
        error is DawiBeamException && error.code == DawiBeamErrorCode.NOT_SAME_LAN -> beamNotSameLanMessage
        error is DawiBeamException && error.code == DawiBeamErrorCode.INVALID_CODE -> beamInvalidCodeMessage
        error is DawiBeamException && error.code == DawiBeamErrorCode.INVALID_ADDRESS -> beamInvalidAddressMessage
        else -> error.message?.takeIf(String::isNotBlank) ?: fallback
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var playlistCategory by remember { mutableStateOf(PlaylistCategory.MUSIC) }
    var coverStyle by remember { mutableStateOf(PlaylistCoverStyle.MUSIC) }
    var createCoverUri by remember { mutableStateOf<Uri?>(null) }
    var editingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf(PlaylistCategory.MUSIC) }
    var editCoverStyle by remember { mutableStateOf(PlaylistCoverStyle.MUSIC) }
    var editClearCustomCover by remember { mutableStateOf(false) }
    var coverTargetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var pendingRemove by remember { mutableStateOf<PlaylistTrackEntity?>(null) }
    var pendingDeviceDelete by remember { mutableStateOf<PlaylistTrackEntity?>(null) }
    var infoTrack by remember { mutableStateOf<PlaylistTrackEntity?>(null) }
    var dragOrder by remember(selectedPlaylist?.id) { mutableStateOf<List<PlaylistTrackEntity>?>(null) }
    var draggingTrackId by remember(selectedPlaylist?.id) { mutableStateOf<Long?>(null) }
    var quranSuggestionVisible by remember(quranSuggestions) { mutableStateOf(quranSuggestions.isNotEmpty()) }
    var selectedQuranIds by remember(quranSuggestions) {
        mutableStateOf<Set<Long>>(quranSuggestions.mapTo(mutableSetOf(), MediaEntry::id))
    }
    var beamServer by remember { mutableStateOf<DawiBeamServer?>(null) }
    var beamSession by remember { mutableStateOf<com.dawi.player.beam.DawiBeamSession?>(null) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var showQrImporting by remember { mutableStateOf(false) }
    var qrCancelling by remember { mutableStateOf(false) }
    var qrReceiveJob by remember { mutableStateOf<Job?>(null) }
    var qrCancelFlag by remember { mutableStateOf<AtomicBoolean?>(null) }
    val beamTransferProgress by DawiBeamClient.transferProgress.collectAsState()
    var senderModeQr by remember(beamSession) { mutableStateOf(true) }
    var receiveError by remember { mutableStateOf<String?>(null) }
    val playlistCoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val targetId = coverTargetPlaylistId
            if (targetId == null) createCoverUri = uri else onSetPlaylistCover(targetId, uri)
        }
    }
    val scanOptions = remember(beamScanPrompt) {
        ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt(beamScanPrompt)
            .setBeepEnabled(false)
            .setOrientationLocked(true)
            .setBarcodeImageEnabled(false)
    }
    fun cancelQrReceive() {
        qrCancelling = true
        qrCancelFlag?.set(true)
        DawiBeamClient.cancelTransfer()
    }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { scanned ->
            val endpoint = DawiBeamProtocol.normalizeManifestAddress(scanned)
            if (endpoint == null) {
                receiveError = beamInvalidAddressMessage
                showQrImporting = false
                return@let
            }
            qrCancelFlag?.set(true)
            qrReceiveJob?.cancel()
            val cancelFlag = AtomicBoolean(false)
            qrCancelFlag = cancelFlag
            qrCancelling = false
            receiveError = null
            showQrImporting = true
            qrReceiveJob = coroutineScope.launch {
                try {
                    val imported = DawiBeamClient.importPlaylist(
                        context = context,
                        manifestUrl = endpoint,
                        fallbackCode = null,
                        localEntries = localSongs,
                        isCancelled = { cancelFlag.get() },
                        onPartialResult = { partial ->
                            if (partial.orderedEntries.isNotEmpty()) {
                                ContextCompat.getMainExecutor(context).execute {
                                    onBeamImported(partial)
                                }
                            }
                        },
                    )
                    if (imported.orderedEntries.isNotEmpty()) {
                        onBeamImported(imported)
                    }
                    if (imported.cancelled) {
                        receiveError = if (imported.orderedEntries.isNotEmpty()) {
                            beamCancelledKeptMessage
                        } else {
                            beamCancelledMessage
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    receiveError = localizeBeamError(error, beamReceiveFailureMessage)
                } finally {
                    qrReceiveJob = null
                    qrCancelFlag = null
                    qrCancelling = false
                    showQrImporting = false
                }
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scanLauncher.launch(scanOptions)
        } else {
            receiveError = cameraPermissionMessage
        }
    }
    val displayedTracks = dragOrder ?: tracks

    DisposableEffect(beamServer) {
        onDispose { beamServer?.stop() }
    }
    DisposableEffect(Unit) {
        onDispose {
            qrCancelFlag?.set(true)
            qrReceiveJob?.cancel()
        }
    }

    fun scanBeamQr() {
        quranSuggestionVisible = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            scanLauncher.launch(scanOptions)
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
                receiveError = localizeBeamError(error, beamStartFailureMessage)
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
            title = { Text(stringResource(R.string.delete_this_playlist)) },
            text = { Text(stringResource(R.string.this_removes_the_playlist_from_this_device_audio_files_stay_where_they_are)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(playlist)
                    pendingDelete = null
                }) { Text(stringResource(R.string.delete), color = Color(0xFFFF9D8F)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    infoTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { infoTrack = null },
            title = { Text(track.title) },
            text = {
                val artist = if (isUnknownSentinel(track.artist)) stringResource(R.string.unknown_artist) else track.artist
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text("$artist\n${stringResource(R.string.duration)}: ${ltrIsolate(com.dawi.player.library.formatClock(track.durationMs))}")
                }
            },
            confirmButton = { TextButton(onClick = { infoTrack = null }) { Text(stringResource(R.string.close)) } },
        )
    }
    beamSession?.let { session ->
        AlertDialog(
            onDismissRequest = {
                beamServer?.stop()
                beamServer = null
                beamSession = null
            },
            title = { Text(stringResource(R.string.dawi_beam)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.surface).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(R.string.qr_code to true, R.string.six_digit_code to false).forEach { (labelRes, isQr) ->
                            val selected = senderModeQr == isQr
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) palette.accent else Color.Transparent)
                                    .clickable { senderModeQr = isQr }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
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
                    if (senderModeQr) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(12.dp),
                        ) {
                            Image(
                                bitmap = session.qrBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.dawi_beam_qr_code),
                                modifier = Modifier.size(220.dp),
                                contentScale = ContentScale.FillBounds,
                                filterQuality = FilterQuality.None,
                            )
                        }
                        Text(stringResource(R.string.scan_this_code_on_the_receiving_device), color = palette.textMuted, fontSize = 12.sp)
                    } else {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.surface).padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (session.deviceName.isNotBlank()) {
                                Text(stringResource(R.string.device_name), color = palette.textMuted, fontSize = 11.sp)
                                Text(
                                    session.deviceName,
                                    color = palette.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(stringResource(R.string.fallback_code), color = palette.textMuted, fontSize = 11.sp)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    session.fallbackCode.chunked(3).joinToString(" "),
                                    color = palette.accent,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 3.sp,
                                )
                            }
                            Text(stringResource(R.string.connect_both_devices_to_the_same_wi_fi_or_hotspot), color = palette.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    beamServer?.stop()
                    beamServer = null
                    beamSession = null
                }) { Text(stringResource(R.string.close)) }
            },
        )
    }
    if (showQrImporting) {
        BeamTransferProgressDialog(
            title = stringResource(R.string.receive_playlist_qr),
            progress = beamTransferProgress,
            cancelling = qrCancelling,
            accentColor = palette.accent,
            palette = palette,
            onCancel = ::cancelQrReceive,
        )
    }
    if (showReceiveDialog) {
        JoinBeamDialog(
            localSongs = localSongs,
            palette = palette,
            onImported = { result ->
                onBeamImported(result)
                showReceiveDialog = false
            },
            onCancelled = { keptCompleted ->
                showReceiveDialog = false
                receiveError = if (keptCompleted) beamCancelledKeptMessage else beamCancelledMessage
            },
            onDismiss = { showReceiveDialog = false },
        )
    }
    if (!showReceiveDialog && !showQrImporting && beamSession == null && receiveError != null) {
        AlertDialog(
            onDismissRequest = { receiveError = null },
            title = { Text(stringResource(R.string.dawi_beam)) },
            text = { Text(receiveError.orEmpty()) },
            confirmButton = { TextButton(onClick = { receiveError = null }) { Text(stringResource(R.string.ok)) } },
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
                        painter = painterResource(com.dawi.player.R.drawable.ic_quran_mushaf),
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(stringResource(R.string.organize_quran_audio))
                }
            },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                ) {
                    Text(stringResource(R.string.choose_local_tracks_to_add_to), color = palette.textMuted, fontSize = 12.sp)
                    quranSuggestions.forEach { entry ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = entry.id in selectedQuranIds,
                                onCheckedChange = { checked ->
                                    selectedQuranIds = if (checked) selectedQuranIds + entry.id else selectedQuranIds - entry.id
                                },
                            )
                            Text(
                                entry.displayTitle(stringResource(R.string.untitled_media)),
                                color = palette.textPrimary,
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
                ) { Text(stringResource(R.string.create_2)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    quranSuggestionVisible = false
                }) { Text(stringResource(R.string.not_now)) }
            },
        )
    }
    pendingRemove?.let { track ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(R.string.remove)) },
            text = { Text(track.title) },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveTrack(track)
                    pendingRemove = null
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { pendingRemove = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    pendingDeviceDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { pendingDeviceDelete = null },
            title = { Text(stringResource(R.string.delete_selected_audio)) },
            text = { Text(stringResource(R.string.dawi_will_ask_android_to_move_these_files_to_recently_deleted)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteFromDevice(localEntry(track, selectedPlaylist?.name.orEmpty()))
                    pendingDeviceDelete = null
                }) { Text(stringResource(R.string.delete), color = Color(0xFFFF8B80)) }
            },
            dismissButton = { TextButton(onClick = { pendingDeviceDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.new_playlist)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.playlist_name)) },
                        singleLine = true,
                    )
                    Text(stringResource(R.string.playlist_category), color = palette.textMuted)
                    PlaylistCategoryOptions(playlistCategory, palette) { selected ->
                        playlistCategory = selected
                        coverStyle = selected.coverStyle()
                    }
                    Text(stringResource(R.string.playlist_cover), color = palette.textMuted)
                    PlaylistCoverStyleOptions(coverStyle, palette) { coverStyle = it; createCoverUri = null }
                    TextButton(onClick = {
                        coverTargetPlaylistId = null
                        playlistCoverPicker.launch(arrayOf("image/*"))
                    }) {
                        Text(stringResource(if (createCoverUri == null) R.string.choose_playlist_photo else R.string.playlist_photo_selected))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreate(name, playlistCategory, coverStyle, createCoverUri)
                        name = ""
                        createCoverUri = null
                        playlistCategory = PlaylistCategory.MUSIC
                        coverStyle = PlaylistCoverStyle.MUSIC
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text(stringResource(R.string.create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    editingPlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            title = { Text(stringResource(R.string.edit_playlist)) },
            text = {
                Column(
                    Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(stringResource(R.string.playlist_name)) },
                        singleLine = true,
                    )
                    Text(stringResource(R.string.playlist_category), color = palette.textMuted)
                    PlaylistCategoryOptions(editCategory, palette) { selected ->
                        editCategory = selected
                        editCoverStyle = selected.coverStyle()
                        editClearCustomCover = true
                    }
                    Text(stringResource(R.string.playlist_cover), color = palette.textMuted)
                    PlaylistCoverStyleOptions(editCoverStyle, palette) {
                        editCoverStyle = it
                        editClearCustomCover = true
                    }
                    TextButton(onClick = {
                        coverTargetPlaylistId = playlist.id
                        editClearCustomCover = false
                        playlistCoverPicker.launch(arrayOf("image/*"))
                    }) { Text(stringResource(R.string.choose_playlist_photo)) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val category = editCategory
                        val style = editCoverStyle
                        onUpdatePlaylist(
                            playlist.copy(name = editName, category = category.key, coverStyle = style.key),
                            editClearCustomCover,
                        )
                        editingPlaylist = null
                    },
                    enabled = editName.isNotBlank(),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { editingPlaylist = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (selectedPlaylist == null) {
        Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.your_collection), color = palette.textMuted, fontSize = 11.sp, letterSpacing = 1.4.sp, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent(),
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onAccent())
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.create_a_playlist), color = palette.onAccent())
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
                        painter = painterResource(com.dawi.player.R.drawable.ic_quran_mushaf),
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(36.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.organize_quran_audio), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text(songCountLabel(quranSuggestions.size), color = palette.textMuted, fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        onCreateQuran(quranSuggestions)
                        quranSuggestionVisible = false
                    }) { Text(stringResource(R.string.create_2), color = palette.accent) }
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
                Text(stringResource(R.string.receive_playlist_qr))
            }
            TextButton(
                onClick = {
                    quranSuggestionVisible = false
                    receiveError = null
                    showReceiveDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.join_with_6_digit_code))
            }
            if (smartPlaylists.isNotEmpty()) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(smartPlaylists.take(5), key = { it.name }) { smart ->
                        Column(
                            Modifier.width(176.dp).clip(RoundedCornerShape(16.dp))
                                .background(palette.surface).combinedClickable(onClick = { onOpenSmart(smart) })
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
                                    when (smart.name) {
                                        "Favorites" -> stringResource(R.string.smart_favorites)
                                        "Recently Played" -> stringResource(R.string.smart_recently_played)
                                        "Recently Added" -> stringResource(R.string.smart_recently_added)
                                        "Most Played" -> stringResource(R.string.smart_most_played)
                                        "Forgotten Gems" -> stringResource(R.string.smart_forgotten_gems)
                                        else -> smart.name
                                    },
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(songCountLabel(smart.tracks.size), color = palette.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
            if (playlists.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.your_playlists_live_on_this_device), color = palette.textMuted)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(palette.surface)
                                .combinedClickable(onClick = { onOpen(playlist) })
                                .padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(62.dp).clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(palette.accent, palette.secondary, palette.elevated))),
                                contentAlignment = Alignment.Center,
                            ) {
                                val preview = previews[playlist.id]
                                val coverPath = playlistCovers[playlist.id]
                                if (coverPath != null) {
                                    val artworkEntry = preview?.copy(customCoverPath = coverPath) ?: MediaEntry(
                                        id = playlist.id,
                                        uri = Uri.EMPTY,
                                        title = playlist.name,
                                        artist = "",
                                        album = playlist.name,
                                        durationMs = 0L,
                                        customCoverPath = coverPath,
                                    )
                                    Artwork(
                                        artworkEntry,
                                        Modifier.fillMaxSize(),
                                        accent = palette.accent,
                                        cornerRadius = 0.dp,
                                    )
                                } else {
                                    PlaylistCoverIcon(playlist.coverStyle, palette.onAccent(), Modifier.size(30.dp))
                                }
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(playlist.name, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                val summary = summaries[playlist.id] ?: PlaylistSummary(0, 0L)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        playlistSummaryLabel(summary.trackCount, summary.totalDurationMs),
                                        color = palette.textMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                                trackPreviews[playlist.id].orEmpty().take(2).forEach { title ->
                                    Text(
                                        title,
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            var menuExpanded by remember(playlist.id) { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more), tint = palette.textMuted)
                                }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.edit_playlist)) },
                                        onClick = {
                                            menuExpanded = false
                                            editingPlaylist = playlist
                                            editName = playlist.name
                                            editCategory = PlaylistCategory.entries.firstOrNull { it.key == playlist.category } ?: PlaylistCategory.MUSIC
                                            editCoverStyle = PlaylistCoverStyle.entries.firstOrNull { it.key == playlist.coverStyle } ?: PlaylistCoverStyle.MUSIC
                                            editClearCustomCover = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.delete_playlist)) },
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_to_playlists), tint = palette.textPrimary)
                }
                Text(stringResource(R.string.back_to_playlists), color = palette.textMuted, modifier = Modifier.weight(1f))
                IconButton(onClick = { startBeamServer(selectedPlaylist, tracks) }) {
                    Icon(Icons.Rounded.QrCode, contentDescription = stringResource(R.string.share_playlist_by_qr), tint = palette.accent)
                }
                IconButton(onClick = { onAddSongs(selectedPlaylist.id) }) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = stringResource(R.string.add_songs), tint = palette.accent)
                }
                IconButton(onClick = {
                    editingPlaylist = selectedPlaylist
                    editName = selectedPlaylist.name
                    editCategory = PlaylistCategory.entries.firstOrNull { it.key == selectedPlaylist.category } ?: PlaylistCategory.MUSIC
                    editCoverStyle = PlaylistCoverStyle.entries.firstOrNull { it.key == selectedPlaylist.coverStyle } ?: PlaylistCoverStyle.MUSIC
                    editClearCustomCover = false
                }) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit_playlist), tint = palette.accent)
                }
            }
            if (PlaylistCategory.hasPodcastConveniences(selectedPlaylist.category)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onSeekBy(-15_000L) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.skip_back_15_seconds), tint = palette.accent)
                    }
                    Text("-15s", color = palette.textPrimary)
                    IconButton(onClick = { onSeekBy(15_000L) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.skip_forward_15_seconds), tint = palette.accent)
                    }
                    var speedMenu by remember(selectedPlaylist.id) { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { speedMenu = true }) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.accent)
                            Text(String.format(Locale.US, "%.2fx", state.speed), color = palette.accent)
                        }
                        DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                            listOf(0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f).forEach { speed ->
                                DropdownMenuItem(
                                    text = { Text(String.format(Locale.US, "%.2fx", speed)) },
                                    onClick = { onSpeedChange(speed); speedMenu = false },
                                )
                            }
                        }
                    }
                }
            }
            PlaylistHero(
                title = selectedPlaylist.name,
                tracks = tracks,
                localSongs = localSongs,
                palette = palette,
                customCoverPath = playlistCovers[selectedPlaylist.id],
                coverStyle = selectedPlaylist.coverStyle,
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
                        Text(stringResource(R.string.a_playlist_with_room_to_grow), color = palette.textMuted)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { onAddSongs(selectedPlaylist.id) }) { Text(stringResource(R.string.add_local_songs)) }
                    }
                }
            } else {
                Text(
                    stringResource(R.string.tracks_drag_to_reorder),
                    color = palette.textMuted,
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
                            palette = palette,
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
                                onDeleteFromDevice = { pendingDeviceDelete = it },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlaylistCategoryOptions(
    selected: PlaylistCategory,
    palette: PulsePalette,
    onSelected: (PlaylistCategory) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PlaylistCategory.entries.forEach { category ->
            FilterChip(
                selected = category == selected,
                onClick = { onSelected(category) },
                label = { Text(stringResource(category.labelResource()), maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.accent.copy(alpha = 0.24f),
                    selectedLabelColor = palette.textPrimary,
                    labelColor = palette.textMuted,
                ),
            )
        }
    }
}

@Composable
internal fun PlaylistCoverStyleOptions(
    selected: PlaylistCoverStyle,
    palette: PulsePalette,
    onSelected: (PlaylistCoverStyle) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        PlaylistCoverStyle.entries.forEach { style ->
            Box(
                Modifier.size(42.dp).clip(CircleShape)
                    .background(if (style == selected) palette.accent.copy(alpha = 0.24f) else palette.elevated)
                    .clickable { onSelected(style) },
                contentAlignment = Alignment.Center,
            ) {
                PlaylistCoverIcon(style.key, if (style == selected) palette.accent else palette.textMuted, Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun PlaylistCoverIcon(
    style: String,
    tint: Color,
    modifier: Modifier,
) {
    if (style == PlaylistCoverStyle.QURAN.key) {
        Icon(painterResource(R.drawable.ic_quran_mushaf), contentDescription = null, tint = tint, modifier = modifier)
    } else {
        val icon = when (style) {
            PlaylistCoverStyle.PODCAST.key -> Icons.Rounded.Headphones
            PlaylistCoverStyle.LECTURE.key, PlaylistCoverStyle.BOOK.key -> Icons.Rounded.MenuBook
            PlaylistCoverStyle.HEART.key -> Icons.Rounded.Favorite
            PlaylistCoverStyle.CRESCENT.key, PlaylistCoverStyle.NIGHT.key -> Icons.Rounded.Nightlight
            PlaylistCoverStyle.WAVEFORM.key -> Icons.Rounded.Waves
            PlaylistCoverStyle.FIRE.key -> Icons.Rounded.LocalFireDepartment
            PlaylistCoverStyle.CAR.key -> Icons.Rounded.DirectionsCar
            PlaylistCoverStyle.STAR.key -> Icons.Rounded.Star
            PlaylistCoverStyle.MICROPHONE.key -> Icons.Rounded.Mic
            else -> Icons.Rounded.MusicNote
        }
        Icon(icon, contentDescription = null, tint = tint, modifier = modifier)
    }
}

internal fun PlaylistCategory.labelResource(): Int = when (this) {
    PlaylistCategory.MUSIC -> R.string.music
    PlaylistCategory.QURAN -> R.string.quran
    PlaylistCategory.PODCAST -> R.string.podcasts
    PlaylistCategory.LECTURE -> R.string.playlist_category_lecture
}

internal fun PlaylistCategory.coverStyle(): PlaylistCoverStyle = when (this) {
    PlaylistCategory.MUSIC -> PlaylistCoverStyle.MUSIC
    PlaylistCategory.QURAN -> PlaylistCoverStyle.QURAN
    PlaylistCategory.PODCAST -> PlaylistCoverStyle.PODCAST
    PlaylistCategory.LECTURE -> PlaylistCoverStyle.LECTURE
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
    coverStyle: String,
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
            .background(Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.26f), palette.surface, palette.secondary.copy(alpha = 0.14f))))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(138.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(palette.accent, palette.secondary))),
        ) {
            if (!customCoverPath.isNullOrBlank() && uniqueTracks.isNotEmpty()) {
                Artwork(
                    uniqueTracks.first().copy(customCoverPath = customCoverPath),
                    Modifier.fillMaxSize(),
                    accent = palette.accent,
                    cornerRadius = 0.dp,
                )
            } else {
                PlaylistCoverIcon(coverStyle, palette.onAccent(), Modifier.fillMaxSize(0.42f).align(Alignment.Center))
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)))))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    playlistSummaryLabel(tracks.size, totalDuration),
                    color = palette.textMuted,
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
                    Text(stringResource(R.string.play), fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { onShuffle(queue) },
                    enabled = queue.isNotEmpty(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.elevated, contentColor = palette.textPrimary),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(3.dp))
                    Text(stringResource(R.string.shuffle), fontSize = 12.sp)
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
    palette: PulsePalette,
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
    val onDeleteFromDevice = callbacks.onDeleteFromDevice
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
            color = if (state.isDragging) accent else palette.textMuted,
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
            Text(entry.displayTitle(stringResource(R.string.untitled_media)), color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr))
            Text(entry.displayArtist(stringResource(R.string.unknown_artist)), color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr))
        }
        Box {
            androidx.compose.material3.IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more), tint = palette.textMuted)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.play_next)) },
                    onClick = { menuExpanded = false; onPlayNext(entry) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_to_playlist)) },
                    onClick = { menuExpanded = false; onAddTrack(entry) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.remove)) },
                    onClick = { menuExpanded = false; onRemove(track) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_from_device)) },
                    onClick = { menuExpanded = false; onDeleteFromDevice(track) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.track_info)) },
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
        title = { Text(stringResource(R.string.add_to_playlist)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (playlists.isEmpty()) {
                    Text(stringResource(R.string.create_a_playlist_to_keep_selected_tracks_together))
                }
                playlists.forEach { playlist ->
                    TextButton(onClick = { onChoose(playlist) }, modifier = Modifier.fillMaxWidth()) {
                        Text(playlist.name, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCreate) { Text(stringResource(R.string.new_playlist)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private sealed interface JoinBeamStep {
    data object SelectSender : JoinBeamStep
    data class EnterCode(val sender: BeamDiscoveredSender) : JoinBeamStep
    data class Preview(val sender: BeamDiscoveredSender, val preview: BeamPreview) : JoinBeamStep
    data class Transferring(val progress: BeamTransferProgress) : JoinBeamStep
}

@Composable
private fun JoinBeamDialog(
    localSongs: List<MediaEntry>,
    palette: PulsePalette,
    onImported: (BeamImportResult) -> Unit,
    onCancelled: (keptCompleted: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notSameLanText = stringResource(R.string.beam_not_same_lan)
    val invalidCodeText = stringResource(R.string.beam_invalid_code)
    val invalidAddressText = stringResource(R.string.enter_a_valid_beam_ip_port_or_address)
    val receiveFailureText = stringResource(R.string.could_not_receive_this_playlist)
    fun mapError(error: Throwable): String = when {
        error is DawiBeamException && error.code == DawiBeamErrorCode.NOT_SAME_LAN -> notSameLanText
        error is DawiBeamException && error.code == DawiBeamErrorCode.INVALID_CODE -> invalidCodeText
        error is DawiBeamException && error.code == DawiBeamErrorCode.INVALID_ADDRESS -> invalidAddressText
        else -> error.message?.takeIf(String::isNotBlank) ?: receiveFailureText
    }

    val discovery = remember(context) { DawiBeamDiscovery(context) }
    val discoveredSenders by discovery.senders.collectAsState()
    var hasLan by remember { mutableStateOf(DawiBeamNetwork.hasActiveLan(context)) }
    var step by remember { mutableStateOf<JoinBeamStep>(JoinBeamStep.SelectSender) }
    var code by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    var transferJob by remember { mutableStateOf<Job?>(null) }
    var transferCancelFlag by remember { mutableStateOf<AtomicBoolean?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(step) {
        if (step is JoinBeamStep.SelectSender) {
            hasLan = DawiBeamNetwork.hasActiveLan(context)
        }
    }

    DisposableEffect(discovery, step is JoinBeamStep.SelectSender) {
        if (step is JoinBeamStep.SelectSender) {
            discovery.start(scope)
        } else {
            discovery.stop()
        }
        onDispose { discovery.stop() }
    }

    DisposableEffect(Unit) {
        onDispose {
            transferCancelFlag?.set(true)
            transferJob?.cancel()
        }
    }

    fun cancelTransfer() {
        cancelling = true
        transferCancelFlag?.set(true)
        DawiBeamClient.cancelTransfer()
    }

    fun submitCode(sender: BeamDiscoveredSender) {
        if (checking || code.length != 6) return
        checking = true
        errorMessage = null
        scope.launch {
            try {
                val preview = DawiBeamClient.previewPlaylist(context, sender.manifestUrl, code, localSongs)
                checking = false
                step = JoinBeamStep.Preview(sender, preview)
            } catch (cancelled: CancellationException) {
                checking = false
                throw cancelled
            } catch (error: Exception) {
                checking = false
                errorMessage = mapError(error)
            }
        }
    }

    fun startTransfer(preview: BeamPreview) {
        transferCancelFlag?.set(true)
        transferJob?.cancel()
        val cancelFlag = AtomicBoolean(false)
        transferCancelFlag = cancelFlag
        cancelling = false
        errorMessage = null
        val initialProgress = BeamTransferProgress(
            currentIndex = 0,
            totalTracks = preview.missingCount,
            currentFileName = "",
            fraction = 0f,
            bytesTransferred = 0L,
            totalBytes = preview.missingBytes.takeIf { it > 0L },
        )
        step = JoinBeamStep.Transferring(initialProgress)
        transferJob = scope.launch {
            try {
                val result = DawiBeamClient.transferPreview(
                    context = context,
                    preview = preview,
                    localEntries = localSongs,
                    isCancelled = { cancelFlag.get() },
                    onProgress = { progress ->
                        step = JoinBeamStep.Transferring(progress)
                    },
                    onPartialResult = { partial ->
                        if (partial.orderedEntries.isNotEmpty()) {
                            ContextCompat.getMainExecutor(context).execute {
                                onImported(partial)
                            }
                        }
                    },
                )
                transferJob = null
                transferCancelFlag = null
                cancelling = false
                if (result.cancelled) {
                    val hasCompleted = result.orderedEntries.isNotEmpty()
                    if (hasCompleted) onImported(result)
                    onCancelled(hasCompleted)
                } else {
                    onImported(result)
                }
            } catch (cancelled: CancellationException) {
                transferJob = null
                transferCancelFlag = null
                cancelling = false
                throw cancelled
            } catch (error: Exception) {
                transferJob = null
                transferCancelFlag = null
                cancelling = false
                errorMessage = mapError(error)
                step = JoinBeamStep.SelectSender
            }
        }
    }

    when (val current = step) {
        is JoinBeamStep.SelectSender -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.join_with_6_digit_code)) },
                text = {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (hasLan) stringResource(R.string.connect_both_devices_to_the_same_wi_fi_or_hotspot) else notSameLanText,
                            color = if (hasLan) palette.textMuted else Color(0xFFFF9D8F),
                            fontSize = 12.sp,
                        )
                        if (errorMessage != null) {
                            Text(errorMessage!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
                        }
                        if (hasLan) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent,
                                )
                                Text(stringResource(R.string.looking_for_nearby_devices), color = palette.textMuted, fontSize = 12.sp)
                            }
                        }
                        if (discoveredSenders.isEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.surface).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(stringResource(R.string.no_nearby_senders_found_yet), color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(stringResource(R.string.open_share_playlist_by_qr_on_the_other_device), color = palette.textMuted, fontSize = 11.sp)
                            }
                        } else {
                            Column(
                                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                discoveredSenders.forEach { sender ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.surface)
                                            .clickable {
                                                code = ""
                                                errorMessage = null
                                                step = JoinBeamStep.EnterCode(sender)
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Devices,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                sender.deviceName,
                                                color = palette.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val trackCountText = if (sender.trackCount > 0) trackCountLabel(sender.trackCount) else null
                                            val subtitle = buildString {
                                                if (sender.playlistName.isNotBlank()) append(sender.playlistName)
                                                if (trackCountText != null) {
                                                    if (isNotEmpty()) append(" · ")
                                                    append(trackCountText)
                                                }
                                            }
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    subtitle,
                                                    color = palette.textMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
            )
        }
        is JoinBeamStep.EnterCode -> {
            AlertDialog(
                onDismissRequest = { if (!checking) onDismiss() },
                title = { Text(current.sender.deviceName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (current.sender.playlistName.isNotBlank()) {
                            Text(current.sender.playlistName, color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(stringResource(R.string.enter_the_6_digit_code_shown_on_the_sender), color = palette.textMuted, fontSize = 12.sp)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it.filter(Char::isDigit).take(6) },
                                label = { Text(stringResource(R.string.fallback_code)) },
                                singleLine = true,
                                enabled = !checking,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (errorMessage != null) {
                            Text(errorMessage!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { submitCode(current.sender) },
                        enabled = !checking && code.length == 6,
                    ) {
                        Text(stringResource(if (checking) R.string.checking else R.string.continue_action))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            step = JoinBeamStep.SelectSender
                        },
                        enabled = !checking,
                    ) { Text(stringResource(R.string.back)) }
                },
            )
        }
        is JoinBeamStep.Preview -> {
            val preview = current.preview
            val missingBytesLabel = formatBeamBytes(preview.missingBytes)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(preview.manifest.playlistName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surface).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(preview.matchedCount.toString(), color = Color(0xFF7BE0AD), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.already_on_device), color = palette.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surface).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(preview.missingCount.toString(), color = palette.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (preview.missingCount > 0 && missingBytesLabel != null) {
                                        "${stringResource(R.string.to_transfer)} ($missingBytesLabel)"
                                    } else {
                                        stringResource(R.string.to_transfer)
                                    },
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (preview.missingCount == 0) {
                            Text(stringResource(R.string.no_tracks_need_to_be_downloaded), color = palette.textMuted, fontSize = 12.sp)
                        }
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            preview.matches.forEach { match ->
                                val isMatched = match.localMediaId != null
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface).padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isMatched) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = if (isMatched) Color(0xFF7BE0AD) else palette.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            match.remote.title,
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (isMatched) stringResource(R.string.on_device) else stringResource(R.string.will_transfer),
                                            color = palette.textMuted,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { startTransfer(preview) }) {
                        Text(stringResource(if (preview.missingCount == 0) R.string.import_action else R.string.transfer))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        errorMessage = null
                        step = JoinBeamStep.SelectSender
                    }) { Text(stringResource(R.string.back)) }
                },
            )
        }
        is JoinBeamStep.Transferring -> {
            BeamTransferProgressDialog(
                title = stringResource(R.string.transferring),
                progress = current.progress,
                cancelling = cancelling,
                accentColor = palette.accent,
                palette = palette,
                onCancel = ::cancelTransfer,
            )
        }
    }
}

@Composable
private fun BeamTransferProgressDialog(
    title: String,
    progress: BeamTransferProgress?,
    cancelling: Boolean,
    accentColor: Color,
    palette: PulsePalette,
    onCancel: () -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val trackWord = stringResource(R.string.track)
    val receivingText = stringResource(R.string.receiving)
    val cancellingText = stringResource(R.string.cancelling)
    AlertDialog(
        onDismissRequest = { if (!cancelling) onCancel() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cancelling) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = accentColor,
                    )
                    Text(cancellingText, color = palette.textMuted, fontSize = 12.sp)
                } else if (progress != null && progress.totalTracks > 0) {
                    LinearProgressIndicator(
                        progress = { progress.fraction.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = accentColor,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val counterText = if (rtl) {
                            "$trackWord ${ltrIsolate("${progress.currentIndex} / ${progress.totalTracks}")}"
                        } else {
                            "$trackWord ${progress.currentIndex} / ${progress.totalTracks}"
                        }
                        Text(counterText, color = palette.textMuted, fontSize = 12.sp)
                        val bytesLabel = formatBeamTransferBytes(progress.bytesTransferred, progress.totalBytes)
                        if (bytesLabel != null) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(bytesLabel, color = palette.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                    val subtitle = progress.currentFileName.ifBlank { receivingText }
                    Text(
                        subtitle,
                        color = if (progress.currentFileName.isNotBlank()) palette.textPrimary else palette.textMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(
                            textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr,
                        ),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = accentColor,
                    )
                    Text(receivingText, color = palette.textMuted, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onCancel,
                enabled = !cancelling,
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun formatBeamTransferBytes(transferred: Long, total: Long?): String? {
    if (transferred <= 0L && (total == null || total <= 0L)) return null
    val transferredText = formatBeamBytes(transferred) ?: "0 KB"
    val totalText = total?.let(::formatBeamBytes)
    return if (totalText != null) "$transferredText / $totalText" else transferredText
}

private fun formatBeamBytes(bytes: Long): String? {
    if (bytes <= 0L) return null
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    return String.format(Locale.US, "%.1f MB", kb / 1024.0)
}
