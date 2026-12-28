package com.dawi.player

import android.content.Intent
import android.net.Uri
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicLong

sealed interface DeepLinkTarget {
    data class Playlist(val value: String) : DeepLinkTarget
    data class Track(val value: String) : DeepLinkTarget
    data class Surah(val value: String) : DeepLinkTarget
    data class Search(val query: String) : DeepLinkTarget
    data object NowPlaying : DeepLinkTarget
}

data class DeepLinkRequest(val id: Long, val target: DeepLinkTarget) {
    companion object {
        private val nextId = AtomicLong()
        private const val MAX_VALUE_LENGTH = 180

        fun from(intent: Intent?): DeepLinkRequest? {
            if (intent == null) return null
            val extras = intent.extras
            val target = when (intent.action) {
                "com.dawi.player.OPEN_PLAYLIST" ->
                    value(extras?.getString("playlistId") ?: extras?.getString("playlist_id"), extras?.getString("playlistName") ?: extras?.getString("playlist_name"))
                        ?.let { DeepLinkTarget.Playlist(it) }
                "com.dawi.player.PLAY_TRACK" ->
                    value(extras?.getString("trackId") ?: extras?.getString("track_id"), extras?.getString("trackTitle") ?: extras?.getString("track_title"))
                        ?.let { DeepLinkTarget.Track(it) }
                "com.dawi.player.PLAY_SURAH" ->
                    value(extras?.getString("surah") ?: extras?.getString("surah_name"), extras?.getString("surahName"))
                        ?.let { DeepLinkTarget.Surah(it) }
                "android.media.action.MEDIA_PLAY_FROM_SEARCH" ->
                    value(extras?.getString("query"), extras?.getString("android.intent.extra.TEXT"))
                        ?.let { DeepLinkTarget.Search(it) }
                "com.dawi.player.PLAY_ALL" -> DeepLinkTarget.Search("play all")
                "com.dawi.player.PLAY_QURAN" -> DeepLinkTarget.Search("quran")
                "com.dawi.player.PLAY_FAVORITES" -> DeepLinkTarget.Search("favorites")
                "com.dawi.player.OPEN_PLAYLISTS" -> DeepLinkTarget.Search("playlists")
                else -> fromUri(intent.data)
            } ?: extras?.let { values ->
                when {
                    value(values.getString("playlistId"), values.getString("playlistName")) != null ->
                        DeepLinkTarget.Playlist(checkNotNull(value(values.getString("playlistId"), values.getString("playlistName"))))
                    value(values.getString("trackId"), values.getString("trackTitle")) != null ->
                        DeepLinkTarget.Track(checkNotNull(value(values.getString("trackId"), values.getString("trackTitle"))))
                    value(values.getString("surah"), values.getString("surahName")) != null ->
                        DeepLinkTarget.Surah(checkNotNull(value(values.getString("surah"), values.getString("surahName"))))
                    else -> null
                }
            }
            return target?.let { DeepLinkRequest(nextId.incrementAndGet(), it) }
        }

        private fun fromUri(uri: Uri?): DeepLinkTarget? {
            uri ?: return null
            return parseUriString(uri.toString())
        }

        fun parseUriString(value: String): DeepLinkTarget? {
            val uri = try {
                URI(value)
            } catch (_: java.net.URISyntaxException) {
                return null
            } catch (_: IllegalArgumentException) {
                return null
            }
            val query = try {
                uri.rawQuery.orEmpty().split('&').mapNotNull { item ->
                    val parts = item.split('=', limit = 2)
                    parts.firstOrNull()?.let { decode(it) to decode(parts.getOrElse(1) { "" }) }
                }.toMap()
            } catch (_: IllegalArgumentException) {
                return null
            }
            val playlist = query["playlist"] ?: query["playlistId"]
            val track = query["track"] ?: query["trackId"]
            val surah = query["surah"]
            val target = when {
                !playlist.isNullOrBlank() -> DeepLinkTarget.Playlist(playlist)
                !track.isNullOrBlank() -> DeepLinkTarget.Track(track)
                !surah.isNullOrBlank() -> DeepLinkTarget.Surah(surah)
                else -> {
                    val segments = try {
                        uri.rawPath.orEmpty().split('/').filter(String::isNotBlank).map(::decode)
                    } catch (_: IllegalArgumentException) {
                        return null
                    }
                    val kind = uri.host?.takeIf { uri.scheme == "dawi" || uri.scheme == "com.dawi.player" }
                        ?: segments.firstOrNull()
                    val pathValue = segments.lastOrNull()?.takeUnless { it.equals(kind, true) }
                    val pathTarget = pathValue ?: query["id"] ?: query["name"]
                    when (kind?.lowercase()) {
                        "playlist" -> pathTarget?.let { DeepLinkTarget.Playlist(it) }
                        "track", "song" -> pathTarget?.let { DeepLinkTarget.Track(it) }
                        "surah" -> pathTarget?.let { DeepLinkTarget.Surah(it) }
                        "search" -> pathTarget?.let { DeepLinkTarget.Search(it) }
                        "play-all" -> DeepLinkTarget.Search("play all")
                        "quran" -> DeepLinkTarget.Search("quran")
                        "favorites" -> DeepLinkTarget.Search("favorites")
                        "playlists" -> DeepLinkTarget.Search("playlists")
                        "now-playing", "player" -> DeepLinkTarget.NowPlaying
                        else -> null
                    }
                }
            } ?: return null
            return when (target) {
                is DeepLinkTarget.Playlist -> target.value.takeSafe()?.let { DeepLinkTarget.Playlist(it) }
                is DeepLinkTarget.Track -> target.value.takeSafe()?.let { DeepLinkTarget.Track(it) }
                is DeepLinkTarget.Surah -> target.value.takeSafe()?.let { DeepLinkTarget.Surah(it) }
                is DeepLinkTarget.Search -> target.query.takeSafe()?.let { DeepLinkTarget.Search(it) }
                else -> target
            }
        }

        private fun value(primary: String?, fallback: String?): String? =
            (primary ?: fallback)?.takeSafe()

        private fun decode(value: String): String =
            URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")

        private fun String.takeSafe(): String? =
            trim().takeIf { it.isNotEmpty() && it.length <= MAX_VALUE_LENGTH && it.none { char -> char.isISOControl() } }
    }
}
