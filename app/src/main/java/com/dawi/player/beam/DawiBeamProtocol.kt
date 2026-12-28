package com.dawi.player.beam

import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale

data class BeamTrack(
    val index: Int,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val mimeType: String,
    val displayName: String,
    val sourceUri: String = "",
    val sizeBytes: Long = 0L,
)

data class BeamManifest(
    val playlistName: String,
    val coverBase64: String?,
    val tracks: List<BeamTrack>,
)

data class LocalBeamTrack(
    val mediaId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
)

data class BeamTrackMatch(val remote: BeamTrack, val localMediaId: Long?)

data class BeamDiscoveryAnnouncement(
    val sessionId: String,
    val deviceName: String,
    val playlistName: String,
    val trackCount: Int,
    val port: Int,
)

object DawiBeamProtocol {
    private const val HEADER = "DAWI-BEAM/1"
    private const val DISCOVERY_HEADER = "DAWI-BEAM-DISCOVER/1"
    const val NSD_SERVICE_TYPE = "_dawibeam._tcp."
    const val DISCOVERY_UDP_PORT = 45821

    fun encodeDiscoveryPacket(announcement: BeamDiscoveryAnnouncement): ByteArray = listOf(
        DISCOVERY_HEADER,
        field(announcement.sessionId),
        field(announcement.deviceName),
        field(announcement.playlistName),
        announcement.trackCount.coerceAtLeast(0).toString(),
        announcement.port.toString(),
    ).joinToString("\t").toByteArray(Charsets.UTF_8)

    fun decodeDiscoveryPacket(bytes: ByteArray, length: Int = bytes.size): BeamDiscoveryAnnouncement? {
        if (length <= 0 || length > 2048) return null
        val text = String(bytes, 0, length, Charsets.UTF_8)
        val parts = text.split('\t')
        if (parts.size != 6 || parts[0] != DISCOVERY_HEADER) return null
        val port = parts[5].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        val trackCount = parts[4].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        return runCatching {
            BeamDiscoveryAnnouncement(
                sessionId = unfield(parts[1]).takeIf(String::isNotBlank) ?: return null,
                deviceName = unfield(parts[2]).ifBlank { "DAWI Device" },
                playlistName = unfield(parts[3]),
                trackCount = trackCount,
                port = port,
            )
        }.getOrNull()
    }

    fun normalizeManifestAddress(value: String): String? {
        val input = value.trim()
        if (input.isEmpty()) return null
        val candidate = if ("://" in input) input else "http://$input"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (
            uri.scheme != "http" ||
            uri.host.isNullOrBlank() ||
            uri.port !in 1..65535 ||
            uri.rawUserInfo != null ||
            uri.rawFragment != null
        ) return null
        val path = uri.rawPath.orEmpty().let { if (it.isBlank() || it == "/") "/manifest" else it }
        val normalized = buildString {
            append("http://")
            append(uri.rawAuthority)
            append(path)
            uri.rawQuery?.let { append('?').append(it) }
        }
        return normalized.takeIf { parseUri(it) != null }
    }

    fun parseUri(value: String): URI? {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return null
        if (uri.scheme != "http" || uri.host.isNullOrBlank() || uri.port !in 1..65535) return null
        val path = uri.path.orEmpty()
        if (path != "/manifest" && !Regex("^/track/\\d+$").matches(path)) return null
        return uri
    }

    fun isValidToken(expected: String, candidate: String?): Boolean {
        if (candidate.isNullOrBlank()) return false
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            candidate.toByteArray(Charsets.UTF_8),
        )
    }

    fun encodeManifest(manifest: BeamManifest): String = buildString {
        appendLine(HEADER)
        appendLine(field(manifest.playlistName))
        appendLine(field(manifest.coverBase64.orEmpty()))
        manifest.tracks.forEach { track ->
            appendLine(
                listOf(
                    track.index.toString(),
                    field(track.title),
                    field(track.artist),
                    field(track.album),
                    track.durationMs.toString(),
                    field(track.mimeType),
                    field(track.displayName),
                    track.sizeBytes.toString(),
                ).joinToString("\t"),
            )
        }
    }

    fun decodeManifest(content: String): BeamManifest {
        val lines = content.lineSequence().filter(String::isNotEmpty).toList()
        require(lines.size >= 3 && lines[0] == HEADER) { "Unsupported DAWI Beam manifest." }
        val tracks = lines.drop(3).map { line ->
            val fields = line.split('\t')
            require(fields.size == 8) { "Invalid track entry in DAWI Beam manifest." }
            BeamTrack(
                index = fields[0].toInt(),
                title = unfield(fields[1]),
                artist = unfield(fields[2]),
                album = unfield(fields[3]),
                durationMs = fields[4].toLong(),
                mimeType = unfield(fields[5]),
                displayName = unfield(fields[6]),
                sizeBytes = fields[7].toLong(),
            )
        }
        require(tracks.map(BeamTrack::index).distinct().size == tracks.size) {
            "DAWI Beam manifest contains duplicate track indexes."
        }
        return BeamManifest(
            playlistName = unfield(lines[1]),
            coverBase64 = unfield(lines[2]).ifEmpty { null },
            tracks = tracks,
        )
    }

    fun deduplicateTracks(
        remoteTracks: List<BeamTrack>,
        localTracks: List<LocalBeamTrack>,
    ): List<BeamTrackMatch> {
        val available = localTracks.toMutableList()
        return remoteTracks.map { remote ->
            val match = available.firstOrNull { local ->
                normalize(local.title) == normalize(remote.title) &&
                    normalize(local.artist) == normalize(remote.artist) &&
                    kotlin.math.abs(local.durationMs - remote.durationMs) <= 2_000L
            }
            if (match != null) available.remove(match)
            BeamTrackMatch(remote, match?.mediaId)
        }
    }

    private fun field(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun unfield(value: String): String =
        String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)
}
