package com.dawi.player.beam

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

data class BeamTransferProgress(
    val currentIndex: Int,
    val totalTracks: Int,
    val currentFileName: String,
    val fraction: Float,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long? = null,
)

data class BeamPreview(
    val endpoint: URI,
    val auth: String,
    val manifest: BeamManifest,
    val coverBytes: ByteArray?,
    val matches: List<BeamTrackMatch>,
) {
    val matchedCount: Int get() = matches.count { it.localMediaId != null }
    val missingCount: Int get() = matches.count { it.localMediaId == null }
    val missingBytes: Long
        get() = matches.filter { it.localMediaId == null }.sumOf { it.remote.sizeBytes.coerceAtLeast(0L) }
}

data class BeamImportResult(
    val manifest: BeamManifest,
    val orderedEntries: List<com.dawi.player.library.MediaEntry>,
    val bytesTransferred: Long,
    val coverBytes: ByteArray?,
    val cancelled: Boolean = false,
)

private data class DownloadedTrack(
    val entry: com.dawi.player.library.MediaEntry,
    val bytesWritten: Long,
)

object DawiBeamClient {
    private const val STREAM_BUFFER_SIZE = 16 * 1024
    private const val PROGRESS_EMIT_STEP_BYTES = 64L * 1024L

    private val _transferProgress = MutableStateFlow<BeamTransferProgress?>(null)
    val transferProgress: StateFlow<BeamTransferProgress?> = _transferProgress.asStateFlow()

    private val activeCancelled = AtomicBoolean(false)

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    fun cancelTransfer() {
        activeCancelled.set(true)
        val connection = activeConnection
        if (connection != null) {
            Thread({
                runCatching { connection.disconnect() }
            }, "dawi-beam-cancel").apply {
                isDaemon = true
                start()
            }
        }
    }

    suspend fun previewPlaylist(
        context: Context,
        manifestUrl: String,
        fallbackCode: String?,
        localEntries: List<com.dawi.player.library.MediaEntry>,
        isCancelled: () -> Boolean = { false },
    ): BeamPreview = withContext(Dispatchers.IO) {
        val ctx = currentCoroutineContext()
        val checkCancelled = { activeCancelled.get() || isCancelled() || !ctx.isActive }
        if (checkCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
        val endpoint = DawiBeamProtocol.parseUri(manifestUrl)
            ?: throw DawiBeamException(DawiBeamErrorCode.INVALID_ADDRESS, "Enter a valid DAWI Beam address.")
        require(endpoint.path == "/manifest") { "The DAWI Beam address must point to /manifest." }
        val auth = endpoint.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("token=") }
            ?.substringAfter('=')
            ?.takeIf(String::isNotBlank)
            ?.let { "token=$it" }
            ?: fallbackCode?.takeIf { it.matches(Regex("\\d{6}")) }?.let {
                "code=${URLEncoder.encode(it, "UTF-8")}"
            }
            ?: throw DawiBeamException(DawiBeamErrorCode.INVALID_CODE, DawiBeamNetwork.INVALID_CODE_MESSAGE)
        val manifest = readManifest(context, endpoint, auth, checkCancelled)
        if (checkCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
        val coverBytes = manifest.coverBase64?.let { encoded ->
            if (encoded.length > 12 * 1024 * 1024) {
                throw DawiBeamException(DawiBeamErrorCode.COVER_INVALID, "The playlist cover is too large.")
            }
            val decoded = try {
                android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
            } catch (error: IllegalArgumentException) {
                throw DawiBeamException(DawiBeamErrorCode.COVER_INVALID, "The playlist cover is invalid.", error)
            }
            if (decoded.size > 8 * 1024 * 1024) {
                throw DawiBeamException(DawiBeamErrorCode.COVER_INVALID, "The playlist cover is too large.")
            }
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw DawiBeamException(
                    DawiBeamErrorCode.COVER_INVALID,
                    "The playlist cover is not a supported image.",
                )
            }
            decoded
        }
        val localMatches = DawiBeamProtocol.deduplicateTracks(
            manifest.tracks,
            localEntries.map {
                LocalBeamTrack(it.id, it.title, it.artist, it.durationMs)
            },
        )
        BeamPreview(endpoint, auth, manifest, coverBytes, localMatches)
    }

    suspend fun transferPreview(
        context: Context,
        preview: BeamPreview,
        localEntries: List<com.dawi.player.library.MediaEntry>,
        isCancelled: () -> Boolean = { false },
        onProgress: (BeamTransferProgress) -> Unit = {},
        onPartialResult: (BeamImportResult) -> Unit = {},
    ): BeamImportResult = withContext(Dispatchers.IO) {
        activeCancelled.set(false)
        transferPreviewInternal(context, preview, localEntries, isCancelled, onProgress, onPartialResult)
    }

    suspend fun importPlaylist(
        context: Context,
        manifestUrl: String,
        fallbackCode: String?,
        localEntries: List<com.dawi.player.library.MediaEntry>,
        isCancelled: () -> Boolean = { false },
        onProgress: (BeamTransferProgress) -> Unit = {},
        onPartialResult: (BeamImportResult) -> Unit = {},
    ): BeamImportResult = withContext(Dispatchers.IO) {
        activeCancelled.set(false)
        val initial = BeamTransferProgress(
            currentIndex = 0,
            totalTracks = 0,
            currentFileName = "",
            fraction = 0f,
            bytesTransferred = 0L,
            totalBytes = null,
        )
        _transferProgress.value = initial
        onProgress(initial)
        try {
            val preview = previewPlaylist(context, manifestUrl, fallbackCode, localEntries, isCancelled)
            transferPreviewInternal(context, preview, localEntries, isCancelled, onProgress, onPartialResult)
        } finally {
            _transferProgress.value = null
        }
    }

    private suspend fun transferPreviewInternal(
        context: Context,
        preview: BeamPreview,
        localEntries: List<com.dawi.player.library.MediaEntry>,
        isCancelled: () -> Boolean,
        onProgress: (BeamTransferProgress) -> Unit,
        onPartialResult: (BeamImportResult) -> Unit,
    ): BeamImportResult = withContext(Dispatchers.IO) {
        val ctx = currentCoroutineContext()
        val checkCancelled = { activeCancelled.get() || isCancelled() || !ctx.isActive }
        val localById = localEntries.associateBy(com.dawi.player.library.MediaEntry::id)
        val ordered = ArrayList<com.dawi.player.library.MediaEntry>(preview.manifest.tracks.size)
        val missingMatches = preview.matches.filter { it.localMediaId == null }
        val totalToDownload = missingMatches.size
        val totalExpectedBytes = if (missingMatches.isNotEmpty() && missingMatches.all { it.remote.sizeBytes > 0L }) {
            missingMatches.sumOf { it.remote.sizeBytes }.takeIf { it > 0L }
        } else {
            null
        }
        var downloaded = 0
        var transferred = 0L
        var cancelled = false

        fun emit(progress: BeamTransferProgress) {
            _transferProgress.value = progress
            onProgress(progress)
        }

        try {
            if (totalToDownload == 0) {
                emit(
                    computeTransferProgress(
                        completedTracks = 0,
                        totalTracks = 0,
                        currentFileName = "",
                        completedBytes = 0L,
                        currentTrackBytes = 0L,
                        currentTrackExpectedBytes = null,
                        totalExpectedBytes = null,
                        isActiveTrack = false,
                    ),
                )
            }
            for (match in preview.matches) {
                if (checkCancelled()) {
                    cancelled = true
                    break
                }
                val existing = match.localMediaId?.let(localById::get)
                if (existing != null) {
                    ordered += existing
                } else {
                    val fileName = sanitizeFileName(match.remote)
                    emit(
                        computeTransferProgress(
                            completedTracks = downloaded,
                            totalTracks = totalToDownload,
                            currentFileName = fileName,
                            completedBytes = transferred,
                            currentTrackBytes = 0L,
                            currentTrackExpectedBytes = match.remote.sizeBytes.takeIf { it > 0L },
                            totalExpectedBytes = totalExpectedBytes,
                            isActiveTrack = true,
                        ),
                    )
                    val completedTrack = try {
                        downloadTrack(
                            context = context,
                            endpoint = preview.endpoint,
                            auth = preview.auth,
                            track = match.remote,
                            isCancelled = checkCancelled,
                        ) { bytesRead, expectedBytes ->
                            emit(
                                computeTransferProgress(
                                    completedTracks = downloaded,
                                    totalTracks = totalToDownload,
                                    currentFileName = fileName,
                                    completedBytes = transferred,
                                    currentTrackBytes = bytesRead,
                                    currentTrackExpectedBytes = expectedBytes,
                                    totalExpectedBytes = totalExpectedBytes,
                                    isActiveTrack = true,
                                ),
                            )
                        }
                    } catch (error: CancellationException) {
                        cancelled = true
                        break
                    }
                    ordered += completedTrack.entry
                    downloaded++
                    transferred += completedTrack.bytesWritten.coerceAtLeast(0L)
                    emit(
                        computeTransferProgress(
                            completedTracks = downloaded,
                            totalTracks = totalToDownload,
                            currentFileName = fileName,
                            completedBytes = transferred,
                            currentTrackBytes = 0L,
                            currentTrackExpectedBytes = null,
                            totalExpectedBytes = totalExpectedBytes,
                            isActiveTrack = false,
                        ),
                    )
                }
            }
        } finally {
            _transferProgress.value = null
        }

        val result = BeamImportResult(
            manifest = preview.manifest,
            orderedEntries = ordered,
            bytesTransferred = transferred,
            coverBytes = preview.coverBytes,
            cancelled = cancelled,
        )
        if (cancelled && !ctx.isActive) {
            if (ordered.isNotEmpty()) onPartialResult(result)
            throw CancellationException("DAWI Beam transfer cancelled.")
        }
        result
    }

    private fun readManifest(
        context: Context,
        endpoint: URI,
        auth: String,
        isCancelled: () -> Boolean,
    ): BeamManifest {
        if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
        val url = URL("${endpoint.scheme}://${endpoint.authority}/manifest?$auth")
        val connection = DawiBeamNetwork.openConnection(context, url)
        activeConnection = connection
        connection.connectTimeout = 6_000
        connection.readTimeout = 15_000
        connection.requestMethod = "GET"
        return try {
            val code = try {
                connection.responseCode
            } catch (error: IOException) {
                if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
                if (isUnreachableLanError(error)) {
                    throw DawiBeamException(DawiBeamErrorCode.NOT_SAME_LAN, DawiBeamNetwork.NOT_SAME_LAN_MESSAGE, error)
                }
                throw error
            }
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            if (code == HttpURLConnection.HTTP_FORBIDDEN) {
                throw DawiBeamException(DawiBeamErrorCode.INVALID_CODE, DawiBeamNetwork.INVALID_CODE_MESSAGE)
            }
            if (code !in 200..299) {
                throw IOException("DAWI Beam returned HTTP $code.")
            }
            DawiBeamProtocol.decodeManifest(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally {
            if (activeConnection === connection) activeConnection = null
            connection.disconnect()
        }
    }

    private fun downloadTrack(
        context: Context,
        endpoint: URI,
        auth: String,
        track: BeamTrack,
        isCancelled: () -> Boolean,
        onBytesProgress: (bytesRead: Long, expectedBytes: Long?) -> Unit,
    ): DownloadedTrack {
        if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
        val name = sanitizeFileName(track)
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.TITLE, track.title)
            put(MediaStore.Audio.Media.ARTIST, track.artist)
            put(MediaStore.Audio.Media.ALBUM, track.album)
            put(MediaStore.Audio.Media.MIME_TYPE, track.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/DAWI Shared/")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val destination = context.contentResolver.insert(collection, values)
            ?: throw IOException("Android could not create the shared audio file.")
        val resourceUrl = URL(
            "${endpoint.scheme}://${endpoint.authority}/track/${track.index}?$auth",
        )
        var connection: HttpURLConnection? = null
        var bytesRead = 0L
        try {
            connection = DawiBeamNetwork.openConnection(context, resourceUrl)
            activeConnection = connection
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            connection.connectTimeout = 6_000
            connection.readTimeout = 30_000
            connection.requestMethod = "GET"
            val code = try {
                connection.responseCode
            } catch (error: IOException) {
                if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
                if (isUnreachableLanError(error)) {
                    throw DawiBeamException(DawiBeamErrorCode.NOT_SAME_LAN, DawiBeamNetwork.NOT_SAME_LAN_MESSAGE, error)
                }
                throw error
            }
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            if (code == HttpURLConnection.HTTP_FORBIDDEN) {
                throw DawiBeamException(DawiBeamErrorCode.INVALID_CODE, DawiBeamNetwork.INVALID_CODE_MESSAGE)
            }
            if (code !in 200..299) {
                throw IOException("DAWI Beam could not provide ${track.displayName}.")
            }
            val expectedBytes = connection.contentLengthLong.takeIf { it > 0L }
                ?: track.sizeBytes.takeIf { it > 0L }
            val output = context.contentResolver.openOutputStream(destination, "w")
                ?: throw IOException("Android could not open the shared audio file.")
            bytesRead = connection.inputStream.use { input ->
                output.use { out ->
                    copyStreamWithCancellation(
                        input = input,
                        output = out,
                        expectedBytes = expectedBytes,
                        isCancelled = isCancelled,
                        onProgress = { totalRead -> onBytesProgress(totalRead, expectedBytes) },
                    )
                }
            }
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completed = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                if (context.contentResolver.update(destination, completed, null, null) <= 0) {
                    throw IOException("Android could not publish the downloaded audio file.")
                }
            }
        } catch (error: Throwable) {
            runCatching { context.contentResolver.delete(destination, null, null) }
            throw error
        } finally {
            if (activeConnection === connection) activeConnection = null
            connection?.disconnect()
        }
        return DownloadedTrack(
            entry = com.dawi.player.library.MediaEntry(
                id = ContentUris.parseId(destination),
                uri = destination,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Music/DAWI Shared/" else "",
                fileName = name,
                dateAddedSec = System.currentTimeMillis() / 1_000L,
            ),
            bytesWritten = bytesRead,
        )
    }

    internal fun copyStreamWithCancellation(
        input: InputStream,
        output: OutputStream,
        expectedBytes: Long?,
        isCancelled: () -> Boolean,
        onProgress: (bytesRead: Long) -> Unit = {},
    ): Long {
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        var bytesRead = 0L
        var lastEmitBytes = -1L
        onProgress(0L)
        while (true) {
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            val count = try {
                input.read(buffer)
            } catch (error: IOException) {
                if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
                throw error
            }
            if (count < 0) break
            if (isCancelled()) throw CancellationException("DAWI Beam transfer cancelled.")
            output.write(buffer, 0, count)
            bytesRead += count
            if (lastEmitBytes < 0L ||
                bytesRead - lastEmitBytes >= PROGRESS_EMIT_STEP_BYTES ||
                (expectedBytes != null && bytesRead >= expectedBytes)
            ) {
                lastEmitBytes = bytesRead
                onProgress(bytesRead)
            }
        }
        output.flush()
        return bytesRead
    }

    internal fun computeTransferProgress(
        completedTracks: Int,
        totalTracks: Int,
        currentFileName: String,
        completedBytes: Long,
        currentTrackBytes: Long,
        currentTrackExpectedBytes: Long?,
        totalExpectedBytes: Long?,
        isActiveTrack: Boolean,
    ): BeamTransferProgress {
        val safeTotalTracks = totalTracks.coerceAtLeast(0)
        val safeCompleted = completedTracks.coerceIn(0, safeTotalTracks)
        val bytesTransferred = (completedBytes + currentTrackBytes).coerceAtLeast(0L)
        val normalizedTotalBytes = totalExpectedBytes?.takeIf { it > 0L }
        val trackFraction = when {
            !isActiveTrack -> 0f
            currentTrackExpectedBytes != null && currentTrackExpectedBytes > 0L ->
                (currentTrackBytes.toFloat() / currentTrackExpectedBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
        val fraction = when {
            safeTotalTracks <= 0 || safeCompleted >= safeTotalTracks -> 1f
            normalizedTotalBytes != null && currentTrackExpectedBytes != null && currentTrackExpectedBytes > 0L ->
                (bytesTransferred.toDouble() / normalizedTotalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            else -> ((safeCompleted + trackFraction) / safeTotalTracks.toFloat()).coerceIn(0f, 1f)
        }
        val displayIndex = if (safeTotalTracks <= 0) {
            0
        } else if (isActiveTrack) {
            (safeCompleted + 1).coerceAtMost(safeTotalTracks)
        } else {
            safeCompleted
        }
        return BeamTransferProgress(
            currentIndex = displayIndex,
            totalTracks = safeTotalTracks,
            currentFileName = currentFileName,
            fraction = fraction,
            bytesTransferred = bytesTransferred,
            totalBytes = normalizedTotalBytes,
        )
    }

    private fun sanitizeFileName(track: BeamTrack): String =
        track.displayName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "track-${track.index}.audio" }

    private fun isUnreachableLanError(error: IOException): Boolean =
        error is ConnectException ||
            error is NoRouteToHostException ||
            error is SocketTimeoutException ||
            error is UnknownHostException
}
