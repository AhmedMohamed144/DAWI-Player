package com.dawi.player.ui

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawi.player.ui.theme.Ink
import com.dawi.player.ui.theme.PulsePalette
import com.dawi.player.ui.theme.PulseTheme
import com.dawi.player.ui.theme.pulsePalette
import com.dawi.player.ui.theme.ThemeMode
import kotlin.math.roundToInt
import com.dawi.player.BuildConfig
import com.dawi.player.R
import com.dawi.player.library.MediaEntry
import com.dawi.player.library.SmartCategory

private const val SUPPORT_URL = "https://github.com/sponsors/AhmedMohamed144"

enum class SettingsSection(val title: String, val titleRes: Int) {
    Profile("Profile", R.string.profile),
    Appearance("Appearance & Themes", R.string.appearance_themes),
    Library("Library & Filters", R.string.library_filters_2),
    Lyrics("Lyrics", R.string.lyrics),
    Playback("Playback", R.string.playback),
    Stats("Stats & Memories", R.string.stats_memories),
    Notifications("Notifications", R.string.notifications),
    Backup("Backup & Privacy", R.string.backup_privacy),
    Language("Language & About", R.string.language_about),
}

private data class SettingsSearchEntry(
    val section: SettingsSection,
    val keywords: List<String>,
)

private val settingsSearchRegistry = listOf(
    SettingsSearchEntry(SettingsSection.Profile, listOf("Profile", "profile", "avatar", "display name", "gender", "الملف الشخصي", "الاسم", "الصورة")),
    SettingsSearchEntry(SettingsSection.Appearance, listOf("Appearance & Themes", "المظهر والسمات", "appearance", "themes", "theme", "cover glow", "artwork", "المظهر", "السمات", "السمة", "الغلاف")),
    SettingsSearchEntry(SettingsSection.Library, listOf("Library & Filters", "المكتبة والفلاتر", "library", "filters", "folders", "duration", "whatsapp", "telegram", "المكتبة", "الفلاتر", "المجلدات", "المدة", "واتساب")),
    SettingsSearchEntry(SettingsSection.Lyrics, listOf("Lyrics", "الكلمات", "lyrics", "lrc", "folder", "الكلمات", "مجلد")),
    SettingsSearchEntry(SettingsSection.Playback, listOf("Playback", "التشغيل", "playback", "player", "audio", "التشغيل", "المشغل", "الصوت")),
    SettingsSearchEntry(SettingsSection.Stats, listOf("Stats & Memories", "الإحصاءات والذكريات", "stats", "memories", "listening", "الإحصاءات", "الذكريات", "الاستماع")),
    SettingsSearchEntry(SettingsSection.Notifications, listOf("Notifications", "الإشعارات", "reminders", "notifications", "تذكيرات", "تنبيهات")),
    SettingsSearchEntry(SettingsSection.Backup, listOf("Backup & Privacy", "النسخ الاحتياطي والخصوصية", "backup", "privacy", "offline", "النسخ الاحتياطي", "الخصوصية", "دون اتصال")),
    SettingsSearchEntry(SettingsSection.Language, listOf("Language & About", "اللغة وحول التطبيق", "language", "about", "english", "arabic", "اللغة", "حول", "العربية", "الإنجليزية")),
)

data class SettingsState(
    val section: SettingsSection?,
    val palette: PulsePalette,
    val theme: PulseTheme,
    val coverAccent: Color,
    val blurredBackdrop: Boolean,
    val minAudioSeconds: Int,
    val excludeWhatsApp: Boolean,
    val excludeTelegram: Boolean,
    val hideWhatsAppVideos: Boolean,
    val folderCounts: Map<String, Int>,
    val hiddenFolders: Set<String>,
    val overriddenFolders: Set<String>,
    val visibleTrackCount: Int,
    val statsSummary: String,
    val lyricsFolderConfigured: Boolean,
    val lyricsStatus: String,
    val arabicLanguage: Boolean,
    val lyricsConsent: Boolean,
    val strictOffline: Boolean,
    val demoPreview: Boolean,
    val lyricsFetchProgress: Float?,
    val selectedAppIcon: Int,
    val syncIconWithTheme: Boolean,
    val firstName: String,
    val hasCustomBackdrop: Boolean,
    val backdropBlur: Int,
    val backdropDim: Int,
    val hiddenTracks: List<MediaEntry> = emptyList(),
    val reminderFrequency: String = "off",
    val themeMode: ThemeMode = ThemeMode.FollowSystem,
    val profileAvatarPath: String? = null,
    val gender: String = "Male",
    val chessTestMode: Boolean = false,
    val chessRank: String = "Pawn",
    val hiddenCategories: Set<String> = emptySet(),
    val visualizerStyle: VisualizerStyle = VisualizerStyle.GlowRing,
    val updateStatus: String? = null,
    val releaseUrl: String? = null,
    val checkingUpdates: Boolean = false,
    val localeTag: String = "en",
    val backupSummary: String? = null,
    val backupStatus: String? = null,
)

data class SettingsCallbacks(
    val onBack: () -> Unit,
    val onNavigate: (SettingsSection) -> Unit,
    val onThemeChange: (PulseTheme) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onBlurredBackdropChange: (Boolean) -> Unit,
    val onMinAudioSecondsChange: (Int) -> Unit,
    val onCategoryVisibilityChange: (SmartCategory, Boolean) -> Unit,
    val onVisualizerStyleChange: (VisualizerStyle) -> Unit,
    val onCheckUpdates: () -> Unit,
    val onExcludeWhatsAppChange: (Boolean) -> Unit,
    val onExcludeTelegramChange: (Boolean) -> Unit,
    val onHideWhatsAppVideosChange: (Boolean) -> Unit,
    val onFolderVisibilityChange: (String, Boolean) -> Unit,
    val onDisableWhatsAppFilter: () -> Unit,
    val onSetLyricsFolder: () -> Unit,
    val onRescan: () -> Unit,
    val onLoadLyrics: () -> Unit,
    val onArabicLanguageChange: (Boolean) -> Unit,
    val onLocaleChange: (String) -> Unit,
    val onLyricsConsentChange: (Boolean) -> Unit,
    val onStrictOfflineChange: (Boolean) -> Unit,
    val onDemoPreviewChange: (Boolean) -> Unit,
    val onFetchMissingLyrics: () -> Unit,
    val onCancelLyricsFetch: () -> Unit,
    val onAppIconChange: (Int) -> Unit,
    val onSyncIconWithThemeChange: (Boolean) -> Unit,
    val onFirstNameChange: (String) -> Unit,
    val onProfileAvatarPick: () -> Unit,
    val onGenderChange: (String) -> Unit,
    val onBuyCoffee: () -> Unit,
    val onChessTestModeChange: (Boolean) -> Unit,
    val onShowChessRank: () -> Unit,
    val onPickBackdrop: () -> Unit,
    val onClearBackdrop: () -> Unit,
    val onBackdropBlurChange: (Int) -> Unit,
    val onBackdropDimChange: (Int) -> Unit,
    val onRestoreHiddenTrack: (MediaEntry) -> Unit,
    val onReminderFrequencyChange: (String) -> Unit,
    val onCreateBackup: () -> Unit,
    val onRestoreBackup: () -> Unit,
)

@Composable
fun SettingsScreen(
    state: SettingsState,
    callbacks: SettingsCallbacks,
) {
    val section = state.section
    val palette = state.palette
    val theme = state.theme
    val coverAccent = state.coverAccent
    val blurredBackdrop = state.blurredBackdrop
    val minAudioSeconds = state.minAudioSeconds
    val excludeWhatsApp = state.excludeWhatsApp
    val excludeTelegram = state.excludeTelegram
    val hideWhatsAppVideos = state.hideWhatsAppVideos
    val folderCounts = state.folderCounts
    val hiddenFolders = state.hiddenFolders
    val overriddenFolders = state.overriddenFolders
    val visibleTrackCount = state.visibleTrackCount
    val lyricsFolderConfigured = state.lyricsFolderConfigured
    val lyricsStatus = state.lyricsStatus
    val lyricsConsent = state.lyricsConsent
    val strictOffline = state.strictOffline
    val demoPreview = state.demoPreview
    val onBack = callbacks.onBack
    val onNavigate = callbacks.onNavigate
    val onThemeChange = callbacks.onThemeChange
    val onBlurredBackdropChange = callbacks.onBlurredBackdropChange
    val onMinAudioSecondsChange = callbacks.onMinAudioSecondsChange
    val onExcludeWhatsAppChange = callbacks.onExcludeWhatsAppChange
    val onExcludeTelegramChange = callbacks.onExcludeTelegramChange
    val onHideWhatsAppVideosChange = callbacks.onHideWhatsAppVideosChange
    val onFolderVisibilityChange = callbacks.onFolderVisibilityChange
    val onDisableWhatsAppFilter = callbacks.onDisableWhatsAppFilter
    val onSetLyricsFolder = callbacks.onSetLyricsFolder
    val onRescan = callbacks.onRescan
    val onLoadLyrics = callbacks.onLoadLyrics
    val onArabicLanguageChange = callbacks.onArabicLanguageChange
    val onLyricsConsentChange = callbacks.onLyricsConsentChange
    val onStrictOfflineChange = callbacks.onStrictOfflineChange
    val onDemoPreviewChange = callbacks.onDemoPreviewChange
    var search by remember { mutableStateOf("") }
    var showDeletedGuide by remember { mutableStateOf(false) }
    var showOverrideDialog by remember { mutableStateOf(false) }
    var pendingIconSelection by remember { mutableStateOf<Int?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val noBrowserMessage = stringResource(R.string.no_browser_is_available_to_open_this_link)
    val noMediaBrowserMessage = stringResource(R.string.no_media_browser_is_available)
    val mediaBrowserFailureMessage = stringResource(R.string.android_could_not_open_the_media_browser)

    pendingIconSelection?.let { icon ->
        AlertDialog(
            onDismissRequest = { pendingIconSelection = null },
            title = { Text(stringResource(R.string.change_app_icon)) },
            text = { Text(stringResource(R.string.the_launcher_icon_may_take_a_few_seconds_to_refresh_some_launchers_may_briefly_close_the_app)) },
            confirmButton = {
                TextButton(onClick = {
                    callbacks.onAppIconChange(icon)
                    pendingIconSelection = null
                }) { Text(stringResource(R.string.change)) }
            },
            dismissButton = { TextButton(onClick = { pendingIconSelection = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (showDeletedGuide) {
        AlertDialog(
            onDismissRequest = { showDeletedGuide = false },
            title = { Text(stringResource(R.string.recently_deleted)) },
            text = { Text(stringResource(R.string.deleted_audio_is_managed_by_android_check_the_trash_or_recently_deleted_folder_in_your_files_or_gallery_app_dawi_does_not_retain_deleted_copies)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeletedGuide = false
                    try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI))
                    } catch (error: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, noMediaBrowserMessage, android.widget.Toast.LENGTH_LONG).show()
                    } catch (error: SecurityException) {
                        android.widget.Toast.makeText(context, mediaBrowserFailureMessage, android.widget.Toast.LENGTH_LONG).show()
                    }
                }) { Text(stringResource(R.string.open_media_browser)) }
            },
            dismissButton = { TextButton(onClick = { showDeletedGuide = false }) { Text(stringResource(R.string.close)) } },
        )
    }

    showOverrideDialog.takeIf { it }?.let {
        AlertDialog(
            onDismissRequest = { showOverrideDialog = false },
            title = { Text(stringResource(R.string.whatsapp_filter_override)) },
            text = { Text(stringResource(R.string.this_folder_is_hidden_by_the_global_whatsapp_and_system_clutter_filter)) },
            confirmButton = {
                TextButton(onClick = {
                    onDisableWhatsAppFilter()
                    showOverrideDialog = false
                }) { Text(stringResource(R.string.disable_global_filter)) }
            },
            dismissButton = { TextButton(onClick = { showOverrideDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    Column(Modifier.fillMaxSize().background(palette.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.textPrimary)
            }
            Text(
                stringResource(section?.titleRes ?: R.string.settings),
                color = palette.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
        }

        if (section == null) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_settings)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            )
            val matches = remember(search) {
                if (search.isBlank()) SettingsSection.entries.toList()
                else settingsSearchRegistry.filter { entry ->
                    entry.keywords.any { it.contains(search.trim(), ignoreCase = true) }
                }.map(SettingsSearchEntry::section)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                if (matches.isEmpty()) {
                    Text(stringResource(R.string.no_matching_settings), color = palette.textMuted, modifier = Modifier.padding(12.dp))
                }
                matches.forEach { item ->
                    SettingsGroupRow(
                        section = item,
                        status = sectionStatus(
                            item,
                            theme,
                            visibleTrackCount,
                            state.statsSummary,
                            lyricsFolderConfigured,
                            state.localeTag,
                        ),
                        palette = palette,
                        onClick = { onNavigate(item) },
                    )
                }
            }
            return@Column
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (section) {
                SettingsSection.Appearance -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.custom_backdrop), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.use_a_personal_image_behind_the_app), color = palette.textMuted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = callbacks.onPickBackdrop,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent(),
                                    ),
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null)
                                    Spacer(Modifier.size(7.dp))
                                    Text(stringResource(if (state.hasCustomBackdrop) R.string.change_backdrop_photo else R.string.choose_backdrop_photo))
                                }
                                OutlinedButton(
                                    onClick = callbacks.onClearBackdrop,
                                    enabled = state.hasCustomBackdrop,
                                ) {
                                    Text(stringResource(R.string.clear))
                                }
                            }
                            SettingsToggleRow(
                                label = stringResource(R.string.blurred_artwork_backdrop),
                                checked = blurredBackdrop,
                                accent = palette.accent,
                                onCheckedChange = onBlurredBackdropChange,
                            )
                            Text("${stringResource(R.string.backdrop_blur)}: ${ltrIsolate("${state.backdropBlur}dp")}", color = palette.textMuted, fontSize = 12.sp)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Slider(
                                    value = state.backdropBlur.toFloat(),
                                    onValueChange = { callbacks.onBackdropBlurChange(it.roundToInt()) },
                                    valueRange = 0f..25f,
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                )
                                Text("${stringResource(R.string.backdrop_dim)}: ${ltrIsolate("${state.backdropDim}%")}", color = palette.textMuted, fontSize = 12.sp)
                                Slider(
                                    value = state.backdropDim.toFloat(),
                                    onValueChange = { callbacks.onBackdropDimChange(it.roundToInt()) },
                                    valueRange = 20f..85f,
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.theme_mode), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.themeMode == mode,
                                onClick = { callbacks.onThemeModeChange(mode) },
                                label = { Text(stringResource(mode.labelRes), maxLines = 1, fontSize = 12.sp) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.follow_system_uses_your_device_s_light_or_dark_appearance),
                        color = palette.textMuted,
                        fontSize = 13.sp,
                    )
                    Text(stringResource(R.string.themes), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    SettingsToggleRow(
                        label = stringResource(R.string.cover_glow),
                        subtitle = stringResource(R.string.use_artwork_colors_dynamically),
                        checked = false,
                        accent = palette.accent,
                        onCheckedChange = { enabled ->
                            onThemeChange(PulseTheme.DawiMidnight)
                        },
                    )
                    PulseTheme.selectable.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { option ->
                                ThemeOptionCard(
                                    option = option,
                                    optionPalette = pulsePalette(option),
                                    selected = option == theme,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onThemeChange(option) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.app_icon), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            SettingsToggleRow(
                                label = stringResource(R.string.sync_icon_with_theme),
                                checked = state.syncIconWithTheme,
                                accent = palette.accent,
                                onCheckedChange = callbacks.onSyncIconWithThemeChange,
                            )
                            PulseTheme.selectable.chunked(3).forEachIndexed { rowIndex, themes ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    themes.forEachIndexed { columnIndex, option ->
                                        val index = LauncherIconManager.iconIndexForTheme(option)
                                        AppIconChoice(
                                            number = index,
                                            theme = option,
                                            selected = index == state.selectedAppIcon,
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { pendingIconSelection = index },
                                        )
                                    }
                                    repeat(3 - themes.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
                SettingsSection.Profile -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val avatar = remember(state.profileAvatarPath) {
                                state.profileAvatarPath?.let { path ->
                                    if (java.io.File(path).isFile) {
                                        android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap()
                                    } else null
                                }
                            }
                            Box(
                                Modifier.size(92.dp).clip(CircleShape).background(palette.elevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (avatar != null) {
                                    ComposeImage(
                                        bitmap = avatar,
                                        contentDescription = stringResource(R.string.profile_avatar),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Person, contentDescription = stringResource(R.string.profile_avatar), tint = palette.accent, modifier = Modifier.size(48.dp))
                                }
                            }
                            FilledTonalButton(
                                onClick = callbacks.onProfileAvatarPick,
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                Spacer(Modifier.size(7.dp))
                                Text(stringResource(if (state.profileAvatarPath == null) R.string.choose_avatar else R.string.change_avatar))
                            }
                            OutlinedTextField(
                                value = state.firstName,
                                onValueChange = callbacks.onFirstNameChange,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.display_name)) },
                            )
                            Text(stringResource(R.string.gender), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("Male", "Female").forEach { option ->
                                    Button(
                                        onClick = { callbacks.onGenderChange(option) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.gender == option) palette.accent else palette.elevated,
                                            contentColor = if (state.gender == option) palette.onAccent() else palette.textPrimary,
                                        ),
                                    ) { Text(stringResource(if (option == "Female") R.string.gender_female else R.string.gender_male)) }
                                }
                            }
                            Text(
                                stringResource(R.string.chess_rank_status, stringResource(chessRankLabelRes(state.chessRank))),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King").forEachIndexed { index, rank ->
                                    val reached = index <= listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King").indexOf(state.chessRank)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            Modifier.size(18.dp).clip(CircleShape)
                                                .background(if (reached) palette.accent else palette.elevated),
                                        )
                                        Text(stringResource(chessRankLabelRes(rank)), color = palette.textPrimary, fontSize = 9.sp, maxLines = 1)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = callbacks.onShowChessRank,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.view_3d_rank))
                            }
                        }
                    }
                }
                SettingsSection.Library -> {
                    Text(stringResource(R.string.minimum_audio_duration), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            if (minAudioSeconds == 0) stringResource(R.string.off) else ltrIsolate("${minAudioSeconds}s"),
                            color = palette.textMuted,
                            fontSize = 13.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 15, 30, 60, 90, 120).forEach { seconds ->
                            val label = if (seconds == 0) stringResource(R.string.off) else ltrIsolate("${seconds}s")
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    label,
                                    color = if (minAudioSeconds == seconds) palette.onAccent() else palette.textPrimary,
                                    modifier = Modifier.clip(CircleShape)
                                        .background(if (minAudioSeconds == seconds) palette.accent else palette.elevated)
                                        .clickable { onMinAudioSecondsChange(seconds) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        DurationCanvasSlider(minAudioSeconds, onMinAudioSecondsChange, palette.accent)
                    }
                    Text(stringResource(R.string.show_categories), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    SmartCategory.entries.forEach { category ->
                        SettingsToggleRow(
                            label = stringResource(when (category) { SmartCategory.MUSIC -> R.string.music; SmartCategory.QURAN -> R.string.quran; SmartCategory.PODCAST -> R.string.podcasts }),
                            checked = category.name !in state.hiddenCategories,
                            accent = palette.accent,
                            onCheckedChange = { callbacks.onCategoryVisibilityChange(category, it) },
                        )
                    }
                    ActionRow(
                        title = stringResource(R.string.recently_deleted),
                        subtitle = stringResource(R.string.open_android_s_media_trash_and_restore_guidance),
                        icon = Icons.Rounded.Delete,
                        palette = palette,
                        onClick = { showDeletedGuide = true },
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.exclude_whatsapp_system_clutter),
                        subtitle = stringResource(R.string.hide_voice_notes_ringtones_alarms_and_notification_sounds),
                        checked = excludeWhatsApp,
                        accent = palette.accent,
                        onCheckedChange = onExcludeWhatsAppChange,
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.exclude_telegram_audio),
                        subtitle = stringResource(R.string.hide_telegram_voice_messages_and_audio_files),
                        checked = excludeTelegram,
                        accent = palette.accent,
                        onCheckedChange = onExcludeTelegramChange,
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.hide_whatsapp_videos),
                        checked = hideWhatsAppVideos,
                        accent = palette.accent,
                        onCheckedChange = onHideWhatsAppVideosChange,
                    )
                    Text(stringResource(R.string.hidden_files), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    if (state.hiddenTracks.isEmpty()) {
                        Text(stringResource(R.string.no_hidden_files), color = palette.textMuted, fontSize = 12.sp)
                    } else {
                        state.hiddenTracks.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface).padding(start = 12.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(entry.displayTitle(stringResource(R.string.untitled_media)), color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.displayArtist(stringResource(R.string.unknown_artist)), color = palette.textMuted, fontSize = 11.sp, maxLines = 1)
                                }
                                TextButton(onClick = { callbacks.onRestoreHiddenTrack(entry) }) { Text(stringResource(R.string.restore)) }
                            }
                        }
                    }
                    Text(stringResource(R.string.folder_manager), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    folderCounts.forEach { (folder, count) ->
                        val display = if (folder == "Unknown folder") stringResource(R.string.unknown_folder) else folder
                        val overridden = folder in overriddenFolders
                        if (overridden) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface).clickable {
                                        showOverrideDialog = true
                                    }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("$display · $count", color = palette.textPrimary, fontSize = 13.sp)
                                    Row(
                                        Modifier.padding(top = 4.dp).clip(CircleShape)
                                            .background(palette.elevated).padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                                        Text(stringResource(R.string.overridden_by_whatsapp_filter), color = palette.textMuted, fontSize = 10.sp)
                                    }
                                }
                                Switch(
                                    checked = false,
                                    onCheckedChange = null,
                                    enabled = false,
                                    colors = SwitchDefaults.colors(
                                        disabledUncheckedThumbColor = palette.textMuted,
                                        disabledUncheckedTrackColor = palette.elevated,
                                    ),
                                )
                            }
                        } else {
                            SettingsToggleRow(
                                label = "$display · $count",
                                checked = folder !in hiddenFolders,
                                accent = palette.accent,
                                onCheckedChange = { onFolderVisibilityChange(folder, it) },
                            )
                        }
                    }
                    OutlinedButton(onClick = onRescan, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.rescan_library))
                    }
                }
                SettingsSection.Lyrics -> {
                    SettingsToggleRow(
                        label = stringResource(R.string.auto_fetch_synced_lyrics),
                        subtitle = stringResource(if (strictOffline) R.string.disabled_by_strict_offline_mode else R.string.sends_title_artist_album_and_duration_to_lrclib_only_with_consent),
                        checked = lyricsConsent && !strictOffline,
                        accent = palette.accent,
                        enabled = !strictOffline,
                        onCheckedChange = onLyricsConsentChange,
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.strict_offline_mode),
                        subtitle = stringResource(R.string.guarantees_zero_network_requests),
                        checked = strictOffline,
                        accent = palette.accent,
                        onCheckedChange = callbacks.onStrictOfflineChange,
                    )
                    if (state.lyricsFetchProgress != null) {
                        ActionRow(
                            title = stringResource(R.string.fetching_missing_lyrics),
                            subtitle = "${(state.lyricsFetchProgress * 100).toInt()}% · ${stringResource(R.string.tap_to_cancel)}",
                            icon = Icons.Rounded.Sync,
                            palette = palette,
                            onClick = callbacks.onCancelLyricsFetch,
                        )
                        LinearProgressIndicator(
                            progress = { state.lyricsFetchProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.accent,
                            trackColor = palette.elevated,
                        )
                    } else {
                        ActionRow(
                            title = stringResource(R.string.fetch_missing_lyrics_for_library),
                            subtitle = stringResource(
                                when {
                                    strictOffline -> R.string.disabled_by_strict_offline_mode
                                    !lyricsConsent -> R.string.enable_auto_fetch_synced_lyrics_to_continue
                                    else -> R.string.fetch_missing_synced_lyrics_one_track_at_a_time
                                },
                            ),
                            icon = Icons.Rounded.CloudDownload,
                            palette = palette,
                            enabled = !strictOffline && lyricsConsent,
                            onClick = callbacks.onFetchMissingLyrics,
                        )
                    }
                    ActionRow(
                        title = stringResource(R.string.lyrics_via_lrclib_community_database),
                        subtitle = "lrclib.net",
                        icon = Icons.Rounded.Language,
                        palette = palette,
                        onClick = {
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://lrclib.net")))
                        },
                    )
                    ActionRow(
                        title = stringResource(if (lyricsFolderConfigured) R.string.lyrics_folder_ready else R.string.set_lyrics_folder),
                        subtitle = if (lyricsFolderConfigured) stringResource(R.string.folder_selected) else stringResource(R.string.choose_a_folder_for_local_lyrics_files),
                        icon = Icons.Rounded.FolderOpen,
                        palette = palette,
                        onClick = onSetLyricsFolder,
                    )
                    Text(stringResource(R.string.lyrics_folder_status_format, lyricsStatus), color = palette.textMuted, fontSize = 12.sp)
                    ActionRow(
                        title = stringResource(R.string.load_lrc_for_current_track),
                        subtitle = lyricsStatus,
                        icon = Icons.Rounded.Description,
                        palette = palette,
                        onClick = onLoadLyrics,
                    )
                }
                SettingsSection.Playback -> {
                    Text(stringResource(R.string.visualizer), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    VisualizerStyle.entries.forEach { style ->
                        val selected = state.visualizerStyle == style
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { callbacks.onVisualizerStyleChange(style) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.surface),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) palette.accent.copy(alpha = 0.62f) else palette.textMuted.copy(alpha = 0.16f),
                            ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    stringResource(style.titleRes),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                MusicVisualizer(
                                    playing = true,
                                    visible = true,
                                    phase = remember(style) { androidx.compose.runtime.mutableFloatStateOf(1.2f) },
                                    style = style,
                                    accent = palette.accent,
                                    modifier = Modifier.size(width = 96.dp, height = 32.dp),
                                )
                            }
                        }
                    }
                }
                SettingsSection.Notifications -> {
                    Text(stringResource(R.string.gentle_inactivity_reminders), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.a_quiet_reminder_to_return_to_your_music_addressed_by_your_saved_name),
                        color = palette.textMuted,
                        fontSize = 12.sp,
                    )
                    listOf("off", "3days", "weekly").forEach { frequency ->
                        val selected = state.reminderFrequency == frequency
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { callbacks.onReminderFrequencyChange(frequency) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { callbacks.onReminderFrequencyChange(frequency) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = palette.accent,
                                    unselectedColor = palette.textMuted,
                                ),
                            )
                            Text(
                                stringResource(
                                    when (frequency) {
                                        "3days" -> R.string.every_3_days
                                        "weekly" -> R.string.weekly
                                        else -> R.string.off
                                    },
                                ),
                                color = if (selected) palette.textPrimary else palette.textMuted,
                            )
                        }
                    }
                }
                SettingsSection.Stats -> {
                    ActionRow(
                        title = stringResource(R.string.stats_memories),
                        subtitle = stringResource(R.string.open_listening_dashboard_and_story_recap),
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        palette = palette,
                        onClick = { /* Navigate through parent */ },
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.demo_preview),
                        subtitle = stringResource(R.string.demo_data_note),
                        checked = demoPreview,
                        accent = palette.accent,
                        onCheckedChange = onDemoPreviewChange,
                    )
                }
                SettingsSection.Backup -> {
                    if (state.backupSummary != null) {
                        Text(state.backupSummary, color = palette.textMuted, fontSize = 13.sp)
                    }
                    ActionRow(
                        title = stringResource(R.string.backup_create),
                        subtitle = stringResource(R.string.backup_export_description),
                        icon = Icons.Rounded.CloudDownload,
                        palette = palette,
                        onClick = callbacks.onCreateBackup,
                    )
                    ActionRow(
                        title = stringResource(R.string.restore_from_backup),
                        subtitle = stringResource(R.string.backup_restore_description),
                        icon = Icons.Rounded.Refresh,
                        palette = palette,
                        onClick = callbacks.onRestoreBackup,
                    )
                    state.backupStatus?.let {
                        Text(it, color = palette.textPrimary, fontSize = 13.sp)
                    }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.surface).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Text(stringResource(R.string.privacy_at_a_glance), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.dawi_uses_no_accounts_ads_analytics_or_third_party_tracking), color = palette.textMuted, fontSize = 13.sp)
                        Text(stringResource(R.string.your_library_playback_history_and_custom_backdrop_stay_on_this_device), color = palette.textMuted, fontSize = 13.sp)
                        Text(stringResource(R.string.lyrics_lookup_is_optional_and_sends_track_metadata_only_after_consent), color = palette.textMuted, fontSize = 13.sp)
                        Text(stringResource(R.string.strict_offline_mode_disables_network_requests), color = palette.textMuted, fontSize = 13.sp)
                    }
                    ActionRow(
                        title = stringResource(R.string.lyrics_via_lrclib_community_database),
                        subtitle = "lrclib.net",
                        icon = Icons.Rounded.PrivacyTip,
                        palette = palette,
                        onClick = { openAboutLink(context, "https://lrclib.net", noBrowserMessage) },
                    )
                }
                SettingsSection.Language -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            ComposeImage(
                                painter = painterResource(R.drawable.ic_dawi_mark),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("DAWI", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text(stringResource(R.string.language_about), color = palette.textMuted, fontSize = 13.sp)
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(stringResource(R.string.language), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            val locales = listOf(
                                "en" to "English", "ar" to "العربية", "es" to "Español",
                                "fr" to "Français", "de" to "Deutsch", "pt-BR" to "Português",
                                "tr" to "Türkçe", "ru" to "Русский", "zh-CN" to "中文",
                                "ja" to "日本語", "ko" to "한국어", "hi" to "हिन्दी",
                            )
                            locales.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEach { (tag, label) ->
                                        val active = tag == state.localeTag
                                        Button(
                                            onClick = { callbacks.onLocaleChange(tag) },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (active) palette.accent else palette.elevated,
                                                contentColor = if (active) palette.onAccent() else palette.textPrimary,
                                            ),
                                        ) { Text(label, maxLines = 1) }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Ahmed Mohamed", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.engineering_student_python_developer_ai_intelligent_systems), color = palette.accent, fontSize = 13.sp)
                            Text(stringResource(R.string.built_for_privacy_arabic_rtl_parity_and_zero_ads), color = palette.textMuted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { openAboutLink(context, "https://github.com/AhmedMohamed144", noBrowserMessage) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
                                ) { Text("GitHub") }
                                Button(
                                    onClick = { openAboutLink(context, "https://instagram.com/ahmed_mohamed9997/", noBrowserMessage) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
                                ) { Text("Instagram") }
                            }
                            Text("${stringResource(R.string.version)} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = palette.textMuted, fontSize = 12.sp)
                            Text(stringResource(R.string.dawi_local_playback_themes_and_listening_memories), color = palette.textMuted, fontSize = 12.sp)
                        }
                    }
                    ActionRow(
                        title = stringResource(if (state.checkingUpdates) R.string.checking_for_updates else R.string.check_for_updates),
                        subtitle = state.updateStatus
                            ?: stringResource(if (strictOffline) R.string.disabled_by_strict_offline_mode else R.string.checks_public_releases),
                        icon = Icons.Rounded.Refresh,
                        palette = palette,
                        enabled = !strictOffline && !state.checkingUpdates,
                        onClick = callbacks.onCheckUpdates,
                    )
                    state.releaseUrl?.let { url ->
                        ActionRow(
                            title = stringResource(R.string.open_latest_release),
                            subtitle = url,
                            icon = Icons.Rounded.Info,
                            palette = palette,
                            onClick = { openAboutLink(context, url, noBrowserMessage) },
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.buy_me_a_coffee), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.support_dawi_if_you_find_it_useful_completely_optional), color = palette.textMuted, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = callbacks.onBuyCoffee,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
                                ) {
                                    Icon(Icons.Rounded.Coffee, contentDescription = null)
                                    Spacer(Modifier.size(7.dp))
                                    Text(stringResource(R.string.buy_me_a_coffee))
                                }
                                OutlinedButton(
                                    onClick = { copySupportLink(context) },
                                    modifier = Modifier.weight(1f),
                                ) { Text(stringResource(R.string.copy_link)) }
                            }
                            SettingsToggleRow(
                                label = stringResource(R.string.test_mock_mode_not_a_verified_payment),
                                subtitle = stringResource(R.string.returning_from_the_coffee_page_advances_a_local_chess_rank_only),
                                checked = state.chessTestMode,
                                accent = palette.accent,
                                onCheckedChange = callbacks.onChessTestModeChange,
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringResource(R.string.chess_rank_status, stringResource(chessRankLabelRes(state.chessRank))), color = palette.textPrimary)
                                TextButton(onClick = callbacks.onShowChessRank) { Text(stringResource(R.string.view_rank)) }
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.surface),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(stringResource(R.string.lyrics_attribution), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.lyrics_provided_by_lrclib),
                                color = palette.accent,
                                modifier = Modifier.clickable {
                                    openAboutLink(context, "https://lrclib.net", noBrowserMessage)
                                }.padding(vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupRow(
    section: SettingsSection,
    status: String,
    palette: PulsePalette,
    onClick: () -> Unit,
) {
    val icon = when (section) {
        SettingsSection.Profile -> Icons.Rounded.Person
        SettingsSection.Appearance -> Icons.Rounded.Palette
        SettingsSection.Library -> Icons.Rounded.Folder
        SettingsSection.Lyrics -> Icons.Rounded.MusicNote
        SettingsSection.Playback -> Icons.Rounded.Equalizer
        SettingsSection.Stats -> Icons.AutoMirrored.Rounded.ShowChart
        SettingsSection.Notifications -> Icons.Rounded.Notifications
        SettingsSection.Backup -> Icons.Rounded.PrivacyTip
        SettingsSection.Language -> Icons.Rounded.Language
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.surface)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(palette.elevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(section.titleRes), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(status, color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = stringResource(R.string.open_settings_section), tint = palette.textMuted)
    }
}

@Composable
private fun sectionStatus(
    section: SettingsSection,
    theme: PulseTheme,
    visibleTrackCount: Int,
    statsSummary: String,
    lyricsFolderConfigured: Boolean,
    localeTag: String,
): String = when (section) {
    SettingsSection.Profile -> stringResource(R.string.personal_details_stay_on_this_device)
    SettingsSection.Appearance -> stringResource(R.string.theme_status, stringResource(theme.titleRes))
    SettingsSection.Library -> stringResource(R.string.visible_tracks_status, ltrIsolate("$visibleTrackCount"))
    SettingsSection.Lyrics -> stringResource(if (lyricsFolderConfigured) R.string.lyrics_folder_ready else R.string.no_lyrics_folder)
    SettingsSection.Playback -> stringResource(R.string.audio_player)
    SettingsSection.Stats -> statsSummary
    SettingsSection.Notifications -> stringResource(R.string.gentle_inactivity_reminders)
    SettingsSection.Backup -> stringResource(R.string.tracks_stay_on_this_device)
    SettingsSection.Language -> when (localeTag) {
        "ar" -> "العربية"
        "es" -> "Español"
        "fr" -> "Français"
        "de" -> "Deutsch"
        "pt-BR" -> "Português"
        "tr" -> "Türkçe"
        "ru" -> "Русский"
        "zh-CN" -> "中文"
        "ja" -> "日本語"
        "ko" -> "한국어"
        "hi" -> "हिन्दी"
        else -> "English"
    }
}

@Composable
private fun ThemeOptionCard(
    option: PulseTheme,
    optionPalette: PulsePalette,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val foreground = if (optionPalette.isLight) Color(0xFF1B1E22) else Color.White
    Box(
        modifier.height(124.dp).clip(RoundedCornerShape(18.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) optionPalette.accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(optionPalette.background, optionPalette.secondary.copy(alpha = 0.76f), optionPalette.accent.copy(alpha = 0.4f))))
            .clickable(onClick = onClick).padding(12.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(stringResource(option.titleRes), color = foreground, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 24.dp))
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(25.dp).clip(CircleShape).background(optionPalette.accent), contentAlignment = Alignment.Center) {
                }
                Spacer(Modifier.size(9.dp))
                Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(foreground.copy(alpha = 0.2f))) {
                    Box(Modifier.fillMaxWidth(0.65f).height(5.dp).clip(CircleShape).background(optionPalette.accent))
                }
            }
        }
        if (selected) {
            Box(Modifier.align(Alignment.TopEnd).size(23.dp).clip(CircleShape).background(optionPalette.accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = optionPalette.onAccent(), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun AppIconChoice(
    number: Int,
    theme: PulseTheme,
    selected: Boolean,
    modifier: Modifier,
    palette: PulsePalette,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val drawableId = remember(theme) {
        val assetIndex = LauncherIconManager.iconAssetIndexForTheme(theme)
        context.resources.getIdentifier("ic_launcher_dawi_%02d".format(assetIndex), "drawable", context.packageName)
    }
    Column(
        modifier.clip(RoundedCornerShape(15.dp))
            .background(if (selected) theme.primary.copy(alpha = 0.18f) else palette.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (drawableId != 0) {
            ComposeImage(
                painterResource(drawableId),
                contentDescription = stringResource(R.string.dawi_icon_number, number),
                modifier = Modifier.size(44.dp).padding(5.dp),
            )
        }
        Text("%02d".format(number), color = if (selected) theme.primary else palette.textMuted, fontSize = 11.sp)
    }
}

private fun openAboutLink(context: android.content.Context, url: String, errorMessage: String) {
    try {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
    } catch (error: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_SHORT).show()
    } catch (error: SecurityException) {
        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun copySupportLink(context: android.content.Context) {
    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
    if (clipboard == null) {
        android.widget.Toast.makeText(context, context.getString(R.string.could_not_copy_support_link), android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    try {
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("DAWI support", SUPPORT_URL))
        android.widget.Toast.makeText(context, context.getString(R.string.support_link_copied), android.widget.Toast.LENGTH_SHORT).show()
    } catch (error: SecurityException) {
        android.widget.Toast.makeText(context, context.getString(R.string.could_not_copy_support_link), android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun DurationCanvasSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    accent: Color,
) {
    Canvas(
        Modifier.fillMaxWidth().height(40.dp)
            .pointerInput(Unit) {
                detectTapGestures { point ->
                    onValueChange((point.x / size.width * 24f).roundToInt().times(5).coerceIn(0, 120))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    val seconds = (change.position.x / size.width * 120f).roundToInt()
                    onValueChange(((seconds / 5f).roundToInt() * 5).coerceIn(0, 120))
                    change.consume()
                }
            },
    ) {
        val cy = size.height / 2f
        val thumbX = size.width * (value.coerceIn(0, 120) / 120f)
        val track = 4.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.15f), Offset(0f, cy), Offset(size.width, cy), track, StrokeCap.Round)
        drawLine(accent, Offset(0f, cy), Offset(thumbX, cy), track, StrokeCap.Round)
        drawCircle(accent, 7.dp.toPx(), Offset(thumbX, cy))
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    accent: Color,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 3.dp)
            .then(if (enabled) Modifier else Modifier.graphicsLayer(alpha = 0.48f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedThumbColor = paletteOn(accent), checkedTrackColor = accent),
        )
    }
}

private fun paletteOn(accent: Color): Color {
    val luminance = accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f
    return if (luminance > 0.64f) Ink else Color.White
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: PulsePalette,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.55f
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(palette.surface)
            .clickable(enabled = enabled, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent.copy(alpha = alpha))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary.copy(alpha = alpha), fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textMuted.copy(alpha = alpha), fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textMuted)
    }
}
