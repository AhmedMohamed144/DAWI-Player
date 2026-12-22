package com.pulseplay.data

import androidx.room.withTransaction
import com.pulseplay.library.MediaEntry
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(private val database: PulsePlayDatabase) {
    private val dao = database.playlistDao()

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        dao.observeTracks(playlistId)

    fun observeFavorites(): Flow<List<TrackStatsEntity>> = dao.observeFavorites()

    suspend fun createPlaylist(name: String): Long {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Playlist name cannot be empty." }
        return dao.insertPlaylist(PlaylistEntity(name = normalizedName))
    }

    suspend fun addTracks(playlistId: Long, entries: List<MediaEntry>) {
        database.withTransaction {
            val current = dao.getTracks(playlistId)
            val knownIds = current.mapTo(mutableSetOf()) { it.mediaId }
            val additions = entries.filterNot { it.id in knownIds }
            val start = current.size
            dao.insertTracks(
                additions.mapIndexed { index, entry ->
                    PlaylistTrackEntity(
                        playlistId = playlistId,
                        mediaId = entry.id,
                        uri = entry.uri.toString(),
                        title = entry.title,
                        artist = entry.artist,
                        durationMs = entry.durationMs,
                        position = start + index,
                    )
                },
            )
        }
    }

    suspend fun reorderTracks(playlistId: Long, orderedMediaIds: List<Long>) {
        database.withTransaction {
            orderedMediaIds.forEachIndexed { position, mediaId ->
                dao.updatePosition(playlistId, mediaId, position)
            }
        }
    }

    suspend fun removeTrack(playlistId: Long, mediaId: Long) =
        dao.removeTrack(playlistId, mediaId)

    suspend fun pruneOrphanedTracks(liveTracks: Collection<LivePlaylistTrack>): Set<Long> =
        database.withTransaction {
            val allTracks = dao.getAllPlaylistTracks()
            val liveIds = liveTracks.mapTo(mutableSetOf(), LivePlaylistTrack::mediaId)
            val orphanedTracks = orphanedPlaylistTracks(allTracks, liveTracks)
            orphanedTracks.forEach { track ->
                dao.removeTrack(track.playlistId, track.mediaId)
            }
            val orphanedIds = orphanedTracks.asSequence()
                .filterNot { it.mediaId in liveIds }
                .map(PlaylistTrackEntity::mediaId)
                .toMutableSet()
            dao.getAllTrackStats().mapNotNullTo(orphanedIds) { stats ->
                stats.mediaKey.toLongOrNull()?.takeUnless(liveIds::contains)
            }
            orphanedIds.forEach { mediaId ->
                dao.removeTrackEverywhere(mediaId)
                dao.deleteTrackStats(mediaId.toString())
                dao.deletePlayEvents(mediaId.toString())
                dao.deleteLyricsCache(mediaId.toString())
                dao.deleteTrackOverride(mediaId.toString())
                dao.deleteTrackBookmark(mediaId.toString())
            }
            val prunedKeys = orphanedTracks.mapTo(mutableSetOf()) { it.playlistId to it.mediaId }
            compactPlaylistPositions(
                allTracks.filterNot { track ->
                    track.mediaId in orphanedIds || (track.playlistId to track.mediaId) in prunedKeys
                },
            )
            orphanedIds
        }

    suspend fun removeDeletedTrack(mediaId: Long) {
        database.withTransaction {
            dao.removeTrackEverywhere(mediaId)
            dao.deleteTrackStats(mediaId.toString())
            dao.deletePlayEvents(mediaId.toString())
            dao.deleteLyricsCache(mediaId.toString())
            dao.deleteTrackOverride(mediaId.toString())
            dao.deleteTrackBookmark(mediaId.toString())
        }
    }

    private suspend fun compactPlaylistPositions(tracks: List<PlaylistTrackEntity>) {
        tracks.groupBy(PlaylistTrackEntity::playlistId).forEach { (playlistId, playlistTracks) ->
            playlistTracks.sortedBy(PlaylistTrackEntity::position).forEachIndexed { index, track ->
                if (track.position != index) dao.updateTrackPosition(playlistId, track.mediaId, index)
            }
        }
    }

    suspend fun deletePlaylist(playlistId: Long) =
        dao.deletePlaylist(playlistId)

    suspend fun seedTrackStats(entries: List<MediaEntry>) {
        database.withTransaction {
            entries.forEach { entry ->
                val key = entry.mediaKey
                val existing = dao.getTrackStats(key)
                if (existing == null) {
                    dao.upsertTrackStats(
                        TrackStatsEntity(
                            mediaKey = key,
                            dateAddedMs = entry.dateAddedSec * 1000L,
                        ),
                    )
                }
            }
        }
    }

    suspend fun setFavorite(entry: MediaEntry, favorite: Boolean) {
        database.withTransaction {
            val key = entry.mediaKey
            val existing = dao.getTrackStats(key)
            dao.upsertTrackStats(
                (existing ?: TrackStatsEntity(
                    mediaKey = key,
                    dateAddedMs = entry.dateAddedSec * 1000L,
                )).copy(isFavorite = favorite),
            )
        }
    }

    suspend fun isFavorite(entry: MediaEntry): Boolean =
        dao.getTrackStats(entry.mediaKey)?.isFavorite == true
}
