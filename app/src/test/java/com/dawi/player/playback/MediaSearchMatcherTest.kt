package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaSearchMatcherTest {
    private val tracks = listOf(
        SearchTrack(1, "Al-Fatiha", "Reciter", "Quran", isQuran = true),
        SearchTrack(2, "Al-Baqarah", "Reciter", "Quran", isQuran = true),
        SearchTrack(3, "Night Drive", "Aster", "Road", isQuran = false),
        SearchTrack(4, "Ocean", "Aster", "Road", isQuran = false),
    )

    @Test
    fun matchesPlayAllAndShuffleCommands() {
        assertEquals(
            MediaSearchResult.Play(listOf(1, 2, 3, 4), startIndex = 0, shuffle = true),
            MediaSearchMatcher.match("shuffle all", tracks),
        )
        assertEquals(
            MediaSearchResult.Play(listOf(1, 2, 3, 4), startIndex = 0, shuffle = true),
            MediaSearchMatcher.match("shuffle", tracks),
        )
    }

    @Test
    fun matchesQuranSurahsArtistsAndPlaylistTracks() {
        assertEquals(
            MediaSearchResult.Play(listOf(1, 2), startIndex = 1, shuffle = false),
            MediaSearchMatcher.match("surah baqara", tracks),
        )
        assertEquals(
            MediaSearchResult.Play(listOf(3, 4), startIndex = 0, shuffle = false),
            MediaSearchMatcher.match("Aster", tracks),
        )
        assertEquals(
            MediaSearchResult.Play(listOf(3, 4), startIndex = 0, shuffle = false),
            MediaSearchMatcher.match(
                "Road Mix",
                tracks,
                playlists = listOf(SearchPlaylist(10, "Road Mix", listOf(3, 4))),
            ),
        )
    }
}
