@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.dawi.player.library.LocalMediaRepository
import com.dawi.player.library.LibraryFilter
import com.dawi.player.library.MediaEntry
import com.dawi.player.library.passesLibrary
import com.dawi.player.data.PlaylistEntity
import com.dawi.player.data.LivePlaylistTrack
import com.dawi.player.data.PlaylistRepository
import com.dawi.player.data.PlaylistCategory
import com.dawi.player.data.PlaylistCoverStyle
import com.dawi.player.data.PlaylistTrackEntity
import com.dawi.player.data.DawiDatabase
import com.dawi.player.data.DawiBackupManager
import com.dawi.player.data.TrackStatsEntity
import com.dawi.player.data.LyricsCacheEntity
import com.dawi.player.data.TrackBookmarkEntity
import com.dawi.player.data.TrackOverrideEntity
import com.dawi.player.library.SmartCategory
import com.dawi.player.library.SmartClassifier
import com.dawi.player.data.SmartPlaylistRules
import com.dawi.player.data.StatsSnapshot
import com.dawi.player.data.ListeningRow
import com.dawi.player.ui.SmartPlaylist
import com.dawi.player.data.StatsRepository
import com.dawi.player.stats.MemoriesDemo
import com.dawi.player.playback.LyricLine
import com.dawi.player.playback.LrcLyrics
import com.dawi.player.playback.LyricOrigin
import com.dawi.player.playback.ResolvedLyrics
import com.dawi.player.playback.PlaybackService
import com.dawi.player.DeepLinkRequest
import com.dawi.player.DeepLinkTarget
import com.dawi.player.widget.DawiWidgetProvider
import com.dawi.player.widget.WidgetStateStore
import com.dawi.player.playback.PlaybackAudioSession
import com.dawi.player.playback.VolumeBooster
import com.dawi.player.playback.PlaybackTuningRules
import com.dawi.player.playback.PlaybackTuningStore
import com.dawi.player.playback.AudioEnergySample
import com.dawi.player.playback.AudioEnergySmoother
import com.dawi.player.playback.PlaybackAudioEnergy
import com.dawi.player.playback.AudioOutputMonitor
import com.dawi.player.playback.PlaybackSessionRules
import com.dawi.player.playback.PlaybackSessionStore
import com.dawi.player.playback.MediaSearchMatcher
import com.dawi.player.playback.MediaSearchResult
import com.dawi.player.playback.SearchPlaylist
import com.dawi.player.playback.SearchTrack
import com.dawi.player.playback.LyricsFetcher
import com.dawi.player.notifications.InactivityReminderScheduler
import com.dawi.player.ui.theme.PulseTheme
import com.dawi.player.ui.theme.pulsePalette
import com.dawi.player.ui.theme.readableOn
import com.dawi.player.ui.theme.ThemePreviewCard
import com.dawi.player.ui.theme.ThemeMode
import com.dawi.player.ui.PlaybackPositionState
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
import com.dawi.player.data.AlbumOverrideEntity

private fun android.content.Context.activityOrNull(): android.app.Activity? {
    var current: android.content.Context = this
    while (true) {
        if (current is android.app.Activity) return current
        if (current !is android.content.ContextWrapper) return null
        val base = current.baseContext
        if (base === current) return null
        current = base
    }
}

private fun saveProfileAvatar(context: android.content.Context, uri: Uri): String {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(uri) ?: throw IOException(context.getString(R.string.profile_image_open_failed))
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException(context.getString(R.string.profile_image_invalid))

    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 512) sampleSize *= 2
    val imageStream = resolver.openInputStream(uri) ?: throw IOException(context.getString(R.string.profile_image_open_failed))
    val decoded = imageStream.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    } ?: throw IOException(context.getString(R.string.profile_image_decode_failed))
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
            throw IOException(context.getString(R.string.profile_image_encode_failed))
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

@Composable
private fun VolumeBoostPill(
    percent: Int,
    palette: com.dawi.player.ui.theme.PulsePalette,
    onPercentChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface.copy(alpha = 0.96f))
            .padding(start = 16.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.volume_boost), color = palette.textPrimary, fontSize = 12.sp)
        Spacer(Modifier.size(8.dp))
        Text("${percent}%", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Slider(
            value = percent.toFloat(),
            onValueChange = { onPercentChange(it.roundToInt().coerceIn(100, 300)) },
            valueRange = 100f..300f,
            modifier = Modifier.width(128.dp).height(32.dp).padding(horizontal = 8.dp),
        )
        TextButton(onClick = onReset) {
            Text(stringResource(R.string.reset), color = palette.accent, fontSize = 12.sp)
        }
    }
}

private fun requestLatestGithubRelease(context: android.content.Context): ReleaseCheckResult {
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
                    ReleaseCheckResult(context.getString(R.string.update_no_tag))
                } else {
                    val url = release.optString("html_url")
                    val parsedUrl = android.net.Uri.parse(url)
                    val safeUrl = url.takeIf {
                        parsedUrl.scheme == "https" &&
                            parsedUrl.host == "github.com" &&
                            parsedUrl.path?.startsWith("/AhmedMohamed144/DAWI-Player/releases/") == true
                    }
                    val comparison = compareReleaseVersions(tag, com.dawi.player.BuildConfig.VERSION_NAME)
                    val message = when {
                        comparison == null -> context.getString(R.string.update_latest_release, tag)
                        comparison > 0 -> context.getString(R.string.update_available, tag)
                        comparison == 0 -> context.getString(R.string.update_up_to_date, tag)
                        else -> context.getString(R.string.update_newer_installed, tag)
                    }
                    ReleaseCheckResult(message, safeUrl)
                }
            }
            403 -> ReleaseCheckResult(context.getString(R.string.update_http_403))
            404 -> ReleaseCheckResult(context.getString(R.string.update_no_release))
            else -> ReleaseCheckResult(context.getString(R.string.update_http_error, status))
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

private fun MediaEntry.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .apply {
                    val artwork = customCoverPath ?: albumCoverPath
                    if (artwork != null && java.io.File(artwork).isFile) {
                        setArtworkUri(Uri.fromFile(java.io.File(artwork)))
                    }
                }
                .build(),
        )
        .build()

@Composable
fun DawiApp(
    deepLink: DeepLinkRequest? = null,
    onDeepLinkConsumed: (DeepLinkRequest) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioRouteEvent by AudioOutputMonitor.events.collectAsState()
    DisposableEffect(context) {
        val callback = AudioOutputMonitor.register(context)
        onDispose { AudioOutputMonitor.unregister(context, callback) }
    }
    val volumeBoostOverlay by VolumeBooster.overlayState.collectAsState()
    LaunchedEffect(volumeBoostOverlay.visible, volumeBoostOverlay.generation) {
        if (volumeBoostOverlay.visible) {
            delay(3_000L)
            VolumeBooster.hideOverlay()
        }
    }
    val preferences = remember(context) {
        context.getSharedPreferences("pulseplay_settings", android.content.Context.MODE_PRIVATE)
    }
    var backupSummary by remember { mutableStateOf<String?>(null) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    val backupCreateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val summary = DawiBackupManager.export(context, uri)
                    backupSummary = context.getString(
                        R.string.backup_item_count_summary,
                        summary.playlists,
                        summary.tracks,
                        summary.favorites,
                        summary.listeningRecords,
                    )
                    backupStatus = context.getString(R.string.backup_export_success)
                } catch (error: IOException) {
                    android.util.Log.e("DawiBackup", "Could not write the selected backup document.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                } catch (error: SecurityException) {
                    android.util.Log.e("DawiBackup", "The selected backup document is not writable.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                } catch (error: org.json.JSONException) {
                    android.util.Log.e("DawiBackup", "Could not encode the DAWI backup.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                } catch (error: android.database.sqlite.SQLiteException) {
                    android.util.Log.e("DawiBackup", "Could not read DAWI data for backup.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                } catch (error: IllegalStateException) {
                    android.util.Log.e("DawiBackup", "DAWI data is not available for backup.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                }
            }
        }
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val summary = DawiBackupManager.restore(context, uri)
                    backupSummary = context.getString(
                        R.string.backup_item_count_summary,
                        summary.playlists,
                        summary.tracks,
                        summary.favorites,
                        summary.listeningRecords,
                    )
                    backupStatus = context.getString(R.string.backup_restore_success)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                    val restoredPreferences = context.getSharedPreferences("pulseplay_settings", android.content.Context.MODE_PRIVATE)
                    try {
                        setLauncherIcon(context, restoredPreferences.getInt("app_icon_index", 1))
                    } catch (error: IllegalArgumentException) {
                        android.util.Log.w("DawiBackup", "Restored launcher icon could not be applied.", error)
                    } catch (error: SecurityException) {
                        android.util.Log.w("DawiBackup", "Restored launcher icon could not be applied.", error)
                    }
                    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                        androidx.core.os.LocaleListCompat.forLanguageTags(
                            restoredPreferences.getString("app_locale", "en") ?: "en",
                        ),
                    )
                    context.activityOrNull()?.recreate()
                } catch (error: IOException) {
                    android.util.Log.e("DawiBackup", "Could not read the selected backup document.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: SecurityException) {
                    android.util.Log.e("DawiBackup", "The selected backup document is not readable.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: org.json.JSONException) {
                    android.util.Log.e("DawiBackup", "The selected document is not a supported DAWI backup.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: android.database.sqlite.SQLiteException) {
                    android.util.Log.e("DawiBackup", "Could not restore DAWI database records.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                } catch (error: IllegalStateException) {
                    android.util.Log.e("DawiBackup", "DAWI data could not be restored.", error)
                    backupStatus = context.getString(R.string.backup_operation_failed)
                    android.widget.Toast.makeText(context, backupStatus, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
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
    LaunchedEffect(showSettings, settingsSection) {
        if (showSettings && settingsSection == SettingsSection.Backup && backupSummary == null) {
            try {
                val summary = DawiBackupManager.summary(context)
                backupSummary = context.getString(
                    R.string.backup_item_count_summary,
                    summary.playlists,
                    summary.tracks,
                    summary.favorites,
                    summary.listeningRecords,
                )
            } catch (error: android.database.sqlite.SQLiteException) {
                android.util.Log.e("DawiBackup", "Could not summarize DAWI data.", error)
                backupStatus = context.getString(R.string.backup_operation_failed)
            } catch (error: IllegalStateException) {
                android.util.Log.e("DawiBackup", "DAWI data is not available.", error)
                backupStatus = context.getString(R.string.backup_operation_failed)
            }
        }
    }
    var showStats by remember { mutableStateOf(false) }
    var showMemories by remember { mutableStateOf(false) }
    var showDemoMemories by remember { mutableStateOf(false) }
    var memoriesSnapshot by remember { mutableStateOf<StatsSnapshot?>(null) }
    var memoriesLoadFailed by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistError by remember { mutableStateOf<String?>(null) }
    var createPlaylistCategory by remember { mutableStateOf(PlaylistCategory.MUSIC) }
    var createPlaylistCoverStyle by remember { mutableStateOf(PlaylistCoverStyle.MUSIC) }
    var createPlaylistCoverUri by remember { mutableStateOf<Uri?>(null) }
    val createPlaylistCoverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> createPlaylistCoverUri = uri }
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
    var selectedAppIcon by remember {
        mutableIntStateOf(
            preferences.getInt("app_icon_index", 1)
                .takeIf { it in 1..LauncherIconManager.ICON_COUNT } ?: 1,
        )
    }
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
    val playbackTuning by PlaybackTuningStore.observe(context).collectAsState()
    val playbackSpeed = playbackTuning.speed
    val linkPitchToSpeed = playbackTuning.linkPitchToSpeed
    var pendingCollection by remember { mutableStateOf<String?>(null) }
    var showBedside by remember { mutableStateOf(false) }
    var pendingRingtone by remember { mutableStateOf<Pair<MediaEntry, Int>?>(null) }
    var reminderFrequency by remember { mutableStateOf(preferences.getString("reminder_frequency", "off") ?: "off") }
    var arabicLanguage by remember { mutableStateOf(preferences.getBoolean("arabic", false)) }
    var localeTag by remember {
        val appliedLocale = androidx.appcompat.app.AppCompatDelegate
            .getApplicationLocales()
            .toLanguageTags()
            .substringBefore(',')
        mutableStateOf(appliedLocale.ifBlank { preferences.getString("app_locale", "en") ?: "en" })
    }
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
    val backdropSaveFailure = stringResource(R.string.could_not_save_this_backdrop)
    val backdropAccessFailure = stringResource(R.string.dawi_could_not_access_the_selected_image)
    val backdropClearFailure = stringResource(R.string.could_not_clear_the_custom_backdrop)
    val iconChangeFailure = stringResource(R.string.could_not_change_the_app_icon_please_try_again)
    var addTargetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var openPlaylistId by remember { mutableStateOf<Long?>(null) }
    var playlistTracks by remember { mutableStateOf<List<PlaylistTrackEntity>>(emptyList()) }
    var pendingDeleteEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var confirmedDeleteEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    val visualizerEnergy = remember { mutableStateOf(AudioEnergySample()) }
    val visualizerSmoother = remember { AudioEnergySmoother() }
    LaunchedEffect(isPlaying) {
        while (true) {
            visualizerEnergy.value = visualizerSmoother.update(PlaybackAudioEnergy.snapshot(), isPlaying)
            delay(33L)
        }
    }
    val playbackPosition = remember { PlaybackPositionState() }
    var durationMs by remember { mutableLongStateOf(0L) }
    var allSongs by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var allVideos by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var currentEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var currentFavorite by remember { mutableStateOf(false) }
    var activeQueue by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var sessionRestoreComplete by remember { mutableStateOf(false) }
    var staleMediaIdsFromScan by remember { mutableStateOf<Set<Long>>(emptySet()) }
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
    var audioScanSucceeded by remember { mutableStateOf(false) }
    var controllerError by remember { mutableStateOf<String?>(null) }
    val playlistRepository = remember(context) {
        PlaylistRepository(DawiDatabase.get(context))
    }
    val statsRepository = remember(context) { StatsRepository(context) }
    LaunchedEffect(showMemories, showDemoMemories, statsRepository) {
        if (!showMemories) {
            memoriesSnapshot = null
            memoriesLoadFailed = false
            return@LaunchedEffect
        }
        memoriesLoadFailed = false
        if (showDemoMemories) {
            val demo = MemoriesDemo.build(144)
            memoriesSnapshot = StatsSnapshot(
                totalListenedMs = demo.totalMinutes * 60_000L,
                countedPlays = demo.totalSongs,
                topSongs = listOf(ListeningRow(demo.topSong, 42, 84_000L)),
                topArtists = listOf(ListeningRow(demo.topArtist, 38, 76_000L)),
                topAlbums = listOf(ListeningRow(demo.topAlbum, 31, 62_000L)),
                mostSkipped = emptyList(),
                heatmap = emptyList(),
            )
        } else {
            try {
                memoriesSnapshot = withContext(Dispatchers.IO) { statsRepository.snapshot() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: android.database.sqlite.SQLiteException) {
                android.util.Log.e("DAWI_STATS", "Could not load listening memories.", error)
                memoriesLoadFailed = true
            } catch (error: IllegalStateException) {
                android.util.Log.e("DAWI_STATS", "Listening memories are unavailable.", error)
                memoriesLoadFailed = true
            }
        }
    }
    var allTrackStats by remember { mutableStateOf<List<TrackStatsEntity>>(emptyList()) }
    var currentBookmark by remember { mutableStateOf<TrackBookmarkEntity?>(null) }
    val playlists by playlistRepository.observePlaylists().collectAsState(initial = emptyList())
    val favoriteStats by playlistRepository.observeFavorites().collectAsState(initial = emptyList())
    var playlistsLoaded by remember { mutableStateOf(false) }
    var playlistContentsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(playlistRepository) {
        playlistRepository.observePlaylists().first()
        playlistsLoaded = true
    }
    var playlistPreviews by remember { mutableStateOf<Map<Long, MediaEntry>>(emptyMap()) }
    var playlistTrackPreviews by remember { mutableStateOf<Map<Long, List<String>>>(emptyMap()) }
    var playlistSearchTrackIds by remember { mutableStateOf<Map<Long, List<Long>>>(emptyMap()) }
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
    LaunchedEffect(playlistRepository) {
        playlistRepository.observePlaylistSummaries().collect { rows ->
            playlistSummaries = rows.associate { row ->
                row.playlistId to PlaylistSummary(row.trackCount, row.totalDurationMs)
            }
        }
    }
    LaunchedEffect(playlists) {
        playlistContentsLoaded = false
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
        playlistSearchTrackIds = playlistContents.associate { (playlistId, entries) ->
            playlistId to entries.map(PlaylistTrackEntity::mediaId)
        }
        groupedPlaylistMediaIds = playlistContents.flatMap { (_, entries) -> entries.map(PlaylistTrackEntity::mediaId) }.toSet()
        playlistContentsLoaded = true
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
            val icon = LauncherIconManager.iconIndexForTheme(selected)
            runCatching { setLauncherIcon(context, icon) }
                .onFailure { android.util.Log.w("DawiApp", "Launcher icon sync failed.", it) }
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
            glassy = false,
        )
        while (isActive && isPlaying) {
            delay(15_000L)
            WidgetStateStore.updatePlayback(
                context = context,
                playing = isPlaying,
                positionMs = playbackPosition.value,
                durationMs = durationMs,
            )
        }
    }
    val pitchSemitones = PlaybackTuningRules.semitonesForRatio(playbackTuning.pitch)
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
                    android.widget.Toast.makeText(context, context.getString(R.string.could_not_save_this_profile_photo), android.widget.Toast.LENGTH_LONG).show()
                } catch (error: SecurityException) {
                    android.widget.Toast.makeText(context, context.getString(R.string.dawi_could_not_access_the_selected_image), android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            libraryError = context.getString(R.string.allow_notifications_in_android_settings_to_receive_inactivity_reminders)
        }
    }
    val trashRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            confirmedDeleteEntries = pendingDeleteEntries
            libraryError = null
        }
        pendingDeleteEntries = emptyList()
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
                libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
            } catch (error: IllegalArgumentException) {
                libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
            } catch (error: RuntimeException) {
                libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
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
                        controllerError = context.getString(R.string.no_timestamped_lyrics)
                    } else {
                        currentEntry?.let { entry ->
                            withContext(Dispatchers.IO) {
                                LrcLyrics.saveManual(context, entry.id, source)
                                DawiDatabase.get(context).playlistDao().insertLyricsCache(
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
                    controllerError = "${context.getString(R.string.lyrics_file_read_failed)}: ${error.message ?: context.getString(R.string.fallback_file_unavailable)}"
                } catch (error: SecurityException) {
                    controllerError = context.getString(R.string.lyrics_file_access_denied)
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
                controllerError = context.getString(R.string.lyrics_folder_access_denied)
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
        audioScanSucceeded = false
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
                    ).filter(repository::isAccessible)
                }
                allSongs = scannedSongs
                val staleIds = withContext(Dispatchers.IO) {
                    val removedIds = playlistRepository.pruneOrphanedTracks(
                        scannedSongs.map { entry -> LivePlaylistTrack(entry.id, entry.uri.toString()) },
                    )
                    playlistRepository.seedTrackStats(scannedSongs)
                    val dao = DawiDatabase.get(context).playlistDao()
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
                    removedIds
                }
                staleMediaIdsFromScan = staleIds
                audioScanSucceeded = true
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
            libraryError = context.getString(R.string.media_access_denied)
        } catch (error: IllegalArgumentException) {
            libraryError = "${context.getString(R.string.media_library_read_failed)}: ${error.message ?: context.getString(R.string.fallback_invalid_media_query)}"
        } catch (error: IllegalStateException) {
            libraryError = "${context.getString(R.string.media_library_read_failed)}: ${error.message ?: context.getString(R.string.fallback_media_provider_unavailable)}"
        } finally {
            libraryScanComplete = true
        }
    }
    LaunchedEffect(currentEntry?.mediaKey, favoriteStats) {
        val mediaKey = currentEntry?.mediaKey
        currentFavorite = mediaKey != null && favoriteStats.any { it.mediaKey == mediaKey }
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
            controllerError = "${context.getString(R.string.local_lyrics_read_failed)}: ${error.message ?: context.getString(R.string.fallback_file_unavailable)}"
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        } catch (error: SecurityException) {
            controllerError = context.getString(R.string.local_lyrics_access_denied)
            ResolvedLyrics(emptyList(), LyricOrigin.None)
        } catch (error: IllegalArgumentException) {
            controllerError = "${context.getString(R.string.lyrics_folder_read_failed)}: ${error.message ?: context.getString(R.string.fallback_invalid_folder)}"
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
    LaunchedEffect(controller, audioScanSucceeded, allSongs, scanGeneration) {
        val player = controller
        if (player == null || !audioScanSucceeded || sessionRestoreComplete) return@LaunchedEffect
        if (player.mediaItemCount > 0) {
            activeQueue = (0 until player.mediaItemCount).mapNotNull { index ->
                allSongs.firstOrNull { it.id.toString() == player.getMediaItemAt(index).mediaId }
            }
            currentEntry = allSongs.firstOrNull { it.id.toString() == player.currentMediaItem?.mediaId }
            sessionRestoreComplete = true
            return@LaunchedEffect
        }
        val savedSession = PlaybackSessionStore.read(context)
        val restoredQueue = PlaybackSessionRules.resolveQueue(
            savedTrackId = savedSession.trackId?.takeIf { id ->
                allSongs.any { it.id.toString() == id && it.uri.toString() == savedSession.trackUri }
            },
            savedQueueIds = savedSession.queueIds,
            savedIndex = savedSession.index,
            savedPositionMs = savedSession.positionMs,
            availableIds = allSongs.mapTo(mutableSetOf()) { it.id.toString() },
        )
        val queue = restoredQueue?.mediaIds?.mapNotNull { mediaId ->
            allSongs.firstOrNull { it.id.toString() == mediaId }
        } ?: allSongs.firstOrNull()?.let(::listOf).orEmpty()
        if (queue.isNotEmpty()) {
            val selectedIndex = restoredQueue?.startIndex ?: 0
            val positionMs = PlaybackSessionRules.startPositionMs(
                isColdStartRestore = restoredQueue != null,
                savedPositionMs = restoredQueue?.startPositionMs ?: 0L,
            )
            activeQueue = queue
            currentEntry = queue.getOrNull(selectedIndex) ?: queue.first()
            playbackPosition.value = positionMs
            player.setMediaItems(
                queue.map(MediaEntry::toMediaItem),
                selectedIndex.coerceIn(queue.indices),
                positionMs,
            )
            player.repeatMode = savedSession.repeatMode
            player.shuffleModeEnabled = savedSession.shuffleModeEnabled
            player.prepare()
        } else {
            activeQueue = emptyList()
            currentEntry = null
        }
        sessionRestoreComplete = true
    }
    LaunchedEffect(currentEntry?.mediaKey, controller) {
        val entry = currentEntry
        if (entry == null) {
            currentBookmark = null
        } else {
            currentBookmark = null
            val bookmark = withContext(Dispatchers.IO) {
                DawiDatabase.get(context).playlistDao().getTrackBookmark(entry.mediaKey)
            }
            currentBookmark = bookmark
        }
    }
    DisposableEffect(controllerFuture) {
        controllerFuture.addListener(
            {
                try {
                    controller = controllerFuture.get()
                    controllerError = null
                } catch (error: Exception) {
                    controllerError = "${context.getString(R.string.playback_start_failed)}: ${error.message ?: context.getString(R.string.fallback_media3_unavailable)}"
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
                controllerError = "${context.getString(R.string.playback_failed)}: ${error.message ?: context.getString(R.string.fallback_unsupported_media)}"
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

    LaunchedEffect(controller, staleMediaIdsFromScan, allSongs) {
        val player = controller ?: return@LaunchedEffect
        val staleIds = staleMediaIdsFromScan
        if (staleIds.isEmpty()) return@LaunchedEffect
        activeQueue = activeQueue.filterNot { it.id in staleIds }
        val staleIndexes = (0 until player.mediaItemCount)
            .filter { player.getMediaItemAt(it).mediaId.toLongOrNull() in staleIds }
            .asReversed()
        staleIndexes.forEach(player::removeMediaItem)
        if (player.mediaItemCount == 0) {
            val fallback = allSongs.firstOrNull()
            if (fallback == null) {
                player.stop()
                player.clearMediaItems()
                currentEntry = null
            } else {
                activeQueue = listOf(fallback)
                currentEntry = fallback
                playbackPosition.value = 0L
                player.setMediaItems(listOf(fallback.toMediaItem()), 0, 0L)
                player.prepare()
            }
        }
        staleMediaIdsFromScan = emptySet()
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
                    DawiDatabase.get(context).playlistDao().upsertTrackBookmark(bookmark)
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
            libraryError = "${context.getString(R.string.could_not_update_reminders)}: ${error.message ?: context.getString(R.string.fallback_scheduler_error)}"
        }
    }

    fun applySpeedPitch(speed: Float, semitones: Float, linked: Boolean) {
        PlaybackTuningStore.update(context, PlaybackTuningRules.tuning(speed, semitones, linked))
    }

    fun syncFavoriteWithSession(favorite: Boolean) {
        val player = controller ?: return
        val future = player.sendCustomCommand(
            SessionCommand(PlaybackService.ACTION_SET_FAVORITE, android.os.Bundle.EMPTY),
            android.os.Bundle().apply { putBoolean(PlaybackService.EXTRA_FAVORITE, favorite) },
        )
        future.addListener(
            {
                try {
                    val result = future.get()
                    if (result.resultCode != androidx.media3.session.SessionResult.RESULT_SUCCESS) {
                        controllerError = context.getString(R.string.favorite_sync_failed)
                    }
                } catch (error: Exception) {
                    controllerError = "${context.getString(R.string.favorite_sync_failed_detail)}: ${error.message ?: context.getString(R.string.fallback_media_session_unavailable)}"
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun playQueue(entries: List<MediaEntry>, startIndex: Int) {
        val selectedEntry = entries.getOrNull(startIndex) ?: return
        val player = controller
        if (
            player != null &&
            player.currentMediaItem?.mediaId == selectedEntry.id.toString() &&
            player.currentMediaItemIndex == startIndex &&
            activeQueue.map(MediaEntry::id) == entries.map(MediaEntry::id)
        ) {
            currentEntry = selectedEntry
            controllerError = null
            player.seekTo(PlaybackSessionRules.startPositionMs(isColdStartRestore = false, savedPositionMs = 0L))
            if (!player.isPlaying) player.play()
            return
        }
        activeQueue = entries
        currentEntry = selectedEntry
        val mediaItems = entries.map(MediaEntry::toMediaItem)

        player?.apply {
            controllerError = null
            setMediaItems(
                mediaItems,
                startIndex.coerceIn(mediaItems.indices),
                PlaybackSessionRules.startPositionMs(isColdStartRestore = false, savedPositionMs = 0L),
            )
            prepare()
            play()
        } ?: run {
            controllerError = context.getString(R.string.service_connecting)
        }
    }

    fun loadMiniPlayerTarget(startPlayback: Boolean) {
        val player = controller ?: run {
            controllerError = context.getString(R.string.playback_connecting)
            return
        }
        if (player.mediaItemCount > 0) {
            if (startPlayback) player.play()
            return
        }
        val savedSession = PlaybackSessionStore.read(context)
        val availableIds = allSongs.mapTo(mutableSetOf()) { it.id.toString() }
        val restored = PlaybackSessionRules.resolveQueue(
            savedTrackId = savedSession.trackId?.takeIf { id ->
                allSongs.any { it.id.toString() == id && it.uri.toString() == savedSession.trackUri }
            },
            savedQueueIds = savedSession.queueIds,
            savedIndex = savedSession.index,
            savedPositionMs = savedSession.positionMs,
            availableIds = availableIds,
        )
        val queue = restored?.mediaIds?.mapNotNull { id -> allSongs.firstOrNull { it.id.toString() == id } }
            ?: PlaybackSessionRules.targetForMiniPlayer(
                activeTrackId = currentEntry?.id?.toString(),
                restoredTrackId = savedSession.trackId?.takeIf(availableIds::contains),
                libraryTrackIds = allSongs.map { it.id.toString() },
            )?.let { id -> allSongs.filter { it.id.toString() == id } }
            .orEmpty()
        if (queue.isEmpty()) {
            controllerError = context.getString(R.string.no_local_track)
            return
        }
        val index = restored?.startIndex ?: 0
        val position = PlaybackSessionRules.startPositionMs(restored != null, restored?.startPositionMs ?: 0L)
        activeQueue = queue
        currentEntry = queue.getOrNull(index) ?: queue.first()
        player.setMediaItems(queue.map(MediaEntry::toMediaItem), index.coerceIn(queue.indices), position)
        player.repeatMode = savedSession.repeatMode
        player.shuffleModeEnabled = savedSession.shuffleModeEnabled
        player.prepare()
        if (startPlayback) player.play()
    }

    fun removeDeletedEntries(entries: List<MediaEntry>) {
        if (entries.isEmpty()) return
        val deletedIds = entries.mapTo(mutableSetOf(), MediaEntry::id)
        val deletedKeys = entries.mapTo(mutableSetOf()) { it.mediaKey }
        allSongs = allSongs.filterNot { it.id in deletedIds }
        allTrackStats = allTrackStats.filterNot { it.mediaKey in deletedKeys }
        currentFavorite = if (currentEntry?.id?.let(deletedIds::contains) == true) false else currentFavorite
        activeQueue = activeQueue.filterNot { it.id in deletedIds }
        controller?.let { player ->
            val removeIndexes = (0 until player.mediaItemCount)
                .filter { player.getMediaItemAt(it).mediaId.toLongOrNull() in deletedIds }
                .asReversed()
            removeIndexes.forEach(player::removeMediaItem)
            if (player.mediaItemCount == 0) {
                val fallback = allSongs.firstOrNull()
                if (fallback == null) {
                    player.stop()
                    player.clearMediaItems()
                    currentEntry = null
                } else {
                    activeQueue = listOf(fallback)
                    currentEntry = fallback
                    player.setMediaItems(listOf(fallback.toMediaItem()), 0, 0L)
                    player.prepare()
                }
                playbackPosition.value = 0L
                durationMs = 0L
                isPlaying = false
            }
        }
        if (controller == null && currentEntry?.id?.let(deletedIds::contains) == true) {
            val fallback = allSongs.firstOrNull()
            activeQueue = listOfNotNull(fallback)
            currentEntry = fallback
            playbackPosition.value = 0L
            durationMs = fallback?.durationMs ?: 0L
            isPlaying = false
        }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    entries.forEach { entry -> playlistRepository.removeDeletedTrack(entry.id) }
                }
                trackOverrides = withContext(Dispatchers.IO) {
                    DawiDatabase.get(context).playlistDao().getAllTrackOverrides()
                }
                scanGeneration++
                DawiWidgetProvider.refreshAll(context)
            } catch (error: RuntimeException) {
                libraryError = "${context.getString(R.string.track_cleanup_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
            }
        }
    }

    LaunchedEffect(confirmedDeleteEntries) {
        if (confirmedDeleteEntries.isNotEmpty()) {
            removeDeletedEntries(confirmedDeleteEntries)
            confirmedDeleteEntries = emptyList()
        }
    }

    fun queueNext(entry: MediaEntry) {
        val player = controller
        if (player == null) {
            controllerError = context.getString(R.string.playback_connecting)
            return
        }
        if (player.mediaItemCount == 0) {
            playQueue(listOf(entry), 0)
            return
        }
        val item = entry.toMediaItem()
        val insertAt = (player.currentMediaItemIndex + 1).coerceIn(0, activeQueue.size)
        player.addMediaItem(insertAt, item)
        activeQueue = activeQueue.toMutableList().apply { add(insertAt, entry) }
        controllerError = null
    }

    LaunchedEffect(deepLink, playlists, playlistSearchTrackIds, playlistsLoaded, playlistContentsLoaded, favoriteStats, songs, allSongs, mediaCategories, controller, libraryScanComplete, hasAudioPermission, onboardingComplete) {
        val request = deepLink ?: return@LaunchedEffect
        if (!onboardingComplete) return@LaunchedEffect
        if (request.target is DeepLinkTarget.NowPlaying &&
            (controller == null || (hasAudioPermission && (!libraryScanComplete || !sessionRestoreComplete)))
        ) return@LaunchedEffect
        if (request.target !is DeepLinkTarget.NowPlaying) {
            showSettings = false
            fullPlayer = false
        }
        when (val target = request.target) {
            DeepLinkTarget.NowPlaying -> {
                showSettings = false
                loadMiniPlayerTarget(startPlayback = false)
                fullPlayer = true
                onDeepLinkConsumed(request)
            }
            is DeepLinkTarget.Playlist -> {
                if (!playlistsLoaded) return@LaunchedEffect
                val playlist = playlists.firstOrNull { it.id.toString() == target.value }
                    ?: playlists.firstOrNull { it.name.equals(target.value, ignoreCase = true) }
                if (playlist == null) {
                    playlistError = context.getString(R.string.could_not_find_that_playlist)
                    selectedTab = LibraryTab.Playlists
                } else {
                    selectedTab = LibraryTab.Playlists
                    openPlaylistId = playlist.id
                    showSettings = false
                }
                onDeepLinkConsumed(request)
            }
            is DeepLinkTarget.Search -> {
                if (!hasAudioPermission || !libraryScanComplete || !playlistsLoaded || !playlistContentsLoaded ||
                    mediaCategories.size < allSongs.size || controller == null
                ) return@LaunchedEffect
                val player = controller ?: return@LaunchedEffect
                val searchTracks = songs.map { entry ->
                    SearchTrack(
                        id = entry.id,
                        title = entry.title,
                        artist = entry.artist,
                        album = entry.album,
                        isQuran = mediaCategories[entry.id] == SmartCategory.QURAN,
                    )
                }
                val searchPlaylists = playlists.map { playlist ->
                    SearchPlaylist(
                        id = playlist.id,
                        name = playlist.name,
                        trackIds = playlistSearchTrackIds[playlist.id].orEmpty().filter { id ->
                            songs.any { it.id == id }
                        },
                    )
                }
                when (val result = MediaSearchMatcher.match(
                    query = target.query,
                    tracks = searchTracks,
                    playlists = searchPlaylists,
                    favoriteIds = favoriteStats.mapNotNull { it.mediaKey.toLongOrNull() },
                )) {
                    is MediaSearchResult.Play -> {
                        val entries = result.trackIds.mapNotNull { id -> songs.firstOrNull { it.id == id } }
                        if (entries.isEmpty()) {
                            controllerError = context.getString(R.string.could_not_find_that_track)
                        } else {
                            selectedTab = LibraryTab.Songs
                            openPlaylistId = null
                            player.shuffleModeEnabled = result.shuffle
                            playQueue(entries, result.startIndex.coerceIn(entries.indices))
                        }
                    }
                    is MediaSearchResult.OpenPlaylist -> {
                        selectedTab = LibraryTab.Playlists
                        openPlaylistId = result.playlistId
                    }
                    MediaSearchResult.OpenPlaylistsTab -> {
                        selectedTab = LibraryTab.Playlists
                        openPlaylistId = null
                    }
                    MediaSearchResult.None -> {
                        controllerError = context.getString(R.string.could_not_find_that_track)
                    }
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
                    controllerError = context.getString(if (surahLink) R.string.could_not_find_that_surah else R.string.could_not_find_that_track)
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
        category: PlaylistCategory = PlaylistCategory.MUSIC,
        coverStyle: PlaylistCoverStyle = PlaylistCoverStyle.MUSIC,
        coverUri: Uri? = null,
    ) {
        scope.launch {
            try {
                val playlistId = withContext(Dispatchers.IO) {
                    playlistRepository.createPlaylist(name, category, coverStyle).also { id ->
                        if (entries.isNotEmpty()) playlistRepository.addTracks(id, entries)
                        val path = when {
                            coverBytes != null -> CustomCoverStore.save(context, "playlist-$id", coverBytes)
                            coverUri != null -> CustomCoverStore.save(context, "playlist-$id", coverUri)
                            else -> null
                        }
                        if (path != null) {
                            DawiDatabase.get(context).playlistDao().upsertAlbumOverride(
                                AlbumOverrideEntity("playlist:$id", path, System.currentTimeMillis()),
                            )
                        }
                    }
                }
                if (coverBytes != null || coverUri != null) {
                    albumOverrides = withContext(Dispatchers.IO) {
                        DawiDatabase.get(context).playlistDao().getAllAlbumOverrides()
                    }
                }
                openPlaylistId = playlistId
                playlistError = null
                pendingPlaylistEntries = emptyList()
                groupedPlaylistMediaIds = groupedPlaylistMediaIds + entries.map(MediaEntry::id)
            } catch (error: IllegalArgumentException) {
                playlistError = error.message ?: context.getString(R.string.enter_playlist_name)
            } catch (error: RuntimeException) {
                playlistError = "${context.getString(R.string.playlist_save_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                playlistError = "${context.getString(R.string.playlist_save_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                playlistError = "${context.getString(R.string.playlist_add_tracks_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                libraryError = context.getString(R.string.open_system_settings_to_allow_dawi_to_change_audio_settings)
            } catch (error: SecurityException) {
                pendingRingtone = null
                libraryError = context.getString(R.string.open_system_settings_to_allow_dawi_to_change_audio_settings)
            }
            return
        }
        try {
            RingtoneManager.setActualDefaultRingtoneUri(context, type, entry.uri)
            libraryError = null
        } catch (error: SecurityException) {
            libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
        } catch (error: IllegalArgumentException) {
            libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
        } catch (error: RuntimeException) {
            libraryError = context.getString(R.string.dawi_could_not_set_the_selected_ringtone)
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
                    val dao = DawiDatabase.get(context).playlistDao()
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
                libraryError = "${context.getString(R.string.could_not_save_track_tags_or_cover)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
            }
        }
    }

    fun restoreTrack(entry: MediaEntry) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = DawiDatabase.get(context).playlistDao()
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
                libraryError = "${context.getString(R.string.could_not_restore_the_original_tags)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
            }
        }
    }

    fun updateCategory(entry: MediaEntry, category: SmartCategory) {
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val dao = DawiDatabase.get(context).playlistDao()
                    val old = dao.getTrackOverride(entry.mediaKey)
                        ?: TrackOverrideEntity(mediaKey = entry.mediaKey, updatedAt = System.currentTimeMillis())
                    dao.upsertTrackOverride(old.copy(categoryOverride = category.name, updatedAt = System.currentTimeMillis()))
                    dao.getAllTrackOverrides()
                }
                trackOverrides = updated
            } catch (error: RuntimeException) {
                libraryError = "${context.getString(R.string.could_not_reclassify_this_track)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                controllerError = "${context.getString(R.string.lyrics_fetch_failed)}: ${error.message ?: context.getString(R.string.fallback_request_failed)}"
            } finally {
                lyricsFetchProgress = null
                lyricsFetchJob = null
            }
        }
    }

    val deleteFailureMessage = stringResource(R.string.dawi_could_not_move_the_selected_files_to_recently_deleted)
    val shareFailureMessage = stringResource(R.string.no_app_can_share_these_audio_tracks)

    fun deleteEntries(entries: List<MediaEntry>) {
        if (entries.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                pendingDeleteEntries = entries
                val request = MediaStore.createTrashRequest(
                    context.contentResolver,
                    entries.map(MediaEntry::uri),
                    true,
                )
                trashRequestLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (error: SecurityException) {
                pendingDeleteEntries = emptyList()
                libraryError = deleteFailureMessage
            } catch (error: IllegalArgumentException) {
                pendingDeleteEntries = emptyList()
                libraryError = deleteFailureMessage
            } catch (error: android.content.IntentSender.SendIntentException) {
                pendingDeleteEntries = emptyList()
                libraryError = deleteFailureMessage
            }
        } else {
            scope.launch {
                try {
                    val removedEntries = withContext(Dispatchers.IO) {
                        entries.filter { entry ->
                            context.contentResolver.delete(entry.uri, null, null) > 0
                        }
                    }
                    removeDeletedEntries(removedEntries)
                    if (removedEntries.size != entries.size) libraryError = deleteFailureMessage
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
            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_audio)))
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
                    val dao = DawiDatabase.get(context).playlistDao()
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
                libraryError = "${context.getString(R.string.hide_files_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.elevated,
            surfaceContainerHighest = palette.elevated,
            surfaceBright = palette.elevated,
            surfaceDim = palette.surface,
            surfaceTint = palette.accent,
            inverseSurface = palette.textPrimary,
            inverseOnSurface = palette.background,
            outline = palette.textMuted,
            outlineVariant = palette.elevated,
        ),
    ) {
        CompositionLocalProvider(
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
                state = OnboardingState(firstName, theme, gender),
                callbacks = OnboardingCallbacks(
                    onNameChange = { firstName = it },
                    onThemeChange = ::updateTheme,
                    onGenderChange = { selected ->
                        gender = selected ?: "Male"
                        preferences.edit().putString("profile_gender", gender).apply()
                    },
                    onComplete = { skip ->
                        if (!skip) preferences.edit().putString("first_name", firstName.trim()).apply()
                        else firstName = ""
                        if (skip) preferences.edit().remove("first_name").apply()
                        preferences.edit().putBoolean("onboarding_complete", true).apply()
                        onboardingComplete = true
                    },
                    onRestoreBackup = {
                        backupRestoreLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream"))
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
                VideoPlayerScreen(
                    entry = video,
                    videos = allVideos,
                    onVideoSelected = { currentVideo = it },
                    onClose = { currentVideo = null },
                    palette = palette,
                )
            }
        } else if (showBedside) {
            BedsideMode(
                state = BedsideState(
                    title = currentEntry?.displayTitle(stringResource(R.string.nothing_playing_yet)).orEmpty(),
                    artist = currentEntry?.displayArtist(stringResource(R.string.unknown_artist)).orEmpty(),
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
                val memorySnapshot = memoriesSnapshot
                if (memorySnapshot == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (memoriesLoadFailed) {
                            Text(stringResource(R.string.fallback_storage_error), color = palette.textMuted)
                        } else {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }
                } else {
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
                }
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
                    ),
                    lyricsFolderConfigured = !lyricsTree.isNullOrBlank(),
                    lyricsStatus = when {
                        currentEntry == null -> context.getString(R.string.no_track_is_playing)
                        lyrics.isEmpty() -> context.getString(R.string.no_synced_lyrics_yet)
                        else -> context.getString(lyricOriginLabelRes(lyricOrigin))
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
                    localeTag = localeTag,
                    backupSummary = backupSummary,
                    backupStatus = backupStatus,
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
                            updateStatus = context.getString(R.string.disabled_strict_offline_period)
                        } else {
                            checkingUpdates = true
                            updateStatus = null
                            latestReleaseUrl = null
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) { requestLatestGithubRelease(context) }
                                    updateStatus = result.message
                                    latestReleaseUrl = result.url
                                } catch (error: IOException) {
                                    updateStatus = context.getString(R.string.update_network_error)
                                } catch (error: org.json.JSONException) {
                                    updateStatus = context.getString(R.string.update_invalid_data)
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
                    onLocaleChange = { tag ->
                        localeTag = tag
                        arabicLanguage = tag == "ar"
                        preferences.edit()
                            .putString("app_locale", tag)
                            .putBoolean("arabic", tag == "ar")
                            .apply()
                        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                            androidx.core.os.LocaleListCompat.forLanguageTags(tag),
                        )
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
                            android.widget.Toast.makeText(context, context.getString(R.string.no_browser_is_available_to_open_this_link), android.widget.Toast.LENGTH_LONG).show()
                        } catch (error: SecurityException) {
                            android.widget.Toast.makeText(context, context.getString(R.string.no_browser_is_available_to_open_this_link), android.widget.Toast.LENGTH_LONG).show()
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
                                    val dao = DawiDatabase.get(context).playlistDao()
                                    dao.getTrackOverride(entry.mediaKey)?.let {
                                        dao.upsertTrackOverride(it.copy(isHidden = false, updatedAt = System.currentTimeMillis()))
                                    }
                                    dao.getAllTrackOverrides()
                                }
                                trackOverrides = updated
                            } catch (error: RuntimeException) {
                                libraryError = "${context.getString(R.string.hidden_file_restore_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                    onCreateBackup = { backupCreateLauncher.launch("DAWI-backup.json") },
                    onRestoreBackup = {
                        backupRestoreLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream"))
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
                            visualizerEnergy = visualizerEnergy,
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
                                val items = reordered.map { it.toMediaItem() }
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
                                        allTrackStats = DawiDatabase.get(context).playlistDao().getAllTrackStats()
                                    }
                                }
                                currentFavorite = favorite
                                syncFavoriteWithSession(favorite)
                            },
                            onSaveLyrics = { source ->
                                val entry = currentEntry
                                val parsed = LrcLyrics.parseManual(source)
                                if (entry == null || parsed.isEmpty()) {
                                    controllerError = context.getString(R.string.no_valid_lyric_text)
                                } else {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                LrcLyrics.saveManual(context, entry.id, source)
                                                DawiDatabase.get(context).playlistDao().insertLyricsCache(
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
                                            controllerError = "${context.getString(R.string.lyrics_save_failed)}: ${error.message ?: context.getString(R.string.fallback_file_unavailable)}"
                                        } catch (error: SecurityException) {
                                            controllerError = context.getString(R.string.lyrics_save_denied)
                                        } catch (error: android.database.SQLException) {
                                            controllerError = context.getString(R.string.lyrics_db_save_failed)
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
                                                    throw IOException(context.getString(R.string.manual_lyric_remove_failed))
                                                }
                                                DawiDatabase.get(context).playlistDao().deleteManualLyrics(entry.mediaKey)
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
                                            controllerError = "${context.getString(R.string.lyrics_reset_failed)}: ${error.message ?: context.getString(R.string.fallback_file_unavailable)}"
                                        } catch (error: SecurityException) {
                                            controllerError = context.getString(R.string.lyrics_reset_denied)
                                        } catch (error: android.database.SQLException) {
                                            controllerError = context.getString(R.string.lyrics_db_reset_failed)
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
                                        context.getString(R.string.share_quote),
                                    )
                                    controllerError = null
                                } catch (error: IOException) {
                                    controllerError = "${context.getString(R.string.quote_card_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_unavailable)}"
                                } catch (error: SecurityException) {
                                    controllerError = context.getString(R.string.quote_card_share_denied)
                                } catch (error: ActivityNotFoundException) {
                                    controllerError = context.getString(R.string.quote_card_no_app)
                                }
                            },
                            onSetAbLoop = { startMs, endMs ->
                                val entry = currentEntry
                                if (entry != null && startMs != null && endMs != null && endMs <= startMs) {
                                    controllerError = context.getString(R.string.loop_end_before_start)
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
                                                DawiDatabase.get(context).playlistDao().upsertTrackBookmark(bookmark)
                                            }
                                            currentBookmark = bookmark
                                            controllerError = null
                                        } catch (error: android.database.SQLException) {
                                            controllerError = context.getString(R.string.quran_loop_save_failed)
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
                            val bannerTitle = if (currentResolvedEntry != null) stringResource(R.string.pick_up_where_you_left_off) else stringResource(R.string.your_music_one_tap_away)
                            val bannerMessage = currentResolvedEntry?.let {
                                stringResource(R.string.banner_media_format, it.displayTitle(stringResource(R.string.untitled_media)), it.displayArtist(stringResource(R.string.unknown_artist)))
                            } ?: stringResource(R.string.dawi_only_reads_media_stored_on_this_device)
                            HomeBanner(
                                state = HomeBannerState(
                                    title = bannerTitle,
                                    message = bannerMessage,
                                    action = stringResource(when {
                                        currentResolvedEntry != null -> R.string.open_player
                                        !permissionGranted -> R.string.allow_media_access
                                        songs.isEmpty() -> R.string.rescan_library
                                        else -> R.string.play_your_music
                                    }),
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
                                    speed = playbackSpeed,
                                ),
                                callbacks = PlaylistScreenCallbacks(
                                    onCreate = { name, category, coverStyle, coverUri ->
                                        createPlaylist(
                                            name = name,
                                            entries = emptyList(),
                                            category = category,
                                            coverStyle = coverStyle,
                                            coverUri = coverUri,
                                        )
                                    },
                                    onUpdatePlaylist = { playlist, clearCover ->
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    val dao = DawiDatabase.get(context).playlistDao()
                                                    playlistRepository.updatePlaylist(playlist)
                                                    if (clearCover) dao.deleteAlbumOverride("playlist:${playlist.id}")
                                                }
                                                albumOverrides = withContext(Dispatchers.IO) {
                                                    DawiDatabase.get(context).playlistDao().getAllAlbumOverrides()
                                                }
                                            } catch (error: RuntimeException) {
                                                playlistError = "${context.getString(R.string.playlist_save_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
                                            }
                                        }
                                    },
                                    onSetPlaylistCover = { playlistId, uri ->
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    val path = CustomCoverStore.save(context, "playlist-$playlistId", uri)
                                                    DawiDatabase.get(context).playlistDao().upsertAlbumOverride(
                                                        AlbumOverrideEntity("playlist:$playlistId", path, System.currentTimeMillis()),
                                                    )
                                                }
                                                albumOverrides = withContext(Dispatchers.IO) {
                                                    DawiDatabase.get(context).playlistDao().getAllAlbumOverrides()
                                                }
                                            } catch (error: Exception) {
                                                if (error is CancellationException) throw error
                                                playlistError = "${context.getString(R.string.playlist_save_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
                                            }
                                        }
                                    },
                                    onSeekBy = { offset ->
                                        controller?.let { player ->
                                            player.seekTo((player.currentPosition + offset).coerceIn(0L, player.duration.coerceAtLeast(0L)))
                                        }
                                    },
                                    onSpeedChange = { applySpeedPitch(it, pitchSemitones, linkPitchToSpeed) },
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
                                                playlistError = "${context.getString(R.string.playlist_delete_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                                                    playlistError = "${context.getString(R.string.playlist_reorder_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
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
                                                    playlistError = "${context.getString(R.string.playlist_remove_track_failed)}: ${error.message ?: context.getString(R.string.fallback_storage_error)}"
                                                }
                                            }
                                        }
                                    },
                                    onDeleteFromDevice = { entry -> deleteEntries(listOf(entry)) },
                                    onOpenSmart = { smart ->
                                        if (smart.tracks.isNotEmpty()) playQueue(smart.tracks, 0)
                                    },
                                    onCreateQuran = { entries ->
                                        val existing = playlists.firstOrNull { it.name.equals("قرآنيات", ignoreCase = true) }
                                        if (existing == null) {
                                            createPlaylist(
                                                name = "قرآنيات",
                                                entries = entries,
                                                category = PlaylistCategory.QURAN,
                                                coverStyle = PlaylistCoverStyle.QURAN,
                                            )
                                        } else {
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    playlistRepository.updatePlaylist(
                                                        existing.copy(
                                                            category = PlaylistCategory.QURAN.key,
                                                            coverStyle = PlaylistCoverStyle.QURAN.key,
                                                        ),
                                                    )
                                                }
                                                addToPlaylist(existing.id, entries)
                                            }
                                        }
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
                                onOpen = {
                                    loadMiniPlayerTarget(startPlayback = false)
                                    fullPlayer = true
                                },
                                onPlayPause = {
                                    val player = controller
                                    if (player == null) {
                                        controllerError = context.getString(R.string.playback_connecting)
                                    } else if (player.mediaItemCount == 0) {
                                        loadMiniPlayerTarget(startPlayback = true)
                                    } else if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                },
                                onNext = { controller?.seekToNextMediaItem() },
                                onSwipeTrack = { forward -> if (forward) controller?.seekToNextMediaItem() else controller?.seekToPreviousMediaItem() },
                            ),
                        )
                    }
                }
            }
        }
        if (volumeBoostOverlay.visible) {
            VolumeBoostPill(
                percent = volumeBoostOverlay.percent,
                palette = palette,
                onPercentChange = { VolumeBooster.set(context, it) },
                onReset = { VolumeBooster.set(context, 100) },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
            )
        }
        AudioOutputOverlay(audioRouteEvent, palette)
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
                createPlaylistCategory = PlaylistCategory.MUSIC
                createPlaylistCoverStyle = PlaylistCoverStyle.MUSIC
                createPlaylistCoverUri = null
            },
        )
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text(stringResource(R.string.new_playlist)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        label = { Text(stringResource(R.string.playlist_name)) },
                        singleLine = true,
                    )
                    Text(stringResource(R.string.playlist_category), color = palette.textMuted)
                    PlaylistCategoryOptions(createPlaylistCategory, palette) {
                        createPlaylistCategory = it
                        createPlaylistCoverStyle = it.coverStyle()
                    }
                    Text(stringResource(R.string.playlist_cover), color = palette.textMuted)
                    PlaylistCoverStyleOptions(createPlaylistCoverStyle, palette) {
                        createPlaylistCoverStyle = it
                        createPlaylistCoverUri = null
                    }
                    TextButton(onClick = { createPlaylistCoverPicker.launch(arrayOf("image/*")) }) {
                        Text(
                            stringResource(
                                if (createPlaylistCoverUri == null) R.string.choose_playlist_photo else R.string.playlist_photo_selected,
                            ),
                        )
                    }
                    if (playlistError != null) {
                        Text(playlistError!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        createPlaylist(
                            name = playlistName,
                            entries = pendingPlaylistEntries,
                            category = createPlaylistCategory,
                            coverStyle = createPlaylistCoverStyle,
                            coverUri = createPlaylistCoverUri,
                        )
                        showCreatePlaylist = false
                        playlistName = ""
                        createPlaylistCategory = PlaylistCategory.MUSIC
                        createPlaylistCoverStyle = PlaylistCoverStyle.MUSIC
                        createPlaylistCoverUri = null
                    },
                    enabled = playlistName.isNotBlank(),
                ) { Text(stringResource(R.string.create)) }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text(stringResource(R.string.cancel)) } },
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
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(palette.elevated)) {
                    Artwork(entry, Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        entry?.displayTitle(stringResource(R.string.untitled_media)) ?: stringResource(R.string.nothing_playing_yet),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                    )
                    Text(entry?.displayArtist(stringResource(R.string.unknown_artist)) ?: stringResource(R.string.choose_a_local_track), color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(textDirection = TextDirection.ContentOrLtr))
                }
                IconButton(onClick = onPlayPause) {
                    Icon(if (playing) androidx.compose.material.icons.Icons.Rounded.Pause else androidx.compose.material.icons.Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (playing) R.string.pause else R.string.play), tint = palette.primary)
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.next_track), tint = palette.textPrimary)
                }
                }
            }
        }
    }
}

