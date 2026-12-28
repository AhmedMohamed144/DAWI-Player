package com.dawi.player.playback

data class RestoredQueue(
    val mediaIds: List<String>,
    val startIndex: Int,
    val startPositionMs: Long,
)

object PlaybackSessionRules {
    const val MAX_QUEUE_SIZE = 200

    fun resolveQueue(
        savedTrackId: String?,
        savedQueueIds: List<String>,
        savedIndex: Int,
        savedPositionMs: Long,
        availableIds: Set<String>,
    ): RestoredQueue? {
        val trackId = savedTrackId?.takeIf(availableIds::contains) ?: return null
        val queue = savedQueueIds.asSequence()
            .filter(availableIds::contains)
            .distinct()
            .take(MAX_QUEUE_SIZE)
            .toMutableList()
        if (queue.isEmpty()) queue.add(trackId)
        if (trackId !in queue) {
            if (queue.size == MAX_QUEUE_SIZE) queue.removeAt(queue.lastIndex)
            queue.add(savedIndex.coerceIn(0, queue.size), trackId)
        }
        val index = queue.indexOf(trackId)
        return RestoredQueue(queue, index, savedPositionMs.coerceAtLeast(0L))
    }

    fun targetForMiniPlayer(
        activeTrackId: String?,
        restoredTrackId: String?,
        libraryTrackIds: List<String>,
    ): String? =
        activeTrackId?.takeIf(String::isNotBlank)
            ?: restoredTrackId?.takeIf(String::isNotBlank)
            ?: libraryTrackIds.firstOrNull()

    fun startPositionMs(isColdStartRestore: Boolean, savedPositionMs: Long): Long =
        if (isColdStartRestore) savedPositionMs.coerceAtLeast(0L) else 0L
}
