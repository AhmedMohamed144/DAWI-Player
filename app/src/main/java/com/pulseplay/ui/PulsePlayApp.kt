@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.pulseplay.library.LocalMediaRepository
import com.pulseplay.library.MediaEntry
import com.pulseplay.data.PlaylistEntity
import com.pulseplay.data.PlaylistRepository
import com.pulseplay.data.PlaylistTrackEntity
import com.pulseplay.data.PulsePlayDatabase
import com.pulseplay.playback.LyricLine
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.PlaybackService
import com.pulseplay.playback.PlaybackAudioSession
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PulsePlayApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) {
        context.getSharedPreferences("pulseplay_settings", android.content.Context.MODE_PRIVATE)
    }
    var selectedTab by remember { mutableStateOf(LibraryTab.Songs) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var fullPlayer by remember { mutableStateOf(false) }
    var currentVideo by remember { mutableStateOf<MediaEntry?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistError by remember { mutableStateOf<String?>(null) }
    var amoledTheme by remember { mutableStateOf(preferences.getBoolean("amoled", false)) }
    var arabicLanguage by remember { mutableStateOf(preferences.getBoolean("arabic", false)) }
    var addTargetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var openPlaylistId by remember { mutableStateOf<Long?>(null) }
    var playlistTracks by remember { mutableStateOf<List<PlaylistTrackEntity>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var songs by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var videos by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var currentEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var activeQueue by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var libraryError by remember { mutableStateOf<String?>(null) }
    var controllerError by remember { mutableStateOf<String?>(null) }
    val playlistRepository = remember(context) {
        PlaylistRepository(PulsePlayDatabase.get(context))
    }
    val playlists by playlistRepository.observePlaylists().collectAsState(initial = emptyList())
    val audioSessionId by PlaybackAudioSession.sessionId.collectAsState()

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val videoPermission = remember {
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val selectedVideoPermission = remember {
        if (Build.VERSION.SDK_INT >= 34) Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED else null
    }
    var hasAudioPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var hasVideoPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED ||
                selectedVideoPermission?.let {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                } == true,
        )
    }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        hasAudioPermission = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        hasVideoPermission = results[videoPermission] == true ||
            ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED ||
            selectedVideoPermission?.let {
                results[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            } == true
    }
    val lyricsPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val source = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: throw IOException("The selected lyrics file could not be opened.")
                    }
                    val parsed = LrcLyrics.parse(source)
                    if (parsed.isEmpty()) {
                        controllerError = "No timestamped lyrics were found in that .lrc file."
                    } else {
                        lyrics = parsed
                        controllerError = null
                    }
                } catch (error: IOException) {
                    controllerError = "Could not read the lyrics file: ${error.message ?: "file unavailable"}"
                } catch (error: SecurityException) {
                    controllerError = "PulsePlay could not access the selected lyrics file."
                }
            }
        }
    }

    LaunchedEffect(hasAudioPermission, hasVideoPermission) {
        if (!hasAudioPermission && !hasVideoPermission) return@LaunchedEffect
        libraryError = null
        try {
            val repository = LocalMediaRepository(context.contentResolver)
            if (hasAudioPermission) {
                songs = withContext(Dispatchers.IO) { repository.songs() }
            }
            if (hasVideoPermission) {
                videos = withContext(Dispatchers.IO) { repository.videos() }
            }
        } catch (error: SecurityException) {
            libraryError = "Media access was denied. Review the permission and try again."
        } catch (error: IllegalArgumentException) {
            libraryError = "The device media library could not be read: ${error.message ?: "invalid media query"}"
        } catch (error: IllegalStateException) {
            libraryError = "The device media library could not be read: ${error.message ?: "media provider unavailable"}"
        }
    }
    LaunchedEffect(openPlaylistId) {
        val playlistId = openPlaylistId
        if (playlistId == null) {
            playlistTracks = emptyList()
        } else {
            playlistRepository.observeTracks(playlistId).collect { playlistTracks = it }
        }
    }

    val sessionToken = remember(context) {
        SessionToken(context, ComponentName(context, PlaybackService::class.java))
    }
    val controllerFuture = remember(sessionToken) {
        MediaController.Builder(context, sessionToken).buildAsync()
    }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(controllerFuture) {
        controllerFuture.addListener(
            {
                try {
                    controller = controllerFuture.get()
                    controllerError = null
                } catch (error: Exception) {
                    controllerError = "Playback could not start: ${error.message ?: "Media3 session unavailable"}"
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            MediaController.releaseFuture(controllerFuture)
        }
    }

    DisposableEffect(controller) {
        val playerListener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentEntry = activeQueue.firstOrNull { it.id.toString() == mediaItem?.mediaId }
                lyrics = emptyList()
            }

            override fun onPlayerError(error: PlaybackException) {
                controllerError = "Playback failed: ${error.message ?: "unsupported or unavailable media"}"
            }
        }
        controller?.addListener(playerListener)
        onDispose { controller?.removeListener(playerListener) }
    }

    LaunchedEffect(controller) {
        while (controller != null) {
            val player = controller
            isPlaying = player?.isPlaying == true
            positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
            durationMs = player?.duration?.takeIf { it > 0L } ?: 0L
            delay(300L)
        }
    }

    fun playQueue(entries: List<MediaEntry>, startIndex: Int) {
        if (entries.isEmpty()) return
        activeQueue = entries
        currentEntry = entries.getOrNull(startIndex)
        val mediaItems = entries.map { entry ->
            MediaItem.Builder()
                .setMediaId(entry.id.toString())
                .setUri(entry.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.title)
                        .setArtist(entry.artist)
                        .build(),
                )
                .build()
        }

        controller?.apply {
            controllerError = null
            setMediaItems(mediaItems, startIndex.coerceIn(mediaItems.indices), 0L)
            prepare()
            play()
        } ?: run {
            controllerError = "The playback service is still connecting. Try again in a moment."
        }
    }

    fun createPlaylist(name: String, entries: List<MediaEntry> = emptyList()) {
        scope.launch {
            try {
                val playlistId = withContext(Dispatchers.IO) {
                    playlistRepository.createPlaylist(name).also { id ->
                        if (entries.isNotEmpty()) playlistRepository.addTracks(id, entries)
                    }
                }
                openPlaylistId = playlistId
                playlistError = null
                pendingPlaylistEntries = emptyList()
            } catch (error: IllegalArgumentException) {
                playlistError = error.message ?: "Enter a playlist name."
            } catch (error: RuntimeException) {
                playlistError = "Could not save this playlist: ${error.message ?: "storage error"}"
            }
        }
    }

    fun addToPlaylist(playlistId: Long, entries: List<MediaEntry>) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { playlistRepository.addTracks(playlistId, entries) }
                playlistError = null
                addTargetPlaylistId = null
                pendingPlaylistEntries = emptyList()
            } catch (error: RuntimeException) {
                playlistError = "Could not add these tracks: ${error.message ?: "storage error"}"
            }
        }
    }

    val permissionGranted = if (selectedTab == LibraryTab.Videos) hasVideoPermission else hasAudioPermission
    BackHandler(enabled = fullPlayer || currentVideo != null) {
        if (currentVideo != null) currentVideo = null else fullPlayer = false
    }

    CompositionLocalProvider(
        LocalArabic provides arabicLanguage,
        LocalLayoutDirection provides if (arabicLanguage) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
    Box(
        Modifier.fillMaxSize()
            .background(if (amoledTheme) Color.Black else Ink)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        if (currentVideo != null) {
            currentVideo?.let { video ->
                VideoPlayerScreen(entry = video, onClose = { currentVideo = null })
            }
        } else Column(Modifier.fillMaxSize()) {
            AnimatedContent(targetState = fullPlayer, label = "library and player") { playerOpen ->
                if (playerOpen) {
                    NowPlayingScreen(
                        entry = currentEntry,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        audioSessionId = audioSessionId,
                        amoledTheme = amoledTheme,
                        lyrics = lyrics,
                        onClose = { fullPlayer = false },
                        onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                        onPrevious = { controller?.seekToPreviousMediaItem() },
                        onNext = { controller?.seekToNextMediaItem() },
                        onSeek = { controller?.seekTo(it) },
                        onLoadLyrics = {
                            lyricsPicker.launch(arrayOf("text/plain", "application/octet-stream"))
                        },
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        LibraryHeader(
                            searchOpen = searchOpen,
                            query = searchQuery,
                            onSearchToggle = {
                                searchOpen = !searchOpen
                                if (!searchOpen) searchQuery = ""
                            },
                            onQueryChange = { searchQuery = it },
                            onSettings = { showSettings = true },
                        )
                        LibraryTabs(selected = selectedTab, onSelect = { selectedTab = it })
                        if (selectedTab == LibraryTab.Playlists) {
                            PlaylistScreen(
                                modifier = Modifier.weight(1f),
                                playlists = playlists,
                                selectedPlaylist = playlists.firstOrNull { it.id == openPlaylistId },
                                tracks = playlistTracks,
                                errorMessage = playlistError,
                                onCreate = { createPlaylist(it) },
                                onOpen = { openPlaylistId = it.id },
                                onBack = { openPlaylistId = null },
                                onDelete = { playlist ->
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                playlistRepository.deletePlaylist(playlist.id)
                                            }
                                            if (openPlaylistId == playlist.id) openPlaylistId = null
                                        } catch (error: RuntimeException) {
                                            playlistError = "Could not delete the playlist: ${error.message ?: "storage error"}"
                                        }
                                    }
                                },
                                onAddSongs = {
                                    addTargetPlaylistId = it
                                    openPlaylistId = null
                                    selectedTab = LibraryTab.Songs
                                },
                                onPlay = ::playQueue,
                                onMove = { reordered ->
                                    playlistTracks = reordered
                                    val playlistId = openPlaylistId
                                    if (playlistId != null) {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    playlistRepository.reorderTracks(
                                                        playlistId,
                                                        reordered.map(PlaylistTrackEntity::mediaId),
                                                    )
                                                }
                                            } catch (error: RuntimeException) {
                                                playlistError = "Could not reorder tracks: ${error.message ?: "storage error"}"
                                            }
                                        }
                                    }
                                },
                            )
                        } else {
                            LibraryScreen(
                                modifier = Modifier.weight(1f),
                                tab = selectedTab,
                                songs = songs,
                                videos = videos,
                                query = searchQuery,
                                hasPermission = permissionGranted,
                                errorMessage = libraryError ?: controllerError,
                                targetPlaylistId = addTargetPlaylistId,
                                onRequestPermission = {
                                    mediaPermissionLauncher.launch(
                                        (listOfNotNull(audioPermission, videoPermission, selectedVideoPermission))
                                            .distinct()
                                            .toTypedArray(),
                                    )
                                },
                                onPlay = ::playQueue,
                                onVideo = {
                                    controller?.pause()
                                    currentVideo = it
                                },
                                onAddToPlaylist = { entries ->
                                    val targetPlaylistId = addTargetPlaylistId
                                    if (targetPlaylistId != null) {
                                        addToPlaylist(targetPlaylistId, entries)
                                    } else {
                                        pendingPlaylistEntries = entries
                                        showPlaylistPicker = true
                                    }
                                },
                            )
                        }
                        MiniPlayer(
                            entry = currentEntry,
                            playing = isPlaying,
                            amoledTheme = amoledTheme,
                            onOpen = { fullPlayer = true },
                            onPlayPause = {
                                controller?.let { if (it.isPlaying) it.pause() else it.play() }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            containerColor = Color(0xFF17201A),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp)) {
                Text(tx("Settings"), color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(15.dp))
                Row(
                    Modifier.fillMaxWidth().height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(tx("AMOLED black"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(tx("Pure black background with a mint accent"), color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = amoledTheme,
                        onCheckedChange = {
                            amoledTheme = it
                            preferences.edit().putBoolean("amoled", it).apply()
                        },
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(false to "English", true to "العربية").forEach { (arabic, label) ->
                        Text(
                            tx(label),
                            color = if (arabic == arabicLanguage) Ink else TextPrimary,
                            modifier = Modifier.clip(CircleShape)
                                .background(if (arabic == arabicLanguage) Mint else Elevated)
                                .clickable {
                                    arabicLanguage = arabic
                                    preferences.edit().putBoolean("arabic", arabic).apply()
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
                Spacer(Modifier.height(25.dp))
            }

        }
    }

    if (showPlaylistPicker) {
        PlaylistPickerDialog(
            playlists = playlists,
            onChoose = { playlist ->
                showPlaylistPicker = false
                addToPlaylist(playlist.id, pendingPlaylistEntries)
            },
            onDismiss = { showPlaylistPicker = false },
            onCreate = {
                showPlaylistPicker = false
                showCreatePlaylist = true
                playlistName = ""
            },
        )
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New playlist") },
            text = {
                Column {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                    )
                    if (playlistError != null) {
                        Text(playlistError!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        createPlaylist(playlistName, pendingPlaylistEntries)
                        showCreatePlaylist = false
                        playlistName = ""
                    },
                    enabled = playlistName.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } },
        )
    }
    }
}

@Composable
private fun MiniPlayer(
    entry: MediaEntry?,
    playing: Boolean,
    amoledTheme: Boolean,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(
                Brush.linearGradient(
                    if (amoledTheme) listOf(Color(0xFF080A08), Color.Black)
                    else listOf(Color(0xFF24352A), Color(0xFF17231C)),
                ),
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Elevated),
        ) { Artwork(entry, Modifier.fillMaxSize()) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                entry?.title ?: tx("Nothing playing yet"),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(entry?.artist ?: tx("Choose a local track"), color = TextMuted, fontSize = 12.sp)
        }
        IconButton(onClick = onPlayPause) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = TextPrimary,
            )
        }
    }
}
