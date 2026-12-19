@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.pulseplay.data.TrackStatsEntity
import com.pulseplay.data.LyricsCacheEntity
import com.pulseplay.data.TrackBookmarkEntity
import com.pulseplay.data.TrackOverrideEntity
import com.pulseplay.library.SmartCategory
import com.pulseplay.library.SmartClassifier
import com.pulseplay.data.SmartPlaylistRules
import com.pulseplay.data.StatsSnapshot
import com.pulseplay.data.ListeningRow
import com.pulseplay.ui.SmartPlaylist
import com.pulseplay.data.StatsRepository
import com.pulseplay.stats.MemoriesDemo
import com.pulseplay.playback.LyricLine
import com.pulseplay.playback.LrcLyrics
import com.pulseplay.playback.LyricOrigin
import com.pulseplay.playback.ResolvedLyrics
import com.pulseplay.playback.PlaybackService
import com.pulseplay.DeepLinkRequest
import com.pulseplay.DeepLinkTarget
import com.pulseplay.widget.DawiWidgetProvider
import com.pulseplay.widget.WidgetStateStore
import com.pulseplay.playback.PlaybackAudioSession
import com.pulseplay.playback.LyricsFetcher
import com.pulseplay.notifications.InactivityReminderScheduler
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette
import com.pulseplay.ui.theme.readableOn
import com.pulseplay.ui.theme.ThemePreviewCard
import com.pulseplay.ui.theme.ThemeMode
import com.pulseplay.ui.PlaybackPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import android.provider.MediaStore
import android.provider.Settings
import android.media.RingtoneManager
import androidx.media3.common.PlaybackParameters
import com.pulseplay.data.AlbumOverrideEntity

private fun saveProfileAvatar(context: android.content.Context, uri: Uri): String {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(uri) ?: throw IOException("The selected profile image could not be opened.")
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("The selected profile image is invalid.")

    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 512) sampleSize *= 2
    val imageStream = resolver.openInputStream(uri) ?: throw IOException("The selected profile image could not be opened.")
    val decoded = imageStream.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    } ?: throw IOException("The selected profile image could not be decoded.")
    val scale = minOf(1f, 512f / maxOf(decoded.width, decoded.height))
    val bitmap = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
        ).also { if (it !== decoded) decoded.recycle() }
    } else decoded
    val file = java.io.File(context.filesDir, "profile/avatar.jpg")
    file.parentFile?.mkdirs()
    val atomic = android.util.AtomicFile(file)
    val output = atomic.startWrite()
    try {
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
            throw IOException("The selected profile image could not be encoded.")
        }
        atomic.finishWrite(output)
    } catch (error: IOException) {
        atomic.failWrite(output)
        throw error
    } finally {
        bitmap.recycle()
    }
    return file.absolutePath
}

private data class ReleaseCheckResult(val message: String, val url: String? = null)

private fun requestLatestGithubRelease(): ReleaseCheckResult {
    val connection = java.net.URL(
        "https://api.github.com/repos/AhmedMohamed144/DAWI-Player/releases/latest",
    ).openConnection() as java.net.HttpURLConnection
    connection.connectTimeout = 7_000
    connection.readTimeout = 7_000
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.setRequestProperty("User-Agent", "DAWI-Android")
    try {
        return when (val status = connection.responseCode) {
            200 -> {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val release = org.json.JSONObject(body)
                val tag = release.optString("tag_name").trim().take(48)
                if (tag.isBlank()) {
                    ReleaseCheckResult("GitHub returned a release without a version tag.")
                } else {
                    val url = release.optString("html_url")
                    val parsedUrl = android.net.Uri.parse(url)
                    val safeUrl = url.takeIf {
                        parsedUrl.scheme == "https" &&
                            parsedUrl.host == "github.com" &&
                            parsedUrl.path?.startsWith("/AhmedMohamed144/DAWI-Player/releases/") == true
                    }
                    val comparison = compareReleaseVersions(tag, com.pulseplay.BuildConfig.VERSION_NAME)
                    val message = when {
                        comparison == null -> "Latest public release: $tag"
                        comparison > 0 -> "Update available: $tag"
                        comparison == 0 -> "DAWI is up to date ($tag)."
                        else -> "Installed version is newer than the latest public release ($tag)."
                    }
                    ReleaseCheckResult(message, safeUrl)
                }
            }
            403 -> ReleaseCheckResult("GitHub could not provide a public release (HTTP 403).")
            404 -> ReleaseCheckResult("No public release is available.")
            else -> ReleaseCheckResult("GitHub could not check releases (HTTP $status).")
        }
    } finally {
        connection.disconnect()
    }
}

private fun compareReleaseVersions(releaseTag: String, installedVersion: String): Int? {
    fun parts(value: String): List<Long>? {
        val version = value.removePrefix("v").removePrefix("V").substringBefore('-')
        val pieces = version.split('.')
        if (pieces.isEmpty() || pieces.any { it.isEmpty() || it.any { digit -> !digit.isDigit() } }) return null
        return pieces.map { it.toLongOrNull() ?: return null }
    }

    val release = parts(releaseTag) ?: return null
    val installed = parts(installedVersion) ?: return null
    for (index in 0 until maxOf(release.size, installed.size)) {
        val comparison = release.getOrElse(index) { 0L }.compareTo(installed.getOrElse(index) { 0L })
        if (comparison != 0) return comparison
    }
    return 0
}

@Composable
fun PulsePlayApp(
    deepLink: DeepLinkRequest? = null,
    onDeepLinkConsumed: (DeepLinkRequest) -> Unit = {},
) {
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
    var homeBannerDismissed by remember {
        mutableStateOf(preferences.getBoolean("home_banner_dismissed", false))
    }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var latestReleaseUrl by remember { mutableStateOf<String?>(null) }
    var checkingUpdates by remember { mutableStateOf(false) }
    var settingsSection by remember { mutableStateOf<SettingsSection?>(null) }
    var showStats by remember { mutableStateOf(false) }
    var showMemories by remember { mutableStateOf(false) }
    var showDemoMemories by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistError by remember { mutableStateOf<String?>(null) }
    var onboardingComplete by remember { mutableStateOf(preferences.getBoolean("onboarding_complete", false)) }
    var firstName by remember { mutableStateOf(preferences.getString("first_name", "").orEmpty()) }
    var profileAvatarPath by remember { mutableStateOf(preferences.getString("profile_avatar_path", null)) }
    var gender by remember {
        mutableStateOf(preferences.getString("profile_gender", "Male").let { if (it == "Female") "Female" else "Male" })
    }
    var themeModeName by remember {
        mutableStateOf(preferences.getString("theme_mode", ThemeMode.FollowSystem.name) ?: ThemeMode.FollowSystem.name)
    }
    val themeMode = remember(themeModeName) {
        ThemeMode.entries.firstOrNull { it.name == themeModeName } ?: ThemeMode.FollowSystem
    }
    var selectedAppIcon by remember { mutableIntStateOf(preferences.getInt("app_icon_index", 11)) }
    var syncIconWithTheme by remember { mutableStateOf(preferences.getBoolean("sync_icon_theme", false)) }
    var backdropGeneration by remember { mutableIntStateOf(0) }
    var backdropBlur by remember { mutableIntStateOf(preferences.getInt("backdrop_blur", 14).coerceIn(0, 25)) }
    var backdropDim by remember { mutableIntStateOf(preferences.getInt("backdrop_dim", 55).coerceIn(20, 85)) }
    var themeName by remember {
        mutableStateOf(preferences.getString("theme", PulseTheme.DawiMidnight.name) ?: PulseTheme.DawiMidnight.name)
    }
    val theme = remember(themeName) {
        PulseTheme.entries.firstOrNull { it.name == themeName } ?: PulseTheme.DawiMidnight
    }
    val systemDark = isSystemInDarkTheme()
    val isLightMode = when (themeMode) {
        ThemeMode.Dark -> false
        ThemeMode.Light -> true
        ThemeMode.FollowSystem -> !systemDark
    }
    var coverAccent by remember { mutableStateOf(Color(0xFFE15A45)) }
    var blurredBackdrop by remember {
        mutableStateOf(preferences.getBoolean("blurred_backdrop", true))
    }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepAtEnd by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1f) }
    var playbackPitch by remember { mutableStateOf(1f) }
    var linkPitchToSpeed by remember { mutableStateOf(false) }
    var pendingCollection by remember { mutableStateOf<String?>(null) }
    var showBedside by remember { mutableStateOf(false) }
    var pendingRingtone by remember { mutableStateOf<Pair<MediaEntry, Int>?>(null) }
    var reminderFrequency by remember { mutableStateOf(preferences.getString("reminder_frequency", "off") ?: "off") }
    var arabicLanguage by remember { mutableStateOf(preferences.getBoolean("arabic", false)) }
    var chessTestMode by remember { mutableStateOf(preferences.getBoolean("chess_test_mode", false)) }
    val legacyChessRanks = remember { listOf("Pawn", "Knight", "Bishop", "Rook", "Queen", "King") }
    val chessRanks = remember { listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King") }
    val chessRankOrderVersion = remember { preferences.getInt("chess_rank_order_version", 0) }
    var chessRankIndex by remember {
        val savedIndex = preferences.getInt("chess_rank_index", 0).coerceIn(0, legacyChessRanks.lastIndex)
        val migratedIndex = if (chessRankOrderVersion < 2) {
            chessRanks.indexOf(legacyChessRanks[savedIndex])
        } else savedIndex
        mutableIntStateOf(migratedIndex.coerceIn(0, chessRanks.lastIndex))
    }
    var visualizerStyle by remember {
        mutableStateOf(
            VisualizerStyle.entries.firstOrNull {
                it.name == preferences.getString("visualizer_style", VisualizerStyle.GlowRing.name)
            } ?: VisualizerStyle.GlowRing,
        )
    }
    var showChessCelebration by remember { mutableStateOf(false) }
    var promotionCelebration by remember { mutableStateOf(false) }
    var supportRankPending by remember { mutableStateOf(false) }
    LaunchedEffect(chessRankOrderVersion) {
        if (chessRankOrderVersion < 2) {
            preferences.edit()
                .putInt("chess_rank_index", chessRankIndex)
                .putInt("chess_rank_order_version", 2)
                .apply()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val shouldAdvanceRank by rememberUpdatedState(supportRankPending && chessTestMode)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && shouldAdvanceRank) {
                supportRankPending = false
                val nextRankIndex = (chessRankIndex + 1).coerceAtMost(chessRanks.lastIndex)
                promotionCelebration = nextRankIndex > chessRankIndex
                chessRankIndex = nextRankIndex
                preferences.edit().putInt("chess_rank_index", chessRankIndex).apply()
                promotionCelebration = true
                showChessCelebration = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val backdropSaveFailure = tx("Could not save this backdrop.", arabicLanguage)
    val backdropAccessFailure = tx("DAWI could not access the selected image.", arabicLanguage)
    val backdropClearFailure = tx("Could not clear the custom backdrop.", arabicLanguage)
    val iconChangeFailure = tx("Could not change the app icon. Please try again.", arabicLanguage)
    var addTargetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var openPlaylistId by remember { mutableStateOf<Long?>(null) }
    var playlistTracks by remember { mutableStateOf<List<PlaylistTrackEntity>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    val playbackPosition = remember { PlaybackPositionState() }
    var durationMs by remember { mutableLongStateOf(0L) }
    var allSongs by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var allVideos by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var currentEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var currentFavorite by remember { mutableStateOf(false) }
    var activeQueue by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricOrigin by remember { mutableStateOf(LyricOrigin.None) }
    var lyricsTree by remember { mutableStateOf(preferences.getString("lyrics_tree", null)) }
    val lyricsCache = remember { mutableMapOf<Long, ResolvedLyrics>() }
    val lyricsFetcher = remember(context) { LyricsFetcher(context) }
    var lyricsConsent by remember { mutableStateOf(preferences.getBoolean("lyrics_consent", false)) }
    var strictOffline by remember { mutableStateOf(preferences.getBoolean("strict_offline", false)) }
    var demoPreview by remember { mutableStateOf(preferences.getBoolean("memories_demo", false)) }
    var lyricsFetchProgress by remember { mutableStateOf<Float?>(null) }
    var lyricsFetchJob by remember { mutableStateOf<Job?>(null) }
    var minAudioSeconds by remember { mutableStateOf(preferences.getInt("min_audio_seconds", 30)) }
    var hiddenCategories by remember {
        mutableStateOf(preferences.getStringSet("hidden_categories", emptySet())?.toSet().orEmpty())
    }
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
    val statsRepository = remember(context) { StatsRepository(context) }
    var allTrackStats by remember { mutableStateOf<List<TrackStatsEntity>>(emptyList()) }
    var currentBookmark by remember { mutableStateOf<TrackBookmarkEntity?>(null) }
    val playlists by playlistRepository.observePlaylists().collectAsState(initial = emptyList())
    var playlistsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(playlistRepository) {
        playlistRepository.observePlaylists().first()
        playlistsLoaded = true
    }
    var playlistPreviews by remember { mutableStateOf<Map<Long, MediaEntry>>(emptyMap()) }
    var playlistTrackPreviews by remember { mutableStateOf<Map<Long, List<String>>>(emptyMap()) }
    var playlistSummaries by remember { mutableStateOf<Map<Long, PlaylistSummary>>(emptyMap()) }
    var groupedPlaylistMediaIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var trackOverrides by remember { mutableStateOf(emptyList<TrackOverrideEntity>()) }
    var albumOverrides by remember { mutableStateOf(emptyList<AlbumOverrideEntity>()) }
    val playlistCoverPaths = remember(albumOverrides) {
        albumOverrides.mapNotNull { override ->
            if (!override.albumKey.startsWith("playlist:")) return@mapNotNull null
            val id = override.albumKey.removePrefix("playlist:").toLongOrNull() ?: return@mapNotNull null
            override.customCoverPath?.let { id to it }
        }.toMap()
    }
    var mediaCategories by remember { mutableStateOf<Map<Long, SmartCategory>>(emptyMap()) }
    var lyricBadges by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    LaunchedEffect(playlists) {
        val playlistContents = withContext(Dispatchers.IO) {
            playlists.map { playlist ->
                playlist.id to playlistRepository.observeTracks(playlist.id).first()
            }
        }
        playlistPreviews = playlistContents.mapNotNull { (playlistId, entries) ->
            val playlist = playlists.firstOrNull { it.id == playlistId } ?: return@mapNotNull null
            val first = entries.firstOrNull() ?: return@mapNotNull null
            playlistId to MediaEntry(
                id = first.mediaId,
                uri = android.net.Uri.parse(first.uri),
                title = first.title,
                artist = first.artist,
                album = playlist.name,
                durationMs = first.durationMs,
            )
        }.toMap()
        playlistTrackPreviews = playlistContents.associate { (playlistId, entries) ->
            playlistId to entries.take(2).map(PlaylistTrackEntity::title)
        }
        groupedPlaylistMediaIds = playlistContents.flatMap { (_, entries) -> entries.map(PlaylistTrackEntity::mediaId) }.toSet()
        playlistSummaries = playlistContents.associate { (playlistId, entries) ->
            playlistId to PlaylistSummary(entries.size, entries.sumOf { it.durationMs })
        }
    }
    val audioSessionId by PlaybackAudioSession.sessionId.collectAsState()
    val palette = pulsePalette(theme, coverAccent, isLightMode)
    SideEffect {
        val window = (context as? android.app.Activity)?.window ?: return@SideEffect
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = palette.isLight
            isAppearanceLightNavigationBars = palette.isLight
        }
    }
    val backdropFile = remember(context, backdropGeneration) { java.io.File(context.filesDir, "custom_bg/backdrop.jpg") }
    val customBackdrop = remember(backdropFile, backdropGeneration) {
        if (backdropFile.isFile) BitmapFactory.decodeFile(backdropFile.absolutePath)?.asImageBitmap() else null
    }

    fun updateTheme(selected: PulseTheme) {
        themeName = selected.name
        preferences.edit().putString("theme", selected.name).apply()
        if (syncIconWithTheme) {
            val icon = PulseTheme.selectable.indexOf(selected).takeIf { it >= 0 }?.plus(1)
                ?: PulseTheme.selectable.indexOf(PulseTheme.DawiMidnight).plus(1)
            setLauncherIcon(context, icon)
            selectedAppIcon = icon
            preferences.edit().putInt("app_icon_index", icon).apply()
        }
    }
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
    val songs = remember(allSongs, libraryFilter, trackOverrides, albumOverrides) {
        val overrides = trackOverrides.associateBy(TrackOverrideEntity::mediaKey)
        val albumCovers = albumOverrides.associateBy(AlbumOverrideEntity::albumKey)
        val hiddenMediaKeys = trackOverrides.asSequence()
            .filter(TrackOverrideEntity::isHidden)
            .map(TrackOverrideEntity::mediaKey)
            .toSet()
        allSongs.map { entry ->
            val override = overrides[entry.mediaKey]
            entry.copy(
                title = override?.customTitle ?: entry.title,
                artist = override?.customArtist ?: entry.artist,
                album = override?.customAlbum ?: entry.album,
                customCoverPath = override?.customCoverPath,
                albumCoverPath = albumCovers[entry.album]?.customCoverPath,
                originalAlbumKey = entry.album,
            )
        }.filter { it.passesLibrary(libraryFilter) && it.mediaKey !in hiddenMediaKeys }
    }
    val hiddenMediaKeys = remember(trackOverrides) {
        trackOverrides.asSequence().filter(TrackOverrideEntity::isHidden).map(TrackOverrideEntity::mediaKey).toSet()
    }
    val videos = remember(allVideos, libraryFilter, hiddenMediaKeys, trackOverrides, albumOverrides) {
        val overrides = trackOverrides.associateBy(TrackOverrideEntity::mediaKey)
        val albumCovers = albumOverrides.associateBy(AlbumOverrideEntity::albumKey)
        allVideos.map { entry ->
            val override = overrides[entry.mediaKey]
            entry.copy(
                title = override?.customTitle ?: entry.title,
                artist = override?.customArtist ?: entry.artist,
                album = override?.customAlbum ?: entry.album,
                customCoverPath = override?.customCoverPath,
                albumCoverPath = albumCovers[entry.album]?.customCoverPath,
                originalAlbumKey = entry.album,
            )
        }.filter { it.passesLibrary(libraryFilter) && it.mediaKey !in hiddenMediaKeys }
    }
    LaunchedEffect(allSongs, trackOverrides) {
        val source = allSongs
        val overrides = trackOverrides.associateBy { it.mediaKey }
        mediaCategories = withContext(Dispatchers.Default) {
            source.associate { entry ->
                entry.id to SmartClassifier.classify(
                    title = entry.title,
                    artist = entry.artist,
                    album = entry.album,
                    durationMs = entry.durationMs,
                    categoryOverride = overrides[entry.mediaKey]?.categoryOverride,
                )
            }
        }
    }
    val quranSuggestions = remember(songs, mediaCategories, groupedPlaylistMediaIds) {
        songs.filter { entry ->
            mediaCategories[entry.id] == SmartCategory.QURAN
        }
    }
    val currentResolvedEntry = remember(currentEntry, allSongs, allVideos, trackOverrides, albumOverrides) {
        val base = currentEntry ?: return@remember null
        val override = trackOverrides.firstOrNull { it.mediaKey == base.mediaKey }
        val original = allSongs.firstOrNull { it.mediaKey == base.mediaKey }
            ?: allVideos.firstOrNull { it.mediaKey == base.mediaKey }
            ?: base
        val albumKey = original.album
        val albumCover = albumOverrides.firstOrNull { it.albumKey == albumKey }?.customCoverPath
        base.copy(
            title = override?.customTitle ?: original.title,
            artist = override?.customArtist ?: original.artist,
            album = override?.customAlbum ?: original.album,
            customCoverPath = override?.customCoverPath,
            albumCoverPath = albumCover,
            originalAlbumKey = albumKey,
        )
    }
    val currentCategory = currentResolvedEntry?.let { mediaCategories[it.id] } ?: SmartCategory.MUSIC
    LaunchedEffect(currentResolvedEntry?.id, theme, themeMode, isLightMode, coverAccent, isPlaying, currentFavorite) {
        val entry = currentResolvedEntry
        WidgetStateStore.updateFromApp(
            context = context,
            entry = entry,
            palette = palette,
            playing = isPlaying,
            positionMs = playbackPosition.value,
            durationMs = durationMs,
            favorite = currentFavorite,
            glassy = theme == PulseTheme.CoverGlow && !isLightMode,
        )
        while (isActive) {
            delay(15_000L)
            WidgetStateStore.updatePlayback(
                context = context,
                playing = isPlaying,
                positionMs = playbackPosition.value,
                durationMs = durationMs,
            )
        }
    }
    val pitchSemitones = remember(playbackPitch) {
        (12f * kotlin.math.ln(playbackPitch.coerceAtLeast(0.01f)) / kotlin.math.ln(2f)).coerceIn(-12f, 12f)
    }
    val smartPlaylists = remember(allTrackStats, songs) {
        val now = System.currentTimeMillis()
        fun entries(stats: List<TrackStatsEntity>): List<MediaEntry> {
            val byKey = songs.associateBy(MediaEntry::mediaKey)
            return stats.mapNotNull { byKey[it.mediaKey] }
        }
        listOf(
            SmartPlaylist("Favorites", entries(SmartPlaylistRules.favorites(allTrackStats))),
            SmartPlaylist("Recently Played", entries(SmartPlaylistRules.recentlyPlayed(allTrackStats))),
            SmartPlaylist("Recently Added", entries(SmartPlaylistRules.recentlyAdded(allTrackStats, now))),
            SmartPlaylist("Most Played", entries(SmartPlaylistRules.mostPlayed(allTrackStats))),
            SmartPlaylist("Forgotten Gems", entries(SmartPlaylistRules.forgottenGems(allTrackStats, now))),
        )
    }
    val folderCounts = remember(allSongs) {
        allSongs.groupingBy(MediaEntry::libraryFolder).eachCount().toSortedMap()
    }
    val overriddenFolders = remember(allSongs, libraryFilter) {
        val withoutFolderOverrides = libraryFilter.copy(hiddenFolders = emptySet())
        allSongs.groupBy(MediaEntry::libraryFolder)
            .filter { (_, entries) ->
                val visibleWithGlobalFilter = entries.any {
                    it.passesLibrary(withoutFolderOverrides, honorFolders = false)
                }
                val visibleWithoutWhatsAppFilter = entries.any {
                    it.passesLibrary(withoutFolderOverrides.copy(excludeWhatsApp = false), honorFolders = false)
                }
                !visibleWithGlobalFilter && visibleWithoutWhatsAppFilter
            }.keys
    }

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
    val profileAvatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val savedPath = withContext(Dispatchers.IO) { saveProfileAvatar(context, uri) }
                    profileAvatarPath = savedPath
                    preferences.edit().putString("profile_avatar_path", savedPath).apply()
                } catch (error: IOException) {
                    android.widget.Toast.makeText(context, tx("Could not save this profile photo.", arabicLanguage), android.widget.Toast.LENGTH_LONG).show()
                } catch (error: SecurityException) {
                    android.widget.Toast.makeText(context, tx("DAWI could not access the selected image.", arabicLanguage), android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            libraryError = tx("Allow notifications in Android settings to receive inactivity reminders.", arabicLanguage)
        }
    }
    val trashRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            scanGeneration++
            libraryError = null
        }
    }
    val ringtoneSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val pending = pendingRingtone
        pendingRingtone = null
        if (pending != null && Settings.System.canWrite(context)) {
            try {
                RingtoneManager.setActualDefaultRingtoneUri(context, pending.second, pending.first.uri)
                libraryError = null
            } catch (error: SecurityException) {
                libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
            } catch (error: IllegalArgumentException) {
                libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
            } catch (error: RuntimeException) {
                libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
            }
        }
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
                        currentEntry?.let { entry ->
                            withContext(Dispatchers.IO) {
                                LrcLyrics.saveManual(context, entry.id, source)
                                PulsePlayDatabase.get(context).playlistDao().insertLyricsCache(
                                    LyricsCacheEntity(
                                        mediaKey = entry.mediaKey,
                                        queryHash = "",
                                        source = "manual",
                                        syncedLrc = source,
                                        matchScore = 1f,
                                        fetchedAt = System.currentTimeMillis(),
                                        isNegative = false,
                                    ),
                                )
                            }
                            lyricsCache[entry.id] = ResolvedLyrics(parsed, LyricOrigin.Manual)
                            lyricBadges = lyricBadges + (
                                entry.id to if (parsed.all { it.timeMs >= 0L }) "SYNCED" else "LYRICS"
                            )
                        }
                        lyrics = parsed
                        lyricOrigin = LyricOrigin.Manual
                        controllerError = null
                    }
                } catch (error: IOException) {
                    controllerError = "Could not read the lyrics file: ${error.message ?: "file unavailable"}"
                } catch (error: SecurityException) {
                    controllerError = "DAWI could not access the selected lyrics file."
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
                controllerError = "DAWI could not keep access to the selected lyrics folder."
            }
        }
    }
    val backdropPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { copyBackdropImage(context, uri) }
                    backdropGeneration++
                } catch (error: IOException) {
                    android.widget.Toast.makeText(context, backdropSaveFailure, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: SecurityException) {
                    android.widget.Toast.makeText(context, backdropAccessFailure, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: RuntimeException) {
                    android.widget.Toast.makeText(context, backdropSaveFailure, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    var libraryScanComplete by remember { mutableStateOf(false) }
    LaunchedEffect(hasAudioPermission, hasVideoPermission, scanGeneration) {
        if (!hasAudioPermission && !hasVideoPermission) return@LaunchedEffect
        libraryScanComplete = false
        libraryError = null
        try {
            val repository = LocalMediaRepository(context.contentResolver)
            if (hasAudioPermission) {
                val scannedSongs = withContext(Dispatchers.IO) {
                    repository.songs(
                        LibraryFilter(
                            minDurationMs = 0L,
                            excludeWhatsApp = false,
                            excludeTelegram = false,
                            hideWhatsAppVideos = false,
                        ),
                    )
                }
                allSongs = scannedSongs
                withContext(Dispatchers.IO) {
                    playlistRepository.seedTrackStats(scannedSongs)
                    val dao = PulsePlayDatabase.get(context).playlistDao()
                    allTrackStats = dao.getAllTrackStats()
                    trackOverrides = dao.getAllTrackOverrides()
                    albumOverrides = dao.getAllAlbumOverrides()
                    val lyricCache = dao.getAllLyricsCache().associateBy(LyricsCacheEntity::mediaKey)
                    val manualDirectory = java.io.File(context.filesDir, "lyrics")
                    lyricBadges = scannedSongs.mapNotNull { entry ->
                        val cached = lyricCache[entry.mediaKey]
                        val localManual = java.io.File(manualDirectory, "${entry.id}.lrc")
                            .takeIf { it.isFile && it.canRead() }
                        val audioFile = entry.dataPath.takeIf(String::isNotBlank)?.let { path -> java.io.File(path) }
                        val sibling = audioFile?.parentFile?.let { parent ->
                            java.io.File(parent, "${audioFile.nameWithoutExtension}.lrc")
                        }
                            ?.takeIf { it.isFile && it.canRead() }
                        val localText = localManual?.readText() ?: sibling?.readText()
                        val synced = LrcLyrics.parse(cached?.syncedLrc.orEmpty()).isNotEmpty() ||
                            LrcLyrics.parse(localText.orEmpty()).isNotEmpty()
                        val hasAnyLyrics = synced || !cached?.plainLyrics.isNullOrBlank() || !localText.isNullOrBlank()
                        when {
                            synced -> entry.id to "SYNCED"
                            hasAnyLyrics -> entry.id to "LYRICS"
                            else -> null
                        }
                    }.toMap()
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
        } finally {
            libraryScanComplete = true
        }
    }
    LaunchedEffect(currentEntry?.id) {
        val entry = currentEntry
        currentFavorite = if (entry != null) playlistRepository.isFavorite(entry) else false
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
            controllerError = "DAWI could not access local lyrics."
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        } catch (error: IllegalArgumentException) {
            controllerError = "The selected lyrics folder could not be read: ${error.message ?: "invalid folder"}"
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        }
        lyrics = resolved.lines
        lyricOrigin = resolved.origin
        lyricBadges = if (resolved.lines.isEmpty()) {
            lyricBadges - entry.id
        } else {
            lyricBadges + (
                entry.id to if (resolved.lines.all { it.timeMs >= 0L }) "SYNCED" else "LYRICS"
            )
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
    LaunchedEffect(currentEntry?.mediaKey, currentCategory, controller) {
        val entry = currentEntry
        if (entry == null) {
            currentBookmark = null
        } else {
            currentBookmark = null
            val bookmark = withContext(Dispatchers.IO) {
                PulsePlayDatabase.get(context).playlistDao().getTrackBookmark(entry.mediaKey)
            }
            currentBookmark = bookmark
            if (currentCategory != SmartCategory.MUSIC && (bookmark?.resumePositionMs ?: 0L) > 0L) {
                bookmark?.let { controller?.seekTo(it.resumePositionMs) }
            }
        }
    }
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

    LaunchedEffect(controller, currentCategory, currentBookmark?.abLoopStartMs, currentBookmark?.abLoopEndMs) {
        while (controller != null) {
            val player = controller
            isPlaying = player?.isPlaying == true
            playbackPosition.value = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
            durationMs = player?.duration?.takeIf { it > 0L } ?: 0L
            val loopStart = currentBookmark?.abLoopStartMs
            val loopEnd = currentBookmark?.abLoopEndMs
            if (
                currentCategory == SmartCategory.QURAN &&
                loopStart != null &&
                loopEnd != null &&
                playbackPosition.value >= loopEnd
            ) {
                player?.seekTo(loopStart)
            }
            delay(300L)
        }
    }

    LaunchedEffect(controller, currentEntry?.mediaKey, currentCategory, isPlaying) {
        val entry = currentEntry
        if (entry != null && isPlaying && currentCategory != SmartCategory.MUSIC) {
            while (isActive) {
                delay(5_000L)
                val currentPosition = controller?.currentPosition?.coerceAtLeast(0L) ?: continue
                val existing = currentBookmark
                val bookmark = TrackBookmarkEntity(
                    mediaKey = entry.mediaKey,
                    resumePositionMs = currentPosition,
                    abLoopStartMs = existing?.abLoopStartMs,
                    abLoopEndMs = existing?.abLoopEndMs,
                    updatedAt = System.currentTimeMillis(),
                )
                withContext(Dispatchers.IO) {
                    PulsePlayDatabase.get(context).playlistDao().upsertTrackBookmark(bookmark)
                }
                currentBookmark = bookmark
            }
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

    LaunchedEffect(reminderFrequency) {
        try {
            InactivityReminderScheduler.update(context, reminderFrequency)
        } catch (error: RuntimeException) {
            libraryError = "${tx("Could not update reminders", arabicLanguage)}: ${error.message ?: "scheduler error"}"
        }
    }

    fun applySpeedPitch(speed: Float, semitones: Float, linked: Boolean) {
        val nextSpeed = speed.coerceIn(0.25f, 3f)
        val nextSemitones = semitones.coerceIn(-12f, 12f)
        playbackSpeed = nextSpeed
        playbackPitch = Math.pow(2.0, nextSemitones.toDouble() / 12.0).toFloat()
        linkPitchToSpeed = linked
        controller?.setPlaybackParameters(PlaybackParameters(playbackSpeed, playbackPitch))
    }

    fun playQueue(entries: List<MediaEntry>, startIndex: Int) {
        val selectedEntry = entries.getOrNull(startIndex) ?: return
        val player = controller
        if (player?.currentMediaItem?.mediaId == selectedEntry.id.toString()) {
            currentEntry = selectedEntry
            controllerError = null
            if (!player.isPlaying) player.play()
            return
        }
        activeQueue = entries
        currentEntry = selectedEntry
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

        player?.apply {
            controllerError = null
            setMediaItems(mediaItems, startIndex.coerceIn(mediaItems.indices), 0L)
            setPlaybackParameters(PlaybackParameters(playbackSpeed, playbackPitch))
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

    LaunchedEffect(deepLink, playlists, playlistsLoaded, songs, allSongs, mediaCategories, controller, libraryScanComplete, hasAudioPermission, onboardingComplete) {
        val request = deepLink ?: return@LaunchedEffect
        if (!onboardingComplete) return@LaunchedEffect
        if (request.target !is DeepLinkTarget.NowPlaying) {
            showSettings = false
            fullPlayer = false
        }
        when (val target = request.target) {
            DeepLinkTarget.NowPlaying -> {
                showSettings = false
                fullPlayer = true
                onDeepLinkConsumed(request)
            }
            is DeepLinkTarget.Playlist -> {
                if (!playlistsLoaded) return@LaunchedEffect
                val playlist = playlists.firstOrNull { it.id.toString() == target.value }
                    ?: playlists.firstOrNull { it.name.equals(target.value, ignoreCase = true) }
                if (playlist == null) {
                    playlistError = tx("Could not find that playlist.", arabicLanguage)
                    selectedTab = LibraryTab.Playlists
                } else {
                    selectedTab = LibraryTab.Playlists
                    openPlaylistId = playlist.id
                    showSettings = false
                }
                onDeepLinkConsumed(request)
            }
            is DeepLinkTarget.Track, is DeepLinkTarget.Surah -> {
                if (!hasAudioPermission || !libraryScanComplete || controller == null) return@LaunchedEffect
                val surahLink = target is DeepLinkTarget.Surah
                val query = when (target) {
                    is DeepLinkTarget.Track -> target.value
                    is DeepLinkTarget.Surah -> target.value
                    else -> ""
                }
                val queue = if (surahLink) {
                    allSongs.filter { mediaCategories[it.id] == SmartCategory.QURAN }.ifEmpty { allSongs }
                } else songs.ifEmpty { allSongs }
                val match = query.toLongOrNull()?.let { id -> queue.firstOrNull { it.id == id } }
                    ?: queue.firstOrNull { it.title.equals(query, ignoreCase = true) }
                    ?: queue.firstOrNull {
                        it.title.contains(query, ignoreCase = true) ||
                            it.artist.contains(query, ignoreCase = true) ||
                            (surahLink && it.album.contains(query, ignoreCase = true))
                    }
                if (match == null) {
                    controllerError = tx(if (surahLink) "Could not find that Surah." else "Could not find that track.", arabicLanguage)
                } else {
                    selectedTab = LibraryTab.Songs
                    showSettings = false
                    openPlaylistId = null
                    val playEntries = when {
                        surahLink -> queue
                        match in songs -> songs
                        else -> listOf(match)
                    }
                    playQueue(playEntries, playEntries.indexOf(match).coerceAtLeast(0))
                }
                onDeepLinkConsumed(request)
            }
        }
    }

    fun createPlaylist(
        name: String,
        entries: List<MediaEntry> = emptyList(),
        coverBytes: ByteArray? = null,
    ) {
        scope.launch {
            try {
                val playlistId = withContext(Dispatchers.IO) {
                    playlistRepository.createPlaylist(name).also { id ->
                        if (entries.isNotEmpty()) playlistRepository.addTracks(id, entries)
                        if (coverBytes != null) {
                            val path = CustomCoverStore.save(context, "playlist-$id", coverBytes)
                            PulsePlayDatabase.get(context).playlistDao().upsertAlbumOverride(
                                AlbumOverrideEntity("playlist:$id", path, System.currentTimeMillis()),
                            )
                        }
                    }
                }
                if (coverBytes != null) {
                    albumOverrides = withContext(Dispatchers.IO) {
                        PulsePlayDatabase.get(context).playlistDao().getAllAlbumOverrides()
                    }
                }
                openPlaylistId = playlistId
                playlistError = null
                pendingPlaylistEntries = emptyList()
                groupedPlaylistMediaIds = groupedPlaylistMediaIds + entries.map(MediaEntry::id)
            } catch (error: IllegalArgumentException) {
                playlistError = error.message ?: "Enter a playlist name."
            } catch (error: RuntimeException) {
                playlistError = "Could not save this playlist: ${error.message ?: "storage error"}"
            } catch (error: Exception) {
                if (error is CancellationException) throw error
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
                groupedPlaylistMediaIds = groupedPlaylistMediaIds + entries.map(MediaEntry::id)
            } catch (error: RuntimeException) {
                playlistError = "Could not add these tracks: ${error.message ?: "storage error"}"
            }
        }
    }

    fun applyRingtone(entry: MediaEntry, type: Int) {
        if (!Settings.System.canWrite(context)) {
            pendingRingtone = entry to type
            try {
                ringtoneSettingsLauncher.launch(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")),
                )
            } catch (error: ActivityNotFoundException) {
                pendingRingtone = null
                libraryError = tx("Open system settings to allow DAWI to change audio settings.", arabicLanguage)
            } catch (error: SecurityException) {
                pendingRingtone = null
                libraryError = tx("Open system settings to allow DAWI to change audio settings.", arabicLanguage)
            }
            return
        }
        try {
            RingtoneManager.setActualDefaultRingtoneUri(context, type, entry.uri)
            libraryError = null
        } catch (error: SecurityException) {
            libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
        } catch (error: IllegalArgumentException) {
            libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
        } catch (error: RuntimeException) {
            libraryError = tx("DAWI could not set the selected ringtone.", arabicLanguage)
        }
    }

    fun saveTrackTags(
        entry: MediaEntry,
        title: String,
        artist: String,
        album: String,
        coverUri: Uri?,
        useAlbumCover: Boolean,
    ) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = PulsePlayDatabase.get(context).playlistDao()
                    val original = allSongs.firstOrNull { it.mediaKey == entry.mediaKey }
                        ?: allVideos.firstOrNull { it.mediaKey == entry.mediaKey }
                        ?: entry
                    val existing = dao.getTrackOverride(entry.mediaKey)
                        ?: TrackOverrideEntity(mediaKey = entry.mediaKey, updatedAt = System.currentTimeMillis())
                    val path = coverUri?.let { CustomCoverStore.save(context, "track-${entry.mediaKey}", it) }
                    dao.upsertTrackOverride(
                        existing.copy(
                            customTitle = title.takeIf { it.isNotBlank() && it != original.title },
                            customArtist = artist.takeIf { it.isNotBlank() && it != original.artist },
                            customAlbum = album.takeIf { it.isNotBlank() && it != original.album },
                            customCoverPath = if (useAlbumCover) null else path ?: existing.customCoverPath,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                    val albumKey = entry.originalAlbumKey ?: original.album
                    if (useAlbumCover && path != null) {
                        dao.upsertAlbumOverride(AlbumOverrideEntity(albumKey, path, System.currentTimeMillis()))
                    }
                    dao.getAllTrackOverrides() to dao.getAllAlbumOverrides()
                }
                trackOverrides = updated.first
                albumOverrides = updated.second
                libraryError = null
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                libraryError = "${tx("Could not save track tags or cover", arabicLanguage)}: ${error.message ?: "storage error"}"
            }
        }
    }

    fun restoreTrack(entry: MediaEntry) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = PulsePlayDatabase.get(context).playlistDao()
                    val oldOverride = dao.getTrackOverride(entry.mediaKey)
                    val oldCoverPath = oldOverride?.customCoverPath
                    oldOverride?.let { old ->
                        dao.upsertTrackOverride(
                            old.copy(
                                customTitle = null,
                                customArtist = null,
                                customAlbum = null,
                                customCoverPath = null,
                                categoryOverride = null,
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                    val albumKey = entry.originalAlbumKey ?: entry.album
                    dao.getAlbumOverride(albumKey)?.let { old ->
                        dao.upsertAlbumOverride(old.copy(customCoverPath = null, updatedAt = System.currentTimeMillis()))
                    }
                    oldCoverPath?.let { path ->
                        java.io.File(path).takeIf(java.io.File::isFile)?.delete()
                    }
                    dao.getAllTrackOverrides() to dao.getAllAlbumOverrides()
                }
                trackOverrides = updated.first
                albumOverrides = updated.second
                libraryError = null
            } catch (error: RuntimeException) {
                libraryError = "${tx("Could not restore the original tags", arabicLanguage)}: ${error.message ?: "storage error"}"
            }
        }
    }

    fun updateCategory(entry: MediaEntry, category: SmartCategory) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = PulsePlayDatabase.get(context).playlistDao()
                    val old = dao.getTrackOverride(entry.mediaKey)
                        ?: TrackOverrideEntity(mediaKey = entry.mediaKey, updatedAt = System.currentTimeMillis())
                    dao.upsertTrackOverride(old.copy(categoryOverride = category.name, updatedAt = System.currentTimeMillis()))
                    dao.getAllTrackOverrides()
                }
                trackOverrides = updated
            } catch (error: RuntimeException) {
                libraryError = "${tx("Could not reclassify this track", arabicLanguage)}: ${error.message ?: "storage error"}"
            }
        }
    }

    fun fetchMissingLyrics() {
        if (strictOffline || !lyricsConsent || lyricsFetchJob?.isActive == true) return
        val candidates = songs.toList()
        if (candidates.isEmpty()) return
        lyricsFetchJob = scope.launch {
            lyricsFetchProgress = 0f
            try {
                candidates.forEachIndexed { index, entry ->
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val local = withContext(Dispatchers.IO) {
                        LrcLyrics.discover(context, entry, lyricsTree)
                    }
                    if (local.lines.isEmpty()) {
                        val cached = withContext(Dispatchers.IO) { lyricsFetcher.fetch(entry) }
                        val synced = cached?.syncedLrc
                        if (entry.id == currentEntry?.id && !synced.isNullOrBlank()) {
                            val parsed = LrcLyrics.parse(synced)
                            if (parsed.isNotEmpty()) {
                                val resolved = ResolvedLyrics(parsed, LyricOrigin.SyncedLrc)
                                lyricsCache[entry.id] = resolved
                                lyrics = resolved.lines
                                lyricOrigin = resolved.origin
                            }
                        }
                    }
                    lyricsFetchProgress = (index + 1).toFloat() / candidates.size
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                controllerError = "Could not fetch missing lyrics: ${error.message ?: "request failed"}"
            } finally {
                lyricsFetchProgress = null
                lyricsFetchJob = null
            }
        }
    }

    val deleteFailureMessage = tx("DAWI could not move the selected files to Recently deleted.", arabicLanguage)
    val shareFailureMessage = tx("No app can share these audio tracks.", arabicLanguage)

    fun deleteEntries(entries: List<MediaEntry>) {
        if (entries.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val request = MediaStore.createTrashRequest(
                    context.contentResolver,
                    entries.map(MediaEntry::uri),
                    true,
                )
                trashRequestLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (error: SecurityException) {
                libraryError = deleteFailureMessage
            } catch (error: IllegalArgumentException) {
                libraryError = deleteFailureMessage
            } catch (error: android.content.IntentSender.SendIntentException) {
                libraryError = deleteFailureMessage
            }
        } else {
            scope.launch {
                try {
                    val removed = withContext(Dispatchers.IO) {
                        entries.sumOf { entry ->
                            context.contentResolver.delete(entry.uri, null, null).toLong()
                        }
                    }

                    scanGeneration++
                    if (removed != entries.size.toLong()) libraryError = deleteFailureMessage
                } catch (error: SecurityException) {
                    libraryError = deleteFailureMessage
                } catch (error: IllegalArgumentException) {
                    libraryError = deleteFailureMessage
                }
            }
        }
    }

    fun shareEntries(entries: List<MediaEntry>) {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(entries.map(MediaEntry::uri)))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, tx("Share audio", arabicLanguage)))
        } catch (error: ActivityNotFoundException) {
            libraryError = shareFailureMessage
        } catch (error: SecurityException) {
            libraryError = shareFailureMessage
        }
    }

    fun hideEntries(entries: List<MediaEntry>) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = PulsePlayDatabase.get(context).playlistDao()
                    entries.forEach { entry ->
                        val old = dao.getTrackOverride(entry.mediaKey)
                        dao.upsertTrackOverride(
                            (old ?: TrackOverrideEntity(mediaKey = entry.mediaKey, updatedAt = System.currentTimeMillis()))
                                .copy(isHidden = true, updatedAt = System.currentTimeMillis()),
                        )
                    }
                    dao.getAllTrackOverrides()
                }
                trackOverrides = updated
                libraryError = null
            } catch (error: RuntimeException) {
                libraryError = "Could not hide selected files: ${error.message ?: "storage error"}"
            }
        }
    }

    val permissionGranted = if (selectedTab == LibraryTab.Videos) hasVideoPermission else hasAudioPermission
    BackHandler(
        enabled = showChessCelebration || fullPlayer || currentVideo != null || showSettings || settingsSection != null ||
            showStats || showBedside || openPlaylistId != null || searchOpen || selectedTab != LibraryTab.Songs,
    ) {
        when {
            showChessCelebration -> showChessCelebration = false
            showBedside -> showBedside = false
            currentVideo != null -> currentVideo = null
            fullPlayer -> fullPlayer = false
            settingsSection != null -> settingsSection = null
            showSettings -> showSettings = false
            showStats && showMemories -> {
                showMemories = false
                showDemoMemories = false
            }
            showStats -> showStats = false
            openPlaylistId != null -> openPlaylistId = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            selectedTab != LibraryTab.Songs -> selectedTab = LibraryTab.Songs
        }
    }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = palette.accent,
            onPrimary = palette.onAccent(),
            secondary = palette.secondary,
            onSecondary = palette.secondary.readableOn(),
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
        if (customBackdrop != null) {
            val blurModifier = if (Build.VERSION.SDK_INT >= 31 && backdropBlur > 0) Modifier.blur(backdropBlur.dp) else Modifier
            Image(customBackdrop, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().then(blurModifier))
            if (Build.VERSION.SDK_INT < 31) {
                Box(Modifier.fillMaxSize().background(palette.surface.copy(alpha = 0.16f)))
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = backdropDim / 100f)))
        }
        if (!onboardingComplete) {
            OnboardingScreen(
                state = OnboardingState(firstName, theme),
                callbacks = OnboardingCallbacks(
                    onNameChange = { firstName = it },
                    onThemeChange = ::updateTheme,
                    onComplete = { skip ->
                        if (!skip) preferences.edit().putString("first_name", firstName.trim()).apply()
                        else firstName = ""
                        if (skip) preferences.edit().remove("first_name").apply()
                        preferences.edit().putBoolean("onboarding_complete", true).apply()
                        onboardingComplete = true
                    },
                ),
            )
        } else if (showChessCelebration) {
            ChessCelebrationScreen(
                state = ChessCelebrationState(
                    rank = chessRanks[chessRankIndex],
                    palette = palette,
                    promotion = promotionCelebration,
                ),
                onDismiss = { showChessCelebration = false },
            )
        } else if (currentVideo != null) {
            currentVideo?.let { video ->
                VideoPlayerScreen(entry = video, onClose = { currentVideo = null }, palette = palette)
            }
        } else if (showBedside) {
            BedsideMode(
                state = BedsideState(
                    title = currentEntry?.displayTitle(tx("Nothing playing yet")).orEmpty(),
                    artist = currentEntry?.displayArtist(tx("Unknown artist")).orEmpty(),
                    isPlaying = isPlaying,
                    sleepMinutes = sleepMinutes,
                ),
                callbacks = BedsideCallbacks(
                    onClose = { showBedside = false },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onPrevious = { controller?.seekToPreviousMediaItem() },
                    onNext = { controller?.seekToNextMediaItem() },
                    onSleep = { minutes ->
                        sleepAtEnd = minutes == null
                        sleepMinutes = minutes
                    },
                ),
            )
        } else if (showStats) {
            if (showMemories) {
                val memorySnapshot = if (showDemoMemories) {
                    val demo = MemoriesDemo.build(144)
                    StatsSnapshot(
                        totalListenedMs = demo.totalMinutes * 60_000L,
                        countedPlays = demo.totalSongs,
                        topSongs = listOf(ListeningRow(demo.topSong, 42, 84_000L)),
                        topArtists = listOf(ListeningRow(demo.topArtist, 38, 76_000L)),
                        topAlbums = listOf(ListeningRow(demo.topAlbum, 31, 62_000L)),
                        mostSkipped = emptyList(),
                        heatmap = emptyList(),
                    )
                } else statsRepository.snapshot()
                MemoriesScreen(
                    snapshot = memorySnapshot,
                    unlockMonthly = showDemoMemories || memorySnapshot.countedPlays >= 40,
                    unlockAnnual = showDemoMemories || memorySnapshot.countedPlays >= 300,
                    palette = palette,
                    onBack = {
                        showMemories = false
                        showDemoMemories = false
                        showStats = true
                    },
                )
            } else {
                StatsScreen(
                    repository = statsRepository,
                    palette = palette,
                    onBack = { showStats = false },
                    onMemories = {
                        showDemoMemories = false
                        showMemories = true
                    },
                    onDemoPreview = {
                        showDemoMemories = true
                        showMemories = true
                    },
                )
            }
        } else if (showSettings) {
            SettingsScreen(
                state = SettingsState(
                    section = settingsSection,
                    palette = palette,
                    theme = theme,
                    coverAccent = coverAccent,
                    blurredBackdrop = blurredBackdrop,
                    minAudioSeconds = minAudioSeconds,
                    excludeWhatsApp = excludeWhatsApp,
                    excludeTelegram = excludeTelegram,
                    hideWhatsAppVideos = hideWhatsAppVideos,
                    folderCounts = folderCounts,
                    hiddenFolders = hiddenFolders,
                    overriddenFolders = overriddenFolders,
                    visibleTrackCount = songs.size,
                    hiddenCategories = hiddenCategories,
                    visualizerStyle = visualizerStyle,
                    updateStatus = updateStatus,
                    releaseUrl = latestReleaseUrl,
                    checkingUpdates = checkingUpdates,
                    statsSummary = listeningSummaryLabel(
                        allTrackStats.sumOf { it.totalListenedMs },
                        allTrackStats.sumOf { it.playCount },
                        arabicLanguage,
                    ),
                    lyricsFolderConfigured = !lyricsTree.isNullOrBlank(),
                    lyricsStatus = when {
                        currentEntry == null -> "No track is playing"
                        lyrics.isEmpty() -> "No synced lyrics yet"
                        else -> lyricOrigin.label
                    },
                    arabicLanguage = arabicLanguage,
                    lyricsConsent = lyricsConsent,
                    strictOffline = strictOffline,
                    demoPreview = demoPreview,
                    lyricsFetchProgress = lyricsFetchProgress,
                    selectedAppIcon = selectedAppIcon,
                    syncIconWithTheme = syncIconWithTheme,
                    firstName = firstName,
                    themeMode = themeMode,
                    profileAvatarPath = profileAvatarPath,
                    gender = gender,
                    chessTestMode = chessTestMode,
                    chessRank = chessRanks[chessRankIndex],
                    hasCustomBackdrop = backdropFile.isFile,
                    backdropBlur = backdropBlur,
                    backdropDim = backdropDim,
                    hiddenTracks = (allSongs + allVideos).filter { it.mediaKey in hiddenMediaKeys },
                    reminderFrequency = reminderFrequency,
                ),
                callbacks = SettingsCallbacks(
                    onBack = {
                        if (settingsSection != null) settingsSection = null else showSettings = false
                    },
                    onNavigate = { section ->
                        if (section == SettingsSection.Stats) {
                            showSettings = false
                            showStats = true
                        } else settingsSection = section
                    },
                    onThemeChange = ::updateTheme,
                    onThemeModeChange = { mode ->
                        themeModeName = mode.name
                        preferences.edit().putString("theme_mode", mode.name).apply()
                    },
                    onBlurredBackdropChange = {
                        blurredBackdrop = it
                        preferences.edit().putBoolean("blurred_backdrop", it).apply()
                    },
                    onMinAudioSecondsChange = {
                        minAudioSeconds = it
                        preferences.edit().putInt("min_audio_seconds", it).apply()
                    },
                    onCategoryVisibilityChange = { category, visible ->
                        hiddenCategories = if (visible) hiddenCategories - category.name else hiddenCategories + category.name
                        preferences.edit().putStringSet("hidden_categories", hiddenCategories).apply()
                    },
                    onVisualizerStyleChange = { style ->
                        visualizerStyle = style
                        preferences.edit().putString("visualizer_style", style.name).apply()
                    },
                    onCheckUpdates = {
                        if (strictOffline) {
                            updateStatus = "Disabled by Strict Offline Mode."
                        } else {
                            checkingUpdates = true
                            updateStatus = null
                            latestReleaseUrl = null
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) { requestLatestGithubRelease() }
                                    updateStatus = result.message
                                    latestReleaseUrl = result.url
                                } catch (error: IOException) {
                                    updateStatus = "Could not reach GitHub. Check your connection."
                                } catch (error: org.json.JSONException) {
                                    updateStatus = "GitHub returned invalid release data."
                                } finally {
                                    checkingUpdates = false
                                }
                            }
                        }
                    },
                    onExcludeWhatsAppChange = {
                        excludeWhatsApp = it
                        preferences.edit().putBoolean("exclude_whatsapp", it).apply()
                    },
                    onExcludeTelegramChange = {
                        excludeTelegram = it
                        preferences.edit().putBoolean("exclude_telegram", it).apply()
                    },
                    onHideWhatsAppVideosChange = {
                        hideWhatsAppVideos = it
                        preferences.edit().putBoolean("hide_whatsapp_videos", it).apply()
                    },
                    onFolderVisibilityChange = { folder, visible ->
                        hiddenFolders = if (visible) hiddenFolders - folder else hiddenFolders + folder
                        preferences.edit().putStringSet("hidden_folders", hiddenFolders).apply()
                    },
                    onDisableWhatsAppFilter = {
                        excludeWhatsApp = false
                        preferences.edit().putBoolean("exclude_whatsapp", false).apply()
                    },
                    onSetLyricsFolder = { lyricsFolderPicker.launch(null) },
                    onRescan = { scanGeneration++ },
                    onLoadLyrics = { lyricsPicker.launch(arrayOf("text/plain", "application/octet-stream")) },
                    onArabicLanguageChange = {
                        arabicLanguage = it
                        preferences.edit().putBoolean("arabic", it).apply()
                    },
                    onLyricsConsentChange = { granted ->
                        lyricsConsent = granted
                        preferences.edit().putBoolean("lyrics_consent", granted).apply()
                        if (!granted) lyricsFetchJob?.cancel()
                    },
                    onStrictOfflineChange = { strict ->
                        strictOffline = strict
                        preferences.edit().putBoolean("strict_offline", strict).apply()
                        if (strict) lyricsFetchJob?.cancel()
                    },
                    onDemoPreviewChange = { demo ->
                        demoPreview = demo
                        preferences.edit().putBoolean("memories_demo", demo).apply()
                    },
                    onFetchMissingLyrics = ::fetchMissingLyrics,
                    onCancelLyricsFetch = { lyricsFetchJob?.cancel() },
                    onAppIconChange = { icon ->
                        try {
                            setLauncherIcon(context, icon)
                            selectedAppIcon = icon
                            preferences.edit().putInt("app_icon_index", icon).apply()
                        } catch (error: IllegalArgumentException) {
                            android.widget.Toast.makeText(context, iconChangeFailure, android.widget.Toast.LENGTH_LONG).show()
                        } catch (error: SecurityException) {
                            android.widget.Toast.makeText(context, iconChangeFailure, android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    onSyncIconWithThemeChange = { enabled ->
                        syncIconWithTheme = enabled
                        preferences.edit().putBoolean("sync_icon_theme", enabled).apply()
                        if (enabled) updateTheme(theme)
                    },
                    onFirstNameChange = {
                        firstName = it
                        preferences.edit().putString("first_name", it).apply()
                    },
                    onProfileAvatarPick = { profileAvatarPicker.launch(arrayOf("image/*")) },
                    onGenderChange = { selected ->
                        gender = if (selected == "Female") "Female" else "Male"
                        preferences.edit().putString("profile_gender", gender).apply()
                    },
                    onBuyCoffee = {
                        supportRankPending = false
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/sponsors/AhmedMohamed144")),
                            )
                            supportRankPending = chessTestMode
                        } catch (error: ActivityNotFoundException) {
                            android.widget.Toast.makeText(context, tx("No browser is available to open this link.", arabicLanguage), android.widget.Toast.LENGTH_LONG).show()
                        } catch (error: SecurityException) {
                            android.widget.Toast.makeText(context, tx("No browser is available to open this link.", arabicLanguage), android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    onChessTestModeChange = {
                        chessTestMode = it
                        preferences.edit().putBoolean("chess_test_mode", it).apply()
                    },
                    onShowChessRank = {
                        promotionCelebration = false
                        showSettings = false
                        settingsSection = null
                        showChessCelebration = true
                    },
                    onPickBackdrop = { backdropPicker.launch(arrayOf("image/*")) },
                    onClearBackdrop = {
                        if (backdropFile.exists() && !backdropFile.delete()) {
                            android.widget.Toast.makeText(context, backdropClearFailure, android.widget.Toast.LENGTH_LONG).show()
                        } else backdropGeneration++
                    },
                    onBackdropBlurChange = {
                        backdropBlur = it.coerceIn(0, 25)
                        preferences.edit().putInt("backdrop_blur", backdropBlur).apply()
                    },
                    onBackdropDimChange = {
                        backdropDim = it.coerceIn(20, 85)
                        preferences.edit().putInt("backdrop_dim", backdropDim).apply()
                    },
                    onRestoreHiddenTrack = { entry ->
                        scope.launch {
                            try {
                                val updated = withContext(Dispatchers.IO) {
                                    val dao = PulsePlayDatabase.get(context).playlistDao()
                                    dao.getTrackOverride(entry.mediaKey)?.let {
                                        dao.upsertTrackOverride(it.copy(isHidden = false, updatedAt = System.currentTimeMillis()))
                                    }
                                    dao.getAllTrackOverrides()
                                }
                                trackOverrides = updated
                            } catch (error: RuntimeException) {
                                libraryError = "Could not restore the hidden file: ${error.message ?: "storage error"}"
                            }
                        }
                    },
                    onReminderFrequencyChange = { frequency ->
                        reminderFrequency = frequency
                        preferences.edit().putString("reminder_frequency", frequency).apply()
                        if (
                            frequency != "off" &&
                            Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                ),
            )
        } else Column(Modifier.fillMaxSize()) {
            AnimatedContent(targetState = fullPlayer, label = "library and player") { playerOpen ->
                if (playerOpen) {
                    NowPlayingScreen(
                        state = NowPlayingState(
                            entry = currentResolvedEntry,
                            isPlaying = isPlaying,
                            playbackPosition = playbackPosition,
                            durationMs = durationMs,
                            audioSessionId = audioSessionId,
                            theme = theme,
                            isLightMode = isLightMode,
                            coverAccent = coverAccent,
                            blurredBackdrop = blurredBackdrop,
                            queue = activeQueue,
                            isFavorite = currentFavorite,
                            category = currentCategory,
                            visualizerStyle = visualizerStyle,
                            abLoopStartMs = currentBookmark?.abLoopStartMs,
                            abLoopEndMs = currentBookmark?.abLoopEndMs,
                            speed = playbackSpeed,
                            pitchSemitones = pitchSemitones,
                            linkPitchToSpeed = linkPitchToSpeed,
                            sleepMinutes = sleepMinutes,
                        ),
                        lyricsState = NowPlayingLyricsState(
                            lines = lyrics,
                            origin = lyricOrigin,
                            folderConfigured = !lyricsTree.isNullOrBlank(),
                        ),
                        callbacks = NowPlayingCallbacks(
                            onClose = { fullPlayer = false },
                            onAccent = { coverAccent = it },
                            onBlurBackdrop = {
                                blurredBackdrop = it
                                preferences.edit().putBoolean("blurred_backdrop", it).apply()
                            },
                            onTheme = ::updateTheme,
                            onVisualizerStyleChange = { style ->
                                visualizerStyle = style
                                preferences.edit().putString("visualizer_style", style.name).apply()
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
                            onSpeed = { speed ->
                                applySpeedPitch(speed, pitchSemitones, linkPitchToSpeed)
                            },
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
                                    controller?.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), playbackPosition.value)
                                }
                            },
                            onLoadLyrics = {
                                lyricsPicker.launch(arrayOf("text/plain", "application/octet-stream"))
                            },
                            onSetLyricsFolder = { lyricsFolderPicker.launch(null) },
                            onFavorite = { favorite ->
                                currentEntry?.let { entry ->
                                    scope.launch(Dispatchers.IO) {
                                        playlistRepository.setFavorite(entry, favorite)
                                        allTrackStats = PulsePlayDatabase.get(context).playlistDao().getAllTrackStats()
                                    }
                                }
                                currentFavorite = favorite
                            },
                            onSaveLyrics = { source ->
                                val entry = currentEntry
                                val parsed = LrcLyrics.parseManual(source)
                                if (entry == null || parsed.isEmpty()) {
                                    controllerError = "There is no valid lyric text to save."
                                } else {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                LrcLyrics.saveManual(context, entry.id, source)
                                                PulsePlayDatabase.get(context).playlistDao().insertLyricsCache(
                                                    LyricsCacheEntity(
                                                        mediaKey = entry.mediaKey,
                                                        queryHash = "",
                                                        source = "manual",
                                                        syncedLrc = source.takeIf { parsed.all { line -> line.timeMs >= 0L } },
                                                        plainLyrics = source.takeUnless { parsed.all { line -> line.timeMs >= 0L } },
                                                        matchScore = 1f,
                                                        fetchedAt = System.currentTimeMillis(),
                                                        isNegative = false,
                                                    ),
                                                )
                                            }
                                            lyricsCache[entry.id] = ResolvedLyrics(parsed, LyricOrigin.Manual)
                                            lyricBadges = lyricBadges + (
                                                entry.id to if (parsed.all { it.timeMs >= 0L }) "SYNCED" else "LYRICS"
                                            )
                                            lyrics = parsed
                                            lyricOrigin = LyricOrigin.Manual
                                            controllerError = null
                                        } catch (error: IOException) {
                                            controllerError = "Could not save lyrics: ${error.message ?: "file unavailable"}"
                                        } catch (error: SecurityException) {
                                            controllerError = "DAWI could not save lyrics for this track."
                                        } catch (error: android.database.SQLException) {
                                            controllerError = "The lyrics could not be saved to the local database."
                                        }
                                    }
                                }
                            },
                            onDeleteLyrics = {
                                val entry = currentEntry
                                if (entry != null) {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                val localFile = java.io.File(context.filesDir, "lyrics/${entry.id}.lrc")
                                                if (localFile.exists() && !localFile.delete()) {
                                                    throw IOException("The manual lyric file could not be removed.")
                                                }
                                                PulsePlayDatabase.get(context).playlistDao().deleteManualLyrics(entry.mediaKey)
                                            }
                                            lyricsCache.remove(entry.id)
                                            val restored = withContext(Dispatchers.IO) {
                                                LrcLyrics.discover(context, entry, lyricsTree)
                                            }
                                            lyrics = restored.lines
                                            lyricOrigin = restored.origin
                                            lyricBadges = if (restored.lines.isEmpty()) {
                                                lyricBadges - entry.id
                                            } else {
                                                lyricBadges + (
                                                    entry.id to if (restored.lines.all { it.timeMs >= 0L }) "SYNCED" else "LYRICS"
                                                )
                                            }
                                            controllerError = null
                                        } catch (error: IOException) {
                                            controllerError = "Could not reset lyrics: ${error.message ?: "file unavailable"}"
                                        } catch (error: SecurityException) {
                                            controllerError = "DAWI could not reset the local lyrics."
                                        } catch (error: android.database.SQLException) {
                                            controllerError = "The lyrics could not be reset in the local database."
                                        }
                                    }
                                }
                            },
                            onShareQuote = { quote ->
                                try {
                                    shareLyricQuoteCard(
                                        context,
                                        currentEntry?.title.orEmpty(),
                                        quote,
                                        palette.primary,
                                        palette.secondary,
                                        tx("Share quote", arabicLanguage),
                                    )
                                    controllerError = null
                                } catch (error: IOException) {
                                    controllerError = "Could not create the lyric quote card: ${error.message ?: "storage unavailable"}"
                                } catch (error: SecurityException) {
                                    controllerError = "DAWI could not share the lyric quote card."
                                } catch (error: ActivityNotFoundException) {
                                    controllerError = "No app is available to share the lyric quote card."
                                }
                            },
                            onSetAbLoop = { startMs, endMs ->
                                val entry = currentEntry
                                if (entry != null && startMs != null && endMs != null && endMs <= startMs) {
                                    controllerError = "The loop end must be after its start."
                                } else if (entry != null) {
                                    scope.launch {
                                        try {
                                            val bookmark = TrackBookmarkEntity(
                                                mediaKey = entry.mediaKey,
                                                resumePositionMs = playbackPosition.value,
                                                abLoopStartMs = startMs,
                                                abLoopEndMs = endMs,
                                                updatedAt = System.currentTimeMillis(),
                                            )
                                            withContext(Dispatchers.IO) {
                                                PulsePlayDatabase.get(context).playlistDao().upsertTrackBookmark(bookmark)
                                            }
                                            currentBookmark = bookmark
                                            controllerError = null
                                        } catch (error: android.database.SQLException) {
                                            controllerError = "The Quran loop could not be saved."
                                        }
                                    }
                                }
                            },
                            onSpeedPitch = ::applySpeedPitch,
                            onAddToPlaylist = { entry ->
                                pendingPlaylistEntries = listOf(entry)
                                showPlaylistPicker = true
                            },
                            onPlayNext = ::queueNext,
                            onShareTrack = { entry -> shareEntries(listOf(entry)) },
                            onSaveTrackTags = ::saveTrackTags,
                            onRestoreTrack = ::restoreTrack,
                            onRingtone = ::applyRingtone,
                            onBedside = { showBedside = true },
                            onHideTrack = { entry -> hideEntries(listOf(entry)) },
                            onGoToArtist = { artist ->
                                fullPlayer = false
                                selectedTab = LibraryTab.Artists
                                pendingCollection = artist
                            },
                            onGoToAlbum = { album ->
                                fullPlayer = false
                                selectedTab = LibraryTab.Albums
                                pendingCollection = album
                            },
                            onReclassify = ::updateCategory,
                            onDeleteTrack = { entry -> deleteEntries(listOf(entry)) },
                        ),
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        LibraryHeader(
                            state = LibraryHeaderState(
                                searchOpen = searchOpen,
                                query = searchQuery,
                                isPlaying = isPlaying,
                                firstName = firstName,
                                arabic = arabicLanguage,
                                palette = palette,
                            ),
                            callbacks = LibraryHeaderCallbacks(
                                onSearchToggle = {
                                searchOpen = !searchOpen
                                if (!searchOpen) searchQuery = ""
                            },
                                onQueryChange = { searchQuery = it },
                                onSettings = {
                                settingsSection = null
                                showSettings = true
                            },
                                onStats = {
                                showMemories = false
                                showStats = true
                            },
                            ),
                        )
                        if (!homeBannerDismissed) {
                            val bannerTitle = if (currentResolvedEntry != null) tx("Pick up where you left off") else tx("Your music, one tap away")
                            val bannerMessage = currentResolvedEntry?.let {
                                "${it.displayTitle(tx("Untitled media"))} · ${it.displayArtist(tx("Unknown artist"))}"
                            } ?: tx("DAWI only reads media stored on this device.")
                            HomeBanner(
                                state = HomeBannerState(
                                    title = bannerTitle,
                                    message = bannerMessage,
                                    action = when {
                                        currentResolvedEntry != null -> "Open player"
                                        !permissionGranted -> "Allow media access"
                                        songs.isEmpty() -> "Rescan Library"
                                        else -> "Play your music"
                                    },
                                    palette = palette,
                                ),
                                callbacks = HomeBannerCallbacks(
                                    onAction = {
                                        when {
                                            currentResolvedEntry != null -> fullPlayer = true
                                            !permissionGranted -> mediaPermissionLauncher.launch(
                                                (listOfNotNull(audioPermission, videoPermission, selectedVideoPermission)).distinct().toTypedArray(),
                                            )
                                            songs.isNotEmpty() -> playQueue(songs, 0)
                                            else -> scanGeneration++
                                        }
                                    },
                                    onDismiss = {
                                        homeBannerDismissed = true
                                        preferences.edit().putBoolean("home_banner_dismissed", true).apply()
                                    },
                                ),
                            )
                        }
                        LibraryTabs(selected = selectedTab, onSelect = { selectedTab = it }, palette = palette)
                        if (selectedTab == LibraryTab.Playlists) {
                            PlaylistScreen(
                                state = PlaylistScreenState(
                                    modifier = Modifier.weight(1f),
                                    playlists = playlists,
                                    previews = playlistPreviews,
                                    summaries = playlistSummaries,
                                    selectedPlaylist = playlists.firstOrNull { it.id == openPlaylistId },
                                    tracks = playlistTracks,
                                    errorMessage = playlistError,
                                    palette = palette,
                                    smartPlaylists = smartPlaylists,
                                    trackPreviews = playlistTrackPreviews,
                                    quranSuggestions = quranSuggestions.takeIf {
                                        playlists.none { playlist -> playlist.name.equals("قرآنيات", ignoreCase = true) }
                                    }.orEmpty(),
                                    localSongs = songs,
                                    playlistCovers = playlistCoverPaths,
                                ),
                                callbacks = PlaylistScreenCallbacks(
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
                                    onOpenSmart = { smart ->
                                        if (smart.tracks.isNotEmpty()) playQueue(smart.tracks, 0)
                                    },
                                    onCreateQuran = { entries ->
                                        val existing = playlists.firstOrNull { it.name.equals("قرآنيات", ignoreCase = true) }
                                        if (existing == null) createPlaylist("قرآنيات", entries)
                                        else addToPlaylist(existing.id, entries)
                                    },
                                    onBeamImported = { result ->
                                        createPlaylist(result.manifest.playlistName, result.orderedEntries, result.coverBytes)
                                        playlistError = null
                                    },
                                ),
                            )
                        } else {
                            LibraryScreen(
                                modifier = Modifier.weight(1f),
                                state = LibraryScreenState(
                                    tab = selectedTab,
                                    songs = songs.filter { entry ->
                                        mediaCategories[entry.id]?.name !in hiddenCategories
                                    },
                                    videos = videos,
                                    query = searchQuery,
                                    hasPermission = permissionGranted,
                                    errorMessage = libraryError ?: controllerError,
                                    targetPlaylistId = addTargetPlaylistId,
                                    palette = palette,
                                    mediaCategories = mediaCategories,
                                    lyricBadges = lyricBadges,
                                    speed = playbackSpeed,
                                    pitch = pitchSemitones,
                                    sleepMinutes = sleepMinutes,
                                    linkPitchToSpeed = linkPitchToSpeed,
                                    initialCollection = pendingCollection,
                                ),
                                callbacks = LibraryScreenCallbacks(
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
                                    onPlayNextSelected = { entries ->
                                        entries.asReversed().forEach(::queueNext)
                                    },
                                    onShareSelected = ::shareEntries,
                                    onHideSelected = ::hideEntries,
                                    onDeleteSelected = ::deleteEntries,
                                    onShareTrack = { entry -> shareEntries(listOf(entry)) },
                                    onSaveTrackTags = ::saveTrackTags,
                                    onRestoreTrack = ::restoreTrack,
                                    onSpeedPitch = ::applySpeedPitch,
                                    onRingtone = ::applyRingtone,
                                    onSleep = { minutes ->
                                        sleepAtEnd = minutes == null
                                        sleepMinutes = minutes
                                    },
                                    onBedside = { showBedside = true },
                                    onHideTrack = { entry -> hideEntries(listOf(entry)) },
                                    onReclassify = ::updateCategory,
                                    onConsumeInitialCollection = { pendingCollection = null },
                                ),
                            )
                        }
                        MiniPlayer(
                            state = MiniPlayerState(currentResolvedEntry, isPlaying, playbackPosition, durationMs, theme, coverAccent, isLightMode),
                            callbacks = MiniPlayerCallbacks(
                                onOpen = { fullPlayer = true },
                                onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                                onNext = { controller?.seekToNextMediaItem() },
                                onSwipeTrack = { forward -> if (forward) controller?.seekToNextMediaItem() else controller?.seekToPreviousMediaItem() },
                            ),
                        )
                    }
                }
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

private data class MiniPlayerState(
    val entry: MediaEntry?,
    val playing: Boolean,
    val playbackPosition: PlaybackPositionState,
    val durationMs: Long,
    val theme: PulseTheme,
    val coverAccent: Color,
    val isLightMode: Boolean,
)

private data class MiniPlayerCallbacks(
    val onOpen: () -> Unit,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onSwipeTrack: (Boolean) -> Unit,
)

@Composable
private fun MiniPlayer(
    state: MiniPlayerState,
    callbacks: MiniPlayerCallbacks,
) {
    val entry = state.entry
    val playing = state.playing
    val positionMs = state.playbackPosition.value
    val durationMs = state.durationMs
    val theme = state.theme
    val coverAccent = state.coverAccent
    val onOpen = callbacks.onOpen
    val onPlayPause = callbacks.onPlayPause
    val onNext = callbacks.onNext
    val onSwipeTrack = callbacks.onSwipeTrack
    val palette = pulsePalette(theme, coverAccent, state.isLightMode)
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
