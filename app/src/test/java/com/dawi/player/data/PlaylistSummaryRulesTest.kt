package com.dawi.player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistSummaryRulesTest {
    @Test
    fun summaryReflectsInsertedAndRemovedTrackFlows() {
        val tracks = listOf(
            PlaylistTrackEntity(playlistId = 4, mediaId = 1, uri = "content://one", title = "One", artist = "", durationMs = 30_000, position = 0),
            PlaylistTrackEntity(playlistId = 4, mediaId = 2, uri = "content://two", title = "Two", artist = "", durationMs = 45_000, position = 1),
        )

        assertEquals(PlaylistSummaryRow(4, 2, 75_000), PlaylistSummaryRules.fromTracks(4, tracks))
        assertEquals(PlaylistSummaryRow(4, 1, 45_000), PlaylistSummaryRules.fromTracks(4, tracks.drop(1)))
        assertEquals(PlaylistSummaryRow(4, 0, 0), PlaylistSummaryRules.fromTracks(4, emptyList()))
    }

    @Test
    fun podcastAndLectureCategoriesEnablePodcastConveniencesOnly() {
        assertTrue(PlaylistCategory.hasPodcastConveniences(PlaylistCategory.PODCAST.key))
        assertTrue(PlaylistCategory.hasPodcastConveniences(PlaylistCategory.LECTURE.key))
        assertFalse(PlaylistCategory.hasPodcastConveniences(PlaylistCategory.MUSIC.key))
        assertFalse(PlaylistCategory.hasPodcastConveniences(PlaylistCategory.QURAN.key))
    }
}
