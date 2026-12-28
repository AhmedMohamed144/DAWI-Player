package com.dawi.player.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistPruningTest {
    @Test
    fun removesTracksMissingOrWithStaleUrisAfterDeleteAndRescan() {
        val saved = listOf(
            track(mediaId = 1L, uri = "content://media/1"),
            track(mediaId = 2L, uri = "content://media/2"),
            track(mediaId = 3L, uri = "content://media/old-uri"),
        )

        val orphaned = orphanedPlaylistTrackIds(
            saved,
            listOf(
                LivePlaylistTrack(mediaId = 1L, uri = "content://media/1"),
                LivePlaylistTrack(mediaId = 3L, uri = "content://media/3"),
            ),
        )

        assertEquals(setOf(2L, 3L), orphaned)
    }

    private fun track(mediaId: Long, uri: String) = PlaylistTrackEntity(
        playlistId = 1L,
        mediaId = mediaId,
        uri = uri,
        title = "Track $mediaId",
        artist = "Artist",
        durationMs = 1_000L,
        position = mediaId.toInt(),
    )
}
