@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import android.Manifest
import android.content.ComponentName
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.pulseplay.library.LocalMediaRepository
import com.pulseplay.library.LibraryFilter
import com.pulseplay.library.MediaEntry
import com.pulseplay.library.passesLibrary
import com.pulseplay.data.PlaylistEntity
import com.pulseplay.data.PlaylistRepository
import com.pulseplay.data.PlaylistTrackEntity
import com.pulseplay.data.PulsePlayDatabase
import com.pulseplay.playback.LyricLine
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricOrigin
import com.pulseplay.playback.ResolvedLyrics
import com.pulseplay.playback.PlaybackService
import com.pulseplay.playback.PlaybackAudioSession
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.ui.theme.ThemePreviewCard
import kotlinx.coroutines.Dispatchers
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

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
    var themeName by remember {
        mutableStateOf(preferences.getString("theme", PulseTheme.CoverGlow.name) ?: PulseTheme.CoverGlow.name)
    }
    val theme = remember(themeName) {
        PulseTheme.entries.firstOrNull { it.name == themeName } ?: PulseTheme.CoverGlow
    }
    var coverAccent by remember { mutableStateOf(Color(0xFFE15A45)) }
    var blurredBackdrop by remember {
        mutableStateOf(preferences.getBoolean("blurred_backdrop", true))
    }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepAtEnd by remember { mutableStateOf(false) }
    var arabicLanguage by remember { mutableStateOf(preferences.getBoolean("arabic", false)) }
    var addTargetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var openPlaylistId by remember { mutableStateOf<Long?>(null) }
    var playlistTracks by remember { mutableStateOf<List<PlaylistTrackEntity>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var allSongs by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var allVideos by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var currentEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var activeQueue by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricOrigin by remember { mutableStateOf(LyricOrigin.None) }
    var lyricsTree by remember { mutableStateOf(preferences.getString("lyrics_tree", null)) }
    val lyricsCache = remember { mutableMapOf<Long, ResolvedLyrics>() }
    var minAudioSeconds by remember { mutableStateOf(preferences.getInt("min_audio_seconds", 30)) }
    var excludeWhatsApp by remember { mutableStateOf(preferences.getBoolean("exclude_whatsapp", true)) }
    var excludeTelegram by remember { mutableStateOf(preferences.getBoolean("exclude_telegram", false)) }
    var hideWhatsAppVideos by remember { mutableStateOf(preferences.getBoolean("hide_whatsapp_videos", true)) }
    var hiddenFolders by remember {
        mutableStateOf(preferences.getStringSet("hidden_folders", emptySet())?.toSet().orEmpty())
    }
    var scanGeneration by remember { mutableLongStateOf(0L) }
    var libraryError by remember { mutableStateOf<String?>(null) }
    var controllerError by remember { mutableStateOf<String?>(null) }
    val playlistRepository = remember(context) {
        PlaylistRepository(PulsePlayDatabase.get(context))
    }
    val playlists by playlistRepository.observePlaylists().collectAsState(initial = emptyList())
    var playlistPreviews by remember { mutableStateOf<Map<Long, MediaEntry>>(emptyMap()) }
    LaunchedEffect(playlists) {
        playlistPreviews = withContext(Dispatchers.IO) {
            playlists.mapNotNull { playlist ->
                val track = playlistRepository.observeTracks(playlist.id).first().firstOrNull()
                    ?: return@mapNotNull null
                playlist.id to MediaEntry(
                    id = track.mediaId,
                    uri = android.net.Uri.parse(track.uri),
                    title = track.title,
                    artist = track.artist,
                    album = playlist.name,
                    durationMs = track.durationMs,
                )
            }.toMap()
        }
    }
    val audioSessionId by PlaybackAudioSession.sessionId.collectAsState()
    val palette = pulsePalette(theme, coverAccent)
    val libraryFilter = remember(
        minAudioSeconds,
        excludeWhatsApp,
        excludeTelegram,
        hideWhatsAppVideos,
        hiddenFolders,
    ) {
        LibraryFilter(
            minDurationMs = minAudioSeconds * 1_000L,
            excludeWhatsApp = excludeWhatsApp,
            excludeTelegram = excludeTelegram,
            hideWhatsAppVideos = hideWhatsAppVideos,
            hiddenFolders = hiddenFolders,
        )
    }
    val songs = remember(allSongs, libraryFilter) { allSongs.filter { it.passesLibrary(libraryFilter) } }
    val videos = remember(allVideos, libraryFilter) { allVideos.filter { it.passesLibrary(libraryFilter) } }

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
                        lyricOrigin = LyricOrigin.Manual
                        currentEntry?.let { entry ->
                            withContext(Dispatchers.IO) { LrcLyrics.saveManual(context, entry.id, source) }
                            lyricsCache[entry.id] = ResolvedLyrics(parsed, LyricOrigin.Manual)
                        }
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
    val lyricsFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                currentEntry?.id?.let(lyricsCache::remove)
                lyricsTree = uri.toString()
                preferences.edit().putString("lyrics_tree", uri.toString()).apply()
            } catch (error: SecurityException) {
                controllerError = "PulsePlay could not keep access to the selected lyrics folder."
            }
        }
    }

    LaunchedEffect(hasAudioPermission, hasVideoPermission, scanGeneration) {
        if (!hasAudioPermission && !hasVideoPermission) return@LaunchedEffect
        libraryError = null
        try {
            val repository = LocalMediaRepository(context.contentResolver)
            if (hasAudioPermission) {
                allSongs = withContext(Dispatchers.IO) {
                    repository.songs(
                        LibraryFilter(
                            minDurationMs = 0L,
                            excludeWhatsApp = false,
                            excludeTelegram = false,
                            hideWhatsAppVideos = false,
                        ),
                    )
                }
            }
            if (hasVideoPermission) {
                allVideos = withContext(Dispatchers.IO) {
                    repository.videos(
                        LibraryFilter(
                            minDurationMs = 0L,
                            excludeWhatsApp = false,
                            excludeTelegram = false,
                            hideWhatsAppVideos = false,
                        ),
                    )
                }
            }
        } catch (error: SecurityException) {
            libraryError = "Media access was denied. Review the permission and try again."
        } catch (error: IllegalArgumentException) {
            libraryError = "The device media library could not be read: ${error.message ?: "invalid media query"}"
        } catch (error: IllegalStateException) {
            libraryError = "The device media library could not be read: ${error.message ?: "media provider unavailable"}"
        }
    }
    LaunchedEffect(currentEntry?.id, lyricsTree) {
        val entry = currentEntry ?: run {
            lyrics = emptyList()
            lyricOrigin = LyricOrigin.None
            return@LaunchedEffect
        }
        val resolved = lyricsCache[entry.id] ?: try {
            withContext(Dispatchers.IO) {
                LrcLyrics.discover(context, entry, lyricsTree)
            }.also { lyricsCache[entry.id] = it }
        } catch (error: IOException) {
            controllerError = "Could not read local lyrics: ${error.message ?: "file unavailable"}"
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        } catch (error: SecurityException) {
            controllerError = "PulsePlay could not access local lyrics."
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        } catch (error: IllegalArgumentException) {
            controllerError = "The selected lyrics folder could not be read: ${error.message ?: "invalid folder"}"
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        }
        lyrics = resolved.lines
        lyricOrigin = resolved.origin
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

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && sleepAtEnd) {
                    controller?.pause()
                    sleepAtEnd = false
                }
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

    LaunchedEffect(sleepMinutes) {
        val minutes = sleepMinutes
        if (minutes != null) {
            delay(minutes * 60_000L)
            controller?.pause()
            sleepMinutes = null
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

    fun queueNext(entry: MediaEntry) {
        val player = controller
        if (player == null) {
            controllerError = "Playback is still connecting. Try again in a moment."
            return
        }
        if (player.mediaItemCount == 0) {
            playQueue(listOf(entry), 0)
            return
        }
        val item = MediaItem.Builder()
            .setMediaId(entry.id.toString())
            .setUri(entry.uri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(entry.title).setArtist(entry.artist).build())
            .build()
        val insertAt = (player.currentMediaItemIndex + 1).coerceIn(0, activeQueue.size)
        player.addMediaItem(insertAt, item)
        activeQueue = activeQueue.toMutableList().apply { add(insertAt, entry) }
        controllerError = null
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

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = palette.accent,
            onPrimary = palette.onAccent(),
            secondary = palette.secondary,
            onSecondary = Color.White,
            tertiary = palette.accentGlow,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textMuted,
        ),
    ) {
        CompositionLocalProvider(
            LocalArabic provides arabicLanguage,
            LocalLayoutDirection provides if (arabicLanguage) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
    Box(
        Modifier.fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        if (currentVideo != null) {
            currentVideo?.let { video ->
                VideoPlayerScreen(entry = video, onClose = { currentVideo = null }, palette = palette)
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
                        theme = theme,
                        coverAccent = coverAccent,
                        blurredBackdrop = blurredBackdrop,
                        queue = activeQueue,
                        lyrics = lyrics,
                        onClose = { fullPlayer = false },
                        onAccent = { coverAccent = it },
                        onBlurBackdrop = {
                            blurredBackdrop = it
                            preferences.edit().putBoolean("blurred_backdrop", it).apply()
                        },
                        onTheme = {
                            themeName = it.name
                            preferences.edit().putString("theme", it.name).apply()
                        },
                        onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                        onPrevious = { controller?.seekToPreviousMediaItem() },
                        onNext = { controller?.seekToNextMediaItem() },
                        onSeek = { controller?.seekTo(it) },
                        onShuffle = { controller?.shuffleModeEnabled = !controller!!.shuffleModeEnabled },
                        onRepeat = { repeatMode ->
                            controller?.repeatMode = when (repeatMode) {
                                0 -> Player.REPEAT_MODE_OFF
                                1 -> Player.REPEAT_MODE_ALL
                                else -> Player.REPEAT_MODE_ONE
                            }
                        },
                        onSpeed = { speed -> controller?.setPlaybackSpeed(speed) },
                        onSleep = { minutes ->
                            sleepAtEnd = minutes == null
                            sleepMinutes = minutes
                        },
                        onQueueJump = { index -> controller?.seekToDefaultPosition(index) },
                        onQueueReorder = { reordered ->
                            activeQueue = reordered
                            val startIndex = controller?.currentMediaItemIndex ?: 0
                            val items = reordered.map {
                                MediaItem.Builder().setMediaId(it.id.toString()).setUri(it.uri)
                                    .setMediaMetadata(MediaMetadata.Builder().setTitle(it.title).setArtist(it.artist).build()).build()
                            }
                            if (items.isNotEmpty()) {
                                controller?.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), positionMs)
                            }
                        },
                        onLoadLyrics = {
                            lyricsPicker.launch(arrayOf("text/plain", "application/octet-stream"))
                        },
                        lyricOrigin = lyricOrigin,
                        lyricsFolderConfigured = !lyricsTree.isNullOrBlank(),
                        onSetLyricsFolder = { lyricsFolderPicker.launch(null) },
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
                            accent = palette.accent,
                            secondaryAccent = palette.secondary,
                        )
                        LibraryTabs(selected = selectedTab, onSelect = { selectedTab = it }, palette = palette)
                        if (selectedTab == LibraryTab.Playlists) {
                            PlaylistScreen(
                                modifier = Modifier.weight(1f),
                                playlists = playlists,
                                previews = playlistPreviews,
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
                                onPlayNext = ::queueNext,
                                onAddTrack = { entry ->
                                    pendingPlaylistEntries = listOf(entry)
                                    showPlaylistPicker = true
                                },
                                onRemoveTrack = { track ->
                                    val playlistId = openPlaylistId
                                    if (playlistId != null) {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    playlistRepository.removeTrack(playlistId, track.mediaId)
                                                }
                                            } catch (error: RuntimeException) {
                                                playlistError = "Could not remove the track: ${error.message ?: "storage error"}"
                                            }
                                        }
                                    }
                                },
                                palette = palette,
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
                                onPlayNext = ::queueNext,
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
                                palette = palette,
                            )
                        }
                        MiniPlayer(
                            entry = currentEntry,
                            playing = isPlaying,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            theme = theme,
                            coverAccent = coverAccent,
                            onOpen = { fullPlayer = true },
                            onPlayPause = {
                                controller?.let { if (it.isPlaying) it.pause() else it.play() }
                            },
                            onNext = { controller?.seekToNextMediaItem() },
                            onSwipeTrack = { forward -> if (forward) controller?.seekToNextMediaItem() else controller?.seekToPreviousMediaItem() },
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
            Column(
                Modifier.fillMaxWidth().heightIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                Text(tx("Settings"), color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(15.dp))
                Text(tx("Theme gallery"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(PulseTheme.entries) { option ->
                        val palette = pulsePalette(option, if (option == PulseTheme.CoverGlow) coverAccent else null)
                        val selected = option == theme
                        ThemePreviewCard(
                            title = tx(option.title),
                            palette = palette,
                            selected = selected,
                            onClick = {
                                    themeName = option.name
                                    preferences.edit().putString("theme", option.name).apply()
                            },
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(tx("Library filters"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${tx("Minimum audio duration")}: ${if (minAudioSeconds == 0) tx("Off") else ltrIsolate("${minAudioSeconds}s")}",
                    color = TextMuted,
                    fontSize = 13.sp,
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 15, 30, 60, 90, 120).forEach { seconds ->
                        val label = if (seconds == 0) tx("Off") else "${seconds}s"
                        Text(
                            label,
                            color = if (minAudioSeconds == seconds) palette.onAccent() else TextPrimary,
                            modifier = Modifier.clip(CircleShape)
                                .background(if (minAudioSeconds == seconds) palette.accent else Elevated)
                                .clickable {
                                    minAudioSeconds = seconds
                                    preferences.edit().putInt("min_audio_seconds", seconds).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            fontSize = 12.sp,
                        )
                    }
                }
                Slider(
                    value = minAudioSeconds.toFloat(),
                    onValueChange = { value ->
                        val seconds = value.roundToInt()
                        minAudioSeconds = seconds
                        preferences.edit().putInt("min_audio_seconds", seconds).apply()
                    },
                    valueRange = 0f..120f,
                    steps = 23,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                    ),
                )
                SettingsToggleRow(
                    label = tx("Exclude WhatsApp & system clutter"),
                    checked = excludeWhatsApp,
                    accent = palette.accent,
                    onCheckedChange = {
                        excludeWhatsApp = it
                        preferences.edit().putBoolean("exclude_whatsapp", it).apply()
                    },
                )
                Text(tx("Hide voice notes, ringtones, alarms, and notification sounds."), color = TextMuted, fontSize = 12.sp)
                SettingsToggleRow(
                    label = tx("Exclude Telegram audio"),
                    checked = excludeTelegram,
                    accent = palette.accent,
                    onCheckedChange = {
                        excludeTelegram = it
                        preferences.edit().putBoolean("exclude_telegram", it).apply()
                    },
                )
                SettingsToggleRow(
                    label = tx("Hide WhatsApp Videos"),
                    checked = hideWhatsAppVideos,
                    accent = palette.accent,
                    onCheckedChange = {
                        hideWhatsAppVideos = it
                        preferences.edit().putBoolean("hide_whatsapp_videos", it).apply()
                    },
                )
                Spacer(Modifier.height(12.dp))
                Text(tx("Folder manager"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                val folderCounts = remember(allSongs) { allSongs.groupingBy(MediaEntry::libraryFolder).eachCount().toSortedMap() }
                folderCounts.forEach { (folder, count) ->
                    SettingsToggleRow(
                        label = "${if (folder == "Unknown folder") tx(folder) else folder} · $count",
                        checked = folder !in hiddenFolders,
                        accent = palette.accent,
                        onCheckedChange = { visible ->
                            hiddenFolders = if (visible) hiddenFolders - folder else hiddenFolders + folder
                            preferences.edit().putStringSet("hidden_folders", hiddenFolders).apply()
                        },
                    )
                }
                TextButton(
                    onClick = { scanGeneration++ },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(tx("Rescan Library"), color = palette.accent) }
                TextButton(
                    onClick = { lyricsFolderPicker.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        tx(if (lyricsTree.isNullOrBlank()) "Set Lyrics Folder" else "Lyrics folder ready"),
                        color = palette.accent,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tx("Blurred artwork backdrop"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = blurredBackdrop,
                        onCheckedChange = {
                            blurredBackdrop = it
                            preferences.edit().putBoolean("blurred_backdrop", it).apply()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent(),
                            checkedTrackColor = palette.accent,
                        ),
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
                                .background(if (arabic == arabicLanguage) palette.accent else Elevated)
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
}

@Composable
private fun MiniPlayer(
    entry: MediaEntry?,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    theme: PulseTheme,
    coverAccent: Color,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSwipeTrack: (Boolean) -> Unit,
) {
    val palette = pulsePalette(theme, coverAccent)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(palette.surface)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (kotlin.math.abs(dragAmount) > 55f) onSwipeTrack(dragAmount < 0f)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -55f) onOpen()
                }
            }
            .clickable(onClick = onOpen),
    ) {
        Column {
            androidx.compose.foundation.Canvas(
                modifier = Modifier.fillMaxWidth().height(2.dp),
            ) {
                val progress = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                drawRoundRect(palette.primary.copy(alpha = 0.92f), size = androidx.compose.ui.geometry.Size(size.width * progress, size.height))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Elevated)) {
                    Artwork(entry, Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        entry?.displayTitle(tx("Untitled media")) ?: tx("Nothing playing yet"),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                    Text(entry?.displayArtist(tx("Unknown artist")) ?: tx("Choose a local track"), color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(textDirection = TextDirection.ContentOrLtr))
                }
                IconButton(onClick = onPlayPause) {
                    Icon(if (playing) androidx.compose.material.icons.Icons.Rounded.Pause else androidx.compose.material.icons.Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play", tint = palette.primary)
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = tx("Next track"), tint = TextPrimary)
                }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.64f) Ink else Color.White,
                checkedTrackColor = accent,
            ),
            modifier = Modifier.graphicsLayer { scaleX = 0.82f; scaleY = 0.82f },
        )
    }
}
