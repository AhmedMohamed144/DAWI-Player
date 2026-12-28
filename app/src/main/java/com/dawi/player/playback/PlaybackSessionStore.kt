package com.dawi.player.playback

import android.content.Context
import androidx.annotation.MainThread
import androidx.media3.common.Player

data class PlaybackSessionSnapshot(
    val trackId: String?,
    val trackUri: String?,
    val queueIds: List<String>,
    val index: Int,
    val positionMs: Long,
    val repeatMode: Int,
    val shuffleModeEnabled: Boolean,
)

object PlaybackSessionStore {
    private const val PREFERENCES = "dawi_playback_session"
    private const val KEY_TRACK_ID = "last_track_id"
    private const val KEY_TRACK_URI = "last_track_uri"
    private const val KEY_QUEUE_IDS = "last_queue_ids"
    private const val KEY_INDEX = "last_index"
    private const val KEY_POSITION = "last_position_ms"
    private const val KEY_REPEAT = "repeat_mode"
    private const val KEY_SHUFFLE = "shuffle_mode"

    fun read(context: Context): PlaybackSessionSnapshot {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val queueIds = preferences.getString(KEY_QUEUE_IDS, null)
            ?.split(',')
            ?.filter(String::isNotBlank)
            .orEmpty()
            .take(PlaybackSessionRules.MAX_QUEUE_SIZE)
        return PlaybackSessionSnapshot(
            trackId = preferences.getString(KEY_TRACK_ID, null),
            trackUri = preferences.getString(KEY_TRACK_URI, null),
            queueIds = queueIds,
            index = preferences.getInt(KEY_INDEX, 0).coerceAtLeast(0),
            positionMs = preferences.getLong(KEY_POSITION, 0L).coerceAtLeast(0L),
            repeatMode = preferences.getInt(KEY_REPEAT, Player.REPEAT_MODE_OFF)
                .coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL),
            shuffleModeEnabled = preferences.getBoolean(KEY_SHUFFLE, false),
        )
    }

    fun write(context: Context, snapshot: PlaybackSessionSnapshot, synchronous: Boolean = false): Boolean {
        val editor = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString(KEY_TRACK_ID, snapshot.trackId)
            .putString(KEY_TRACK_URI, snapshot.trackUri)
            .putString(KEY_QUEUE_IDS, snapshot.queueIds.take(PlaybackSessionRules.MAX_QUEUE_SIZE).joinToString(","))
            .putInt(KEY_INDEX, snapshot.index.coerceAtLeast(0))
            .putLong(KEY_POSITION, snapshot.positionMs.coerceAtLeast(0L))
            .putInt(KEY_REPEAT, snapshot.repeatMode.coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL))
            .putBoolean(KEY_SHUFFLE, snapshot.shuffleModeEnabled)
        if (synchronous) {
            return editor.commit()
        } else {
            editor.apply()
            return true
        }
    }

    @MainThread
    fun persist(context: Context, player: Player, synchronous: Boolean = false): Boolean {
        val currentIndex = player.currentMediaItemIndex
        val currentItem = player.currentMediaItem
        val size = player.mediaItemCount
        val start = if (size > PlaybackSessionRules.MAX_QUEUE_SIZE) {
            (currentIndex - PlaybackSessionRules.MAX_QUEUE_SIZE / 2)
                .coerceIn(0, size - PlaybackSessionRules.MAX_QUEUE_SIZE)
        } else {
            0
        }
        val end = minOf(size, start + PlaybackSessionRules.MAX_QUEUE_SIZE)
        val queueIds = (start until end).mapNotNull { index -> player.getMediaItemAt(index).mediaId }
        return write(
            context,
            PlaybackSessionSnapshot(
                trackId = currentItem?.mediaId,
                trackUri = currentItem?.localConfiguration?.uri?.toString(),
                queueIds = queueIds,
                index = if (currentIndex >= start) currentIndex - start else 0,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                repeatMode = player.repeatMode,
                shuffleModeEnabled = player.shuffleModeEnabled,
            ),
            synchronous,
        )
    }
}
