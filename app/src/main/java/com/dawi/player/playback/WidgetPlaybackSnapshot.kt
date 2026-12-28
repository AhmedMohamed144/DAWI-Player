package com.dawi.player.playback

import androidx.annotation.MainThread
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

data class WidgetPlaybackSnapshot(
    val mediaKey: String?,
    val title: String,
    val artist: String,
    val album: String,
    val uri: android.net.Uri?,
    val artworkUri: android.net.Uri? = null,
    val artworkData: ByteArray? = null,
    val playing: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffleModeEnabled: Boolean,
    val repeatMode: Int,
)

@MainThread
fun captureWidgetPlaybackSnapshot(player: Player): WidgetPlaybackSnapshot {
    val item = player.currentMediaItem
    val metadata = item?.mediaMetadata
    return WidgetPlaybackSnapshot(
        mediaKey = item?.mediaId,
        title = metadata?.title?.toString().orEmpty(),
        artist = metadata?.artist?.toString().orEmpty(),
        album = metadata?.albumTitle?.toString().orEmpty(),
        uri = item?.localConfiguration?.uri,
        artworkUri = metadata?.artworkUri,
        artworkData = metadata?.artworkData,
        playing = player.isPlaying,
        positionMs = player.currentPosition,
        durationMs = player.duration,
        shuffleModeEnabled = player.shuffleModeEnabled,
        repeatMode = player.repeatMode,
    )
}

internal suspend fun <T> dispatchWidgetSnapshot(
    captureDispatcher: CoroutineDispatcher,
    ioDispatcher: CoroutineDispatcher,
    capture: () -> T,
    update: suspend (T) -> Unit,
) {
    val snapshot = withContext(captureDispatcher) { capture() }
    withContext(ioDispatcher) { update(snapshot) }
}
