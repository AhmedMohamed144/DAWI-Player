package com.dawi.player.data

data class LivePlaylistTrack(
    val mediaId: Long,
    val uri: String,
)

fun orphanedPlaylistTrackIds(
    tracks: List<PlaylistTrackEntity>,
    liveTracks: Collection<LivePlaylistTrack>,
): Set<Long> =
    orphanedPlaylistTracks(tracks, liveTracks)
        .map(PlaylistTrackEntity::mediaId)
        .toSet()

fun orphanedPlaylistTracks(
    tracks: List<PlaylistTrackEntity>,
    liveTracks: Collection<LivePlaylistTrack>,
): List<PlaylistTrackEntity> {
    val liveById = liveTracks.associateBy(LivePlaylistTrack::mediaId)
    return tracks.filter { track -> liveById[track.mediaId]?.uri != track.uri }
}
