package com.dawi.player.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackStats(stats: TrackStatsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackStatsBatch(stats: List<TrackStatsEntity>)

    @Insert
    suspend fun insertPlayEvent(event: PlayEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayEvents(events: List<PlayEventEntity>)

    @Query("SELECT * FROM track_stats WHERE mediaKey = :mediaKey")
    suspend fun getTrackStats(mediaKey: String): TrackStatsEntity?

    @Query("UPDATE track_stats SET isFavorite = :favorite WHERE mediaKey = :mediaKey")
    suspend fun setFavorite(mediaKey: String, favorite: Boolean)

    @Query("SELECT * FROM track_stats WHERE isFavorite = 1")
    fun observeFavorites(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT 50")
    suspend fun getRecentlyPlayed(): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats WHERE dateAddedMs >= :since ORDER BY dateAddedMs DESC")
    suspend fun getRecentlyAdded(since: Long): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats ORDER BY playCount DESC LIMIT 50")
    suspend fun getMostPlayed(): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats WHERE dateAddedMs > 0 AND dateAddedMs < :addedBefore AND playCount <= 1 AND (lastPlayedAt IS NULL OR lastPlayedAt < :playedBefore)")
    suspend fun getForgottenGems(addedBefore: Long, playedBefore: Long): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats")
    suspend fun getAllTrackStats(): List<TrackStatsEntity>

    @Query("SELECT * FROM play_events ORDER BY startedAt")
    suspend fun getAllPlayEvents(): List<PlayEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyricsCache(cache: LyricsCacheEntity)

    @Query("SELECT * FROM lyrics_cache WHERE mediaKey = :mediaKey")
    suspend fun getLyricsCache(mediaKey: String): LyricsCacheEntity?

    @Query("SELECT * FROM lyrics_cache")
    suspend fun getAllLyricsCache(): List<LyricsCacheEntity>

    @Query("DELETE FROM lyrics_cache WHERE mediaKey = :mediaKey AND source = 'manual'")
    suspend fun deleteManualLyrics(mediaKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackOverride(override: TrackOverrideEntity)

    @Query("SELECT * FROM track_overrides WHERE mediaKey = :mediaKey")
    suspend fun getTrackOverride(mediaKey: String): TrackOverrideEntity?

    @Query("SELECT * FROM track_overrides")
    suspend fun getAllTrackOverrides(): List<TrackOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbumOverride(override: AlbumOverrideEntity)

    @Query("SELECT * FROM album_overrides WHERE albumKey = :albumKey")
    suspend fun getAlbumOverride(albumKey: String): AlbumOverrideEntity?

    @Query("SELECT * FROM album_overrides")
    suspend fun getAllAlbumOverrides(): List<AlbumOverrideEntity>

    @Query("DELETE FROM album_overrides WHERE albumKey = :albumKey")
    suspend fun deleteAlbumOverride(albumKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackBookmark(bookmark: TrackBookmarkEntity)

    @Query("SELECT * FROM track_bookmarks WHERE mediaKey = :mediaKey")
    suspend fun getTrackBookmark(mediaKey: String): TrackBookmarkEntity?

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    suspend fun getTracks(playlistId: Long): List<PlaylistTrackEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId, position")
    suspend fun getAllPlaylistTracks(): List<PlaylistTrackEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBackupPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<PlaylistTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(tracks: List<PlaylistTrackEntity>)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun updatePosition(playlistId: Long, mediaId: Long, position: Int)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeTrack(playlistId: Long, mediaId: Long)

    @Query("DELETE FROM playlist_tracks WHERE mediaId = :mediaId")
    suspend fun removeTrackEverywhere(mediaId: Long)

    @Query("DELETE FROM track_stats WHERE mediaKey = :mediaKey")
    suspend fun deleteTrackStats(mediaKey: String)

    @Query("DELETE FROM play_events WHERE mediaKey = :mediaKey")
    suspend fun deletePlayEvents(mediaKey: String)

    @Query("DELETE FROM lyrics_cache WHERE mediaKey = :mediaKey")
    suspend fun deleteLyricsCache(mediaKey: String)

    @Query("DELETE FROM track_overrides WHERE mediaKey = :mediaKey")
    suspend fun deleteTrackOverride(mediaKey: String)

    @Query("DELETE FROM track_bookmarks WHERE mediaKey = :mediaKey")
    suspend fun deleteTrackBookmark(mediaKey: String)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun updateTrackPosition(playlistId: Long, mediaId: Long, position: Int)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)
}
