package com.dawi.player.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.dawi.player.playback.AudioFxState
import com.dawi.player.playback.AudioFxStateStore
import com.dawi.player.playback.PlaybackTuning
import com.dawi.player.playback.PlaybackTuningStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

data class DawiBackupSummary(
    val playlists: Int,
    val tracks: Int,
    val favorites: Int,
    val listeningRecords: Int,
)

data class DawiBackup(
    val schemaVersion: Int = DawiBackupManager.CURRENT_SCHEMA_VERSION,
    val createdAtMs: Long = System.currentTimeMillis(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val trackStats: List<TrackStatsEntity> = emptyList(),
    val playEvents: List<PlayEventEntity> = emptyList(),
    val profile: BackupProfile = BackupProfile(),
    val settings: BackupSettings = BackupSettings(),
    val audioFx: AudioFxState = AudioFxState(),
) {
    fun summary() = DawiBackupSummary(
        playlists = playlists.size,
        tracks = playlists.sumOf { it.tracks.size },
        favorites = trackStats.count { it.isFavorite },
        listeningRecords = playEvents.size,
    )
}

data class BackupPlaylist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val tracks: List<BackupPlaylistTrack>,
    val category: String = PlaylistCategory.MUSIC.key,
    val coverStyle: String = PlaylistCoverStyle.MUSIC.key,
)

data class BackupPlaylistTrack(
    val mediaId: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val position: Int,
)

data class BackupProfile(
    val displayName: String = "",
    val gender: String = "Male",
    val avatarRef: String? = null,
    val chessRank: String = "Pawn",
)

data class BackupSettings(
    val theme: String = "DawiMidnight",
    val themeMode: String = "FollowSystem",
    val appIconIndex: Int = 1,
    val syncIconWithTheme: Boolean = false,
    val locale: String = "en",
    val arabicLanguage: Boolean = false,
    val onboardingComplete: Boolean = true,
    val playbackSpeed: Float = 1f,
    val playbackPitch: Float = 1f,
    val linkPitchToSpeed: Boolean = false,
)

object DawiBackupManager {
    const val CURRENT_SCHEMA_VERSION = 1
    private const val TAG = "DawiBackup"
    private const val SETTINGS_PREFERENCES = "pulseplay_settings"
    private val chessRanks = listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King")
    private val supportedLocales = setOf("en", "ar", "es", "fr", "de", "pt-BR", "tr", "ru", "zh-CN", "ja", "ko", "hi")

    suspend fun summary(context: Context): DawiBackupSummary =
        withContext(Dispatchers.IO) { buildBackup(context.applicationContext).summary() }

    suspend fun export(context: Context, uri: Uri): DawiBackupSummary =
        withContext(Dispatchers.IO) {
            val backup = buildBackup(context.applicationContext)
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("The selected backup document could not be opened for writing.")
            stream.bufferedWriter(Charsets.UTF_8).use { it.write(encode(backup)) }
            backup.summary()
        }

    suspend fun restore(context: Context, uri: Uri): DawiBackupSummary =
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("The selected backup document could not be opened for reading.")
            val backup = stream.bufferedReader(Charsets.UTF_8).use { decode(it.readText()) }
            val appContext = context.applicationContext
            val database = DawiDatabase.get(appContext)
            val dao = database.playlistDao()
            database.withTransaction {
                val existingPlaylists = dao.getAllPlaylists().associateBy(PlaylistEntity::id)
                val importedPlaylistIds = mutableMapOf<Long, Long>()
                backup.playlists.forEach { playlist ->
                    val existing = playlist.id.takeIf { it > 0L }?.let(existingPlaylists::get)
                    val targetId = when {
                        playlist.id <= 0L -> dao.insertPlaylist(
                            PlaylistEntity(
                                name = playlist.name,
                                createdAt = playlist.createdAt,
                                category = playlist.category,
                                coverStyle = playlist.coverStyle,
                            ),
                        )
                        existing == null -> {
                            dao.insertBackupPlaylist(
                                PlaylistEntity(
                                    id = playlist.id,
                                    name = playlist.name,
                                    createdAt = playlist.createdAt,
                                    category = playlist.category,
                                    coverStyle = playlist.coverStyle,
                                ),
                            )
                            playlist.id
                        }
                        existing.name == playlist.name -> {
                            dao.updatePlaylist(existing.copy(category = playlist.category, coverStyle = playlist.coverStyle))
                            playlist.id
                        }
                        else -> dao.insertPlaylist(
                            PlaylistEntity(
                                name = playlist.name,
                                createdAt = playlist.createdAt,
                                category = playlist.category,
                                coverStyle = playlist.coverStyle,
                            ),
                        )
                    }
                    importedPlaylistIds[playlist.id] = targetId
                }
                backup.playlists.flatMap { playlist ->
                    playlist.tracks.map { track ->
                        PlaylistTrackEntity(
                            playlistId = importedPlaylistIds.getValue(playlist.id),
                            mediaId = track.mediaId,
                            uri = track.uri,
                            title = track.title,
                            artist = track.artist,
                            durationMs = track.durationMs,
                            position = track.position,
                        )
                    }
                }.chunked(50).forEach { batch -> dao.upsertPlaylistTracks(batch) }
                backup.trackStats.chunked(50).forEach { batch -> dao.upsertTrackStatsBatch(batch) }
                backup.playEvents.chunked(50).forEach { batch -> dao.upsertPlayEvents(batch) }
            }
            restorePreferences(appContext, backup)
            backup.summary()
        }

    fun encode(backup: DawiBackup): String {
        val normalized = backup.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            audioFx = backup.audioFx.normalized(),
            settings = backup.settings.copy(
                playbackSpeed = backup.settings.playbackSpeed.coerceIn(0.25f, 3f),
                playbackPitch = backup.settings.playbackPitch.coerceIn(0.5f, 2f),
            ),
        )
        return JSONObject()
            .put("schemaVersion", normalized.schemaVersion)
            .put("createdAtMs", normalized.createdAtMs)
            .put("playlists", JSONArray().apply {
                normalized.playlists.forEach { playlist ->
                    put(JSONObject()
                        .put("id", playlist.id)
                        .put("name", playlist.name)
                        .put("createdAt", playlist.createdAt)
                        .put("category", playlist.category)
                        .put("coverStyle", playlist.coverStyle)
                        .put("tracks", JSONArray().apply {
                            playlist.tracks.forEach { track ->
                                put(JSONObject()
                                    .put("mediaId", track.mediaId)
                                    .put("uri", track.uri)
                                    .put("displayName", track.title)
                                    .put("title", track.title)
                                    .put("artist", track.artist)
                                    .put("durationMs", track.durationMs)
                                    .put("position", track.position))
                            }
                        })
                    )
                }
            })
            .put("trackStats", JSONArray().apply {
                normalized.trackStats.forEach { stats ->
                    put(JSONObject()
                        .put("mediaKey", stats.mediaKey)
                        .put("playCount", stats.playCount)
                        .put("skipCount", stats.skipCount)
                        .put("totalListenedMs", stats.totalListenedMs)
                        .putNullable("lastPlayedAt", stats.lastPlayedAt)
                        .putNullable("firstPlayedAt", stats.firstPlayedAt)
                        .put("dateAddedMs", stats.dateAddedMs)
                        .put("isFavorite", stats.isFavorite))
                }
            })
            .put("playEvents", JSONArray().apply {
                normalized.playEvents.forEach { event ->
                    put(JSONObject()
                        .put("id", event.id)
                        .put("mediaKey", event.mediaKey)
                        .put("title", event.title)
                        .put("artist", event.artist)
                        .put("album", event.album)
                        .put("durationMs", event.durationMs)
                        .put("listenedMs", event.listenedMs)
                        .put("startedAt", event.startedAt)
                        .put("dayKey", event.dayKey)
                        .put("hourOfDay", event.hourOfDay)
                        .put("dayOfWeek", event.dayOfWeek)
                        .put("counted", event.counted)
                        .put("skipped", event.skipped))
                }
            })
            .put("profile", JSONObject()
                .put("displayName", normalized.profile.displayName)
                .put("gender", normalized.profile.gender)
                .putNullable("avatarRef", normalized.profile.avatarRef)
                .put("chessRank", normalized.profile.chessRank))
            .put("settings", JSONObject()
                .put("theme", normalized.settings.theme)
                .put("themeMode", normalized.settings.themeMode)
                .put("appIconIndex", normalized.settings.appIconIndex)
                .put("syncIconWithTheme", normalized.settings.syncIconWithTheme)
                .put("locale", normalized.settings.locale)
                .put("arabicLanguage", normalized.settings.arabicLanguage)
                .put("onboardingComplete", normalized.settings.onboardingComplete)
                .put("playbackSpeed", normalized.settings.playbackSpeed.toDouble())
                .put("playbackPitch", normalized.settings.playbackPitch.toDouble())
                .put("linkPitchToSpeed", normalized.settings.linkPitchToSpeed))
            .put("audioFx", JSONObject()
                .put("equalizerEnabled", normalized.audioFx.equalizerEnabled)
                .put("preset", normalized.audioFx.preset)
                .put("bandLevelsDb", JSONArray(normalized.audioFx.bandLevelsDb))
                .put("bassEnabled", normalized.audioFx.bassEnabled)
                .put("bassStrength", normalized.audioFx.bassStrength)
                .put("reverbEnabled", normalized.audioFx.reverbEnabled)
                .put("reverbStrength", normalized.audioFx.reverbStrength)
                .put("virtualizerEnabled", normalized.audioFx.virtualizerEnabled)
                .put("virtualizerStrength", normalized.audioFx.virtualizerStrength)
                .put("volumeBoostPercent", normalized.audioFx.volumeBoostPercent))
            .toString(2)
    }

    @Throws(JSONException::class)
    fun decode(json: String): DawiBackup {
        val root = JSONObject(json)
        val version = root.optInt("schemaVersion", 1)
        if (version !in 1..CURRENT_SCHEMA_VERSION) {
            throw JSONException("Unsupported DAWI backup schema version $version.")
        }
        val profile = root.optJSONObject("profile") ?: JSONObject()
        val settings = root.optJSONObject("settings") ?: JSONObject()
        val audioFx = root.optJSONObject("audioFx") ?: JSONObject()
        return DawiBackup(
            schemaVersion = version,
            createdAtMs = root.optLong("createdAtMs", 0L),
            playlists = root.optJSONArray("playlists").asObjects().map { playlist ->
                BackupPlaylist(
                    id = playlist.optLong("id"),
                    name = playlist.optString("name", "Playlist"),
                    createdAt = playlist.optLong("createdAt", 0L),
                    category = playlist.optString("category", PlaylistCategory.MUSIC.key),
                    coverStyle = playlist.optString("coverStyle", PlaylistCoverStyle.MUSIC.key),
                    tracks = playlist.optJSONArray("tracks").asObjects().map { track ->
                        BackupPlaylistTrack(
                            mediaId = track.optLong("mediaId"),
                            uri = track.optString("uri", ""),
                            title = track.optString("displayName", track.optString("title", "")),
                            artist = track.optString("artist", ""),
                            durationMs = track.optLong("durationMs", 0L).coerceAtLeast(0L),
                            position = track.optInt("position", 0).coerceAtLeast(0),
                        )
                    },
                )
            },
            trackStats = root.optJSONArray("trackStats").asObjects().map { stats ->
                TrackStatsEntity(
                    mediaKey = stats.optString("mediaKey"),
                    playCount = stats.optInt("playCount", 0).coerceAtLeast(0),
                    skipCount = stats.optInt("skipCount", 0).coerceAtLeast(0),
                    totalListenedMs = stats.optLong("totalListenedMs", 0L).coerceAtLeast(0L),
                    lastPlayedAt = stats.optNullableLong("lastPlayedAt"),
                    firstPlayedAt = stats.optNullableLong("firstPlayedAt"),
                    dateAddedMs = stats.optLong("dateAddedMs", 0L).coerceAtLeast(0L),
                    isFavorite = stats.optBoolean("isFavorite", false),
                )
            },
            playEvents = root.optJSONArray("playEvents").asObjects().map { event ->
                PlayEventEntity(
                    id = event.optLong("id", 0L).coerceAtLeast(0L),
                    mediaKey = event.optString("mediaKey"),
                    title = event.optString("title", ""),
                    artist = event.optString("artist", ""),
                    album = event.optString("album", ""),
                    durationMs = event.optLong("durationMs", 0L).coerceAtLeast(0L),
                    listenedMs = event.optLong("listenedMs", 0L).coerceAtLeast(0L),
                    startedAt = event.optLong("startedAt", 0L).coerceAtLeast(0L),
                    dayKey = event.optInt("dayKey", 0),
                    hourOfDay = event.optInt("hourOfDay", 0).coerceIn(0, 23),
                    dayOfWeek = event.optInt("dayOfWeek", 0).coerceIn(0, 7),
                    counted = event.optBoolean("counted", false),
                    skipped = event.optBoolean("skipped", false),
                )
            },
            profile = BackupProfile(
                displayName = profile.optString("displayName", ""),
                gender = profile.optString("gender", "Male").takeIf { it == "Female" } ?: "Male",
                avatarRef = profile.optNullableString("avatarRef"),
                chessRank = profile.optString("chessRank", "Pawn")
                    .takeIf(chessRanks::contains) ?: "Pawn",
            ),
            settings = BackupSettings(
                theme = settings.optString("theme", "DawiMidnight"),
                themeMode = settings.optString("themeMode", "FollowSystem"),
                appIconIndex = settings.optInt("appIconIndex", 1).coerceIn(1, 10),
                syncIconWithTheme = settings.optBoolean("syncIconWithTheme", false),
                locale = settings.optString("locale", "en").takeIf(supportedLocales::contains) ?: "en",
                arabicLanguage = settings.optBoolean("arabicLanguage", false),
                onboardingComplete = settings.optBoolean("onboardingComplete", true),
                playbackSpeed = settings.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.25f, 3f),
                playbackPitch = settings.optDouble("playbackPitch", 1.0).toFloat().coerceIn(0.5f, 2f),
                linkPitchToSpeed = settings.optBoolean("linkPitchToSpeed", false),
            ),
            audioFx = AudioFxState(
                equalizerEnabled = audioFx.optBoolean("equalizerEnabled", true),
                preset = audioFx.optString("preset", "Normal"),
                bandLevelsDb = audioFx.optJSONArray("bandLevelsDb").let { bands ->
                    if (bands == null) List(10) { 0 }
                    else List(bands.length().coerceAtMost(10)) { index -> bands.optInt(index, 0) }
                },
                bassEnabled = audioFx.optBoolean("bassEnabled", false),
                bassStrength = audioFx.optInt("bassStrength", 650),
                reverbEnabled = audioFx.optBoolean("reverbEnabled", false),
                reverbStrength = audioFx.optInt("reverbStrength", 65),
                virtualizerEnabled = audioFx.optBoolean("virtualizerEnabled", false),
                virtualizerStrength = audioFx.optInt("virtualizerStrength", 500),
                volumeBoostPercent = audioFx.optInt("volumeBoostPercent", 100),
            ).normalized(),
        )
    }

    private suspend fun buildBackup(context: Context): DawiBackup {
        val database = DawiDatabase.get(context)
        val dao = database.playlistDao()
        val preferences = context.getSharedPreferences(SETTINGS_PREFERENCES, Context.MODE_PRIVATE)
        val rankIndex = preferences.getInt("chess_rank_index", 0).coerceIn(chessRanks.indices)
        val tracksByPlaylistId = dao.getAllPlaylistTracks().groupBy(PlaylistTrackEntity::playlistId)
        val playlistData = dao.getAllPlaylists().map { playlist ->
            BackupPlaylist(
                id = playlist.id,
                name = playlist.name,
                createdAt = playlist.createdAt,
                category = playlist.category,
                coverStyle = playlist.coverStyle,
                tracks = tracksByPlaylistId[playlist.id].orEmpty().map { track ->
                    BackupPlaylistTrack(
                        mediaId = track.mediaId,
                        uri = track.uri,
                        title = track.title,
                        artist = track.artist,
                        durationMs = track.durationMs,
                        position = track.position,
                    )
                },
            )
        }
        return DawiBackup(
            playlists = playlistData,
            trackStats = dao.getAllTrackStats(),
            playEvents = dao.getAllPlayEvents(),
            profile = BackupProfile(
                displayName = preferences.getString("first_name", "").orEmpty(),
                gender = preferences.getString("profile_gender", "Male") ?: "Male",
                avatarRef = preferences.getString("profile_avatar_path", null),
                chessRank = chessRanks[rankIndex],
            ),
            settings = BackupSettings(
                theme = preferences.getString("theme", "DawiMidnight") ?: "DawiMidnight",
                themeMode = preferences.getString("theme_mode", "FollowSystem") ?: "FollowSystem",
                appIconIndex = preferences.getInt("app_icon_index", 1).coerceIn(1, 10),
                syncIconWithTheme = preferences.getBoolean("sync_icon_theme", false),
                locale = preferences.getString("app_locale", "en") ?: "en",
                arabicLanguage = preferences.getBoolean("arabic", false),
                onboardingComplete = preferences.getBoolean("onboarding_complete", true),
                playbackSpeed = preferences.getFloat("playback_speed", 1f),
                playbackPitch = preferences.getFloat("playback_pitch", 1f),
                linkPitchToSpeed = preferences.getBoolean("link_pitch_to_speed", false),
            ),
            audioFx = AudioFxStateStore.read(context),
        )
    }

    private fun restorePreferences(context: Context, backup: DawiBackup) {
        val rankIndex = chessRanks.indexOf(backup.profile.chessRank).coerceAtLeast(0)
        context.getSharedPreferences(SETTINGS_PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString("first_name", backup.profile.displayName)
            .putString("profile_gender", backup.profile.gender)
            .putString("profile_avatar_path", backup.profile.avatarRef)
            .putInt("chess_rank_index", rankIndex)
            .putInt("chess_rank_order_version", 2)
            .putString("theme", backup.settings.theme)
            .putString("theme_mode", backup.settings.themeMode)
            .putInt("app_icon_index", backup.settings.appIconIndex)
            .putBoolean("sync_icon_theme", backup.settings.syncIconWithTheme)
            .putString("app_locale", backup.settings.locale)
            .putBoolean("arabic", backup.settings.arabicLanguage)
            .putBoolean("onboarding_complete", backup.settings.onboardingComplete)
            .putFloat("playback_speed", backup.settings.playbackSpeed)
            .putFloat("playback_pitch", backup.settings.playbackPitch)
            .putBoolean("link_pitch_to_speed", backup.settings.linkPitchToSpeed)
            .apply()
        AudioFxStateStore.restore(context, backup.audioFx)
        PlaybackTuningStore.restore(
            context,
            PlaybackTuning(
                speed = backup.settings.playbackSpeed,
                pitch = backup.settings.playbackPitch,
                linkPitchToSpeed = backup.settings.linkPitchToSpeed,
            ),
        )
        Log.i(TAG, "Restored DAWI settings and audio effects from schema ${backup.schemaVersion}.")
    }

    private fun JSONArray?.asObjects(): List<JSONObject> {
        if (this == null) return emptyList()
        return List(length()) { index ->
            optJSONObject(index) ?: throw JSONException("Backup list item $index is not a JSON object.")
        }
    }

    private fun JSONObject.putNullable(name: String, value: Any?): JSONObject =
        put(name, value ?: JSONObject.NULL)

    private fun JSONObject.optNullableString(name: String): String? =
        if (isNull(name)) null else optString(name).takeIf(String::isNotBlank)

    private fun JSONObject.optNullableLong(name: String): Long? =
        if (isNull(name)) null else optLong(name)

}
