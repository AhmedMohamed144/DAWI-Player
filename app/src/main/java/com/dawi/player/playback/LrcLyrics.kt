package com.dawi.player.playback

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.dawi.player.library.MediaEntry
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset

data class LyricLine(val timeMs: Long, val text: String)

data class LyricSelection(val index: Int, val line: LyricLine?, val progress: Float)

enum class LyricOrigin(val label: String) {
    None(""),
    SyncedLrc("Synced LRC"),
    Embedded("Embedded"),
    Manual("Manual"),
}

data class ResolvedLyrics(
    val lines: List<LyricLine>,
    val origin: LyricOrigin,
)

object LrcLyrics {
    private val timestamp = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")

    fun formatTimestamp(timeMs: Long): String {
        val centiseconds = timeMs.coerceAtLeast(0L) / 10L
        val minutes = centiseconds / 6_000L
        val seconds = centiseconds / 100L % 60L
        val fraction = centiseconds % 100L
        return "[%02d:%02d.%02d]".format(java.util.Locale.US, minutes, seconds, fraction)
    }

    fun parse(source: String): List<LyricLine> = source.lineSequence()
        .flatMap { line ->
            val matches = timestamp.findAll(line).toList()
            val lyric = line.substringAfterLast(']').trim()
            if (matches.isEmpty() || lyric.isEmpty()) {
                emptySequence()
            } else {
                matches.asSequence().map { match ->
                    val minutes = match.groupValues[1].toLong()
                    val seconds = match.groupValues[2].toLong()
                    val fraction = match.groupValues[3].padEnd(3, '0').ifEmpty { "000" }.take(3).toLong()
                    LyricLine((minutes * 60 + seconds) * 1_000 + fraction, lyric)
                }
            }
        }
        .sortedBy(LyricLine::timeMs)
        .toList()

    fun parseManual(source: String): List<LyricLine> =
        parse(source).ifEmpty { plainLines(source) }

    fun activeLine(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return 0
        if (lines.all { it.timeMs < 0L }) return -1
        return lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    fun selection(lines: List<LyricLine>, positionMs: Long): LyricSelection {
        val index = activeLine(lines, positionMs)
        val line = lines.getOrNull(index) ?: return LyricSelection(index, null, 0f)
        if (lines.any { it.timeMs < 0L }) return LyricSelection(index, line, 0f)
        val duration = lines.getOrNull(index + 1)?.let { next ->
            (next.timeMs - line.timeMs).coerceAtLeast(1L)
        } ?: 4_000L
        val progress = ((positionMs - line.timeMs).coerceAtLeast(0L).toFloat() / duration)
            .coerceIn(0f, 1f)
        return LyricSelection(index, line, progress)
    }

    fun saveManual(context: Context, trackId: Long, source: String) {
        val dir = File(context.filesDir, "lyrics")
        if (!dir.isDirectory && !dir.mkdirs()) {
            throw java.io.IOException("The local lyrics folder could not be created.")
        }
        File(dir, "$trackId.lrc").writeText(source)
    }

    fun discover(context: Context, entry: MediaEntry, lyricsTree: String?): ResolvedLyrics {
        manualFile(context, entry.id)?.let { return it }
        val embedded = readEmbedded(context, entry.uri)
        if (embedded.isNotEmpty()) return ResolvedLyrics(embedded, LyricOrigin.Embedded)
        sidecar(context, entry)?.let { text ->
            parse(text).takeIf { it.isNotEmpty() }?.let { return ResolvedLyrics(it, LyricOrigin.SyncedLrc) }
        }
        if (!lyricsTree.isNullOrBlank()) {
            treeMatch(context, lyricsTree, entry)?.let { text ->
                val parsed = parse(text)
                if (parsed.isNotEmpty()) return ResolvedLyrics(parsed, LyricOrigin.SyncedLrc)
            }
        }
        return ResolvedLyrics(emptyList(), LyricOrigin.None)
    }

    private fun manualFile(context: Context, trackId: Long): ResolvedLyrics? {
        val file = File(context.filesDir, "lyrics/$trackId.lrc")
        if (!file.isFile || !file.canRead()) return null
        val parsed = parse(file.readText())
        val lines = parsed.ifEmpty { plainLines(file.readText()) }
        if (lines.isEmpty()) return null
        return ResolvedLyrics(lines, LyricOrigin.Manual)
    }

    private fun sidecar(context: Context, entry: MediaEntry): String? {
        readSiblingFile(entry)?.let { return it }
        return queryMediaStoreLrc(context, entry)
    }

    private fun readSiblingFile(entry: MediaEntry): String? {
        val path = entry.dataPath
        if (path.isBlank()) return null
        val audio = File(path)
        val parent = audio.parentFile ?: return null
        if (!parent.isDirectory || !parent.canRead()) return null
        val base = audio.nameWithoutExtension
        val exact = File(parent, "$base.lrc")
        if (exact.isFile && exact.canRead()) return exact.readText()
        val wanted = normalizeName(base)
        val titleKey = normalizeName(entry.title)
        val match = parent.listFiles().orEmpty().firstOrNull { file ->
            file.isFile && file.extension.equals("lrc", ignoreCase = true) &&
                fuzzy(normalizeName(file.nameWithoutExtension), wanted, titleKey)
        }
        return match?.takeIf { it.canRead() }?.readText()
    }

    private fun queryMediaStoreLrc(context: Context, entry: MediaEntry): String? {
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
        )
        val cursor = try {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("%.lrc"),
                null,
            )
        } catch (error: SecurityException) {
            null
        } catch (error: IllegalArgumentException) {
            null
        } ?: return null
        val wanted = normalizeName(entry.fileName.ifBlank { entry.title }.substringBeforeLast('.'))
        val titleKey = normalizeName(entry.title)
        cursor.use { rows ->
            val nameColumn = rows.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val dataColumn = rows.getColumnIndex(MediaStore.Files.FileColumns.DATA)
            var scanned = 0
            while (rows.moveToNext() && scanned < 400) {
                scanned++
                val name = if (nameColumn >= 0) rows.getString(nameColumn).orEmpty() else ""
                if (!fuzzy(normalizeName(name.substringBeforeLast('.')), wanted, titleKey)) continue
                val data = if (dataColumn >= 0) rows.getString(dataColumn).orEmpty() else ""
                if (data.isNotBlank()) {
                    val file = File(data)
                    if (file.isFile && file.canRead()) return file.readText()
                }
            }
        }
        return null
    }

    private fun treeMatch(context: Context, treeUri: String, entry: MediaEntry): String? {
        val tree = Uri.parse(treeUri)
        val wanted = normalizeName(entry.fileName.ifBlank { entry.title }.substringBeforeLast('.'))
        val titleKey = normalizeName(entry.title)
        val docs = ArrayDeque<Pair<String, Int>>()
        docs.add(DocumentsContract.getTreeDocumentId(tree) to 0)
        var seen = 0
        while (docs.isNotEmpty() && seen < 300) {
            val (docId, depth) = docs.removeFirst()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            val cursor = try {
                context.contentResolver.query(
                    children,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                    ),
                    null,
                    null,
                    null,
                )
            } catch (error: SecurityException) {
                null
            } catch (error: IllegalArgumentException) {
                null
            } ?: continue
            cursor.use { rows ->
                val idColumn = rows.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = rows.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeColumn = rows.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (rows.moveToNext() && seen < 300) {
                    seen++
                    val childId = if (idColumn >= 0) rows.getString(idColumn).orEmpty() else continue
                    val name = if (nameColumn >= 0) rows.getString(nameColumn).orEmpty() else ""
                    val mime = if (mimeColumn >= 0) rows.getString(mimeColumn).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < 2) docs.add(childId to depth + 1)
                        continue
                    }
                    if (!name.endsWith(".lrc", ignoreCase = true)) continue
                    if (!fuzzy(normalizeName(name.substringBeforeLast('.')), wanted, titleKey)) continue
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, childId)
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { return it.readText() }
                }
            }
        }
        return null
    }

    private fun readEmbedded(context: Context, uri: Uri): List<LyricLine> {
        val descriptor = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (error: SecurityException) {
            null
        } catch (error: java.io.IOException) {
            null
        } ?: return emptyList()
        descriptor.use { parcel ->
            val channel = FileInputStream(parcel.fileDescriptor).channel
            val size = channel.size().coerceAtLeast(0L)
            val head = readSlice(channel, 0L, minOf(size, 768L * 1024L).toInt())
            parseEmbedded(head).takeIf { it.isNotEmpty() }?.let { return it }
            if (size > head.size) {
                val tailStart = (size - 768L * 1024L).coerceAtLeast(0L)
                val tail = readSlice(channel, tailStart, (size - tailStart).toInt())
                parseEmbedded(tail).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        return emptyList()
    }

    private fun readSlice(channel: java.nio.channels.FileChannel, start: Long, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        val buffer = ByteBuffer.allocate(length)
        channel.position(start)
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer)
            if (read < 0) break
        }
        return buffer.array().copyOf(buffer.position())
    }

    private fun parseEmbedded(bytes: ByteArray): List<LyricLine> {
        if (bytes.isEmpty()) return emptyList()
        parseId3(bytes).takeIf { it.isNotEmpty() }?.let { return it }
        extractKeyedLyrics(bytes)?.let { text ->
            val synced = parse(text)
            if (synced.isNotEmpty()) return synced
            plainLines(text).takeIf { it.isNotEmpty() }?.let { return it }
        }
        extractMp4Lyrics(bytes)?.let { text ->
            val synced = parse(text)
            if (synced.isNotEmpty()) return synced
            plainLines(text).takeIf { it.isNotEmpty() }?.let { return it }
        }
        extractLrcWindow(bytes)?.let { window ->
            parse(window).takeIf { it.isNotEmpty() }?.let { return it }
        }
        return emptyList()
    }

    private fun parseId3(bytes: ByteArray): List<LyricLine> {
        if (bytes.size < 10 || bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() || bytes[2] != '3'.code.toByte()) {
            return emptyList()
        }
        val version = bytes[3].toInt() and 0xFF
        val tagSize = synchsafe(bytes, 6)
        val limit = minOf(bytes.size, 10 + tagSize)
        var offset = 10
        val frameHeader = if (version == 2) 6 else 10
        var unsynced: List<LyricLine> = emptyList()
        while (offset + frameHeader < limit) {
            val id = if (version == 2) {
                String(bytes, offset, 3, Charsets.ISO_8859_1)
            } else {
                String(bytes, offset, 4, Charsets.ISO_8859_1)
            }
            if (id[0] == '\u0000') break
            val size = if (version == 2) {
                readInt24(bytes, offset + 3)
            } else if (version >= 4) {
                synchsafe(bytes, offset + 4)
            } else {
                readInt32(bytes, offset + 4)
            }
            val payloadStart = offset + frameHeader
            if (size <= 0 || payloadStart + size > limit) break
            val payload = bytes.copyOfRange(payloadStart, payloadStart + size)
            if (id == "SYLT" || id == "SLT") {
                parseSylt(payload).takeIf { it.isNotEmpty() }?.let { return it }
            }
            if (id == "USLT" || id == "ULT") {
                val text = parseUslt(payload)
                val synced = parse(text)
                unsynced = if (synced.isNotEmpty()) synced else plainLines(text)
            }
            offset = payloadStart + size
        }
        return unsynced
    }

    private fun parseUslt(frame: ByteArray): String {
        if (frame.size < 5) return ""
        val encoding = frame[0].toInt() and 0xFF
        var index = 4
        index = skipTerminated(frame, index, encoding)
        return decodeText(frame, index, frame.size, encoding)
    }

    private fun parseSylt(frame: ByteArray): List<LyricLine> {
        if (frame.size < 8) return emptyList()
        val encoding = frame[0].toInt() and 0xFF
        var index = 1 + 3
        val timeFormat = frame[index].toInt() and 0xFF
        index += 2
        index = skipTerminated(frame, index, encoding)
        val lines = mutableListOf<LyricLine>()
        while (index + 5 < frame.size) {
            val end = findTerminator(frame, index, encoding)
            if (end < 0) break
            val text = decodeText(frame, index, end, encoding).trim()
            val term = if (encoding == 1 || encoding == 2) 2 else 1
            val stampAt = end + term
            if (stampAt + 4 > frame.size) break
            val stamp = readInt32(frame, stampAt)
            if (text.isNotEmpty()) {
                val ms = if (timeFormat == 2) stamp.toLong() else stamp * 1000L / 75L
                lines += LyricLine(ms.coerceAtLeast(0L), text)
            }
            index = stampAt + 4
        }
        return lines.sortedBy(LyricLine::timeMs)
    }

    private fun extractKeyedLyrics(bytes: ByteArray): String? {
        val latin = bytes.toString(Charsets.ISO_8859_1)
        val markers = listOf("LYRICS=", "UNSYNCEDLYRICS=", "SYNCEDLYRICS=")
        for (marker in markers) {
            val start = latin.indexOf(marker)
            if (start < 0) continue
            val from = start + marker.length
            val end = latin.indexOf('\u0000', from).let { if (it < 0) minOf(from + 24_000, latin.length) else it }
            val value = bytes.copyOfRange(from, end).toString(Charsets.UTF_8).trim()
            if (value.length > 1) return value
        }
        return null
    }

    private fun extractMp4Lyrics(bytes: ByteArray): String? {
        val marker = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())
        val at = indexOf(bytes, marker)
        if (at < 0) return null
        val data = "data".toByteArray(Charsets.ISO_8859_1)
        val dataAt = indexOf(bytes, data, at, minOf(bytes.size, at + 96))
        val textStart = if (dataAt >= 0) dataAt + 12 else at + marker.size
        if (textStart >= bytes.size) return null
        val end = minOf(bytes.size, textStart + 16_000)
        val slice = bytes.copyOfRange(textStart.coerceAtMost(bytes.lastIndex), end)
        val text = slice.toString(Charsets.UTF_8).trim { it <= ' ' || it == '\u0000' }
        return text.takeIf { it.length > 1 }
    }

    private fun extractLrcWindow(bytes: ByteArray): String? {
        val latin = bytes.toString(Charsets.ISO_8859_1)
        val match = Regex("""\[\d{1,2}:\d{2}""").find(latin) ?: return null
        val start = match.range.first
        val window = latin.substring(start, minOf(latin.length, start + 24_000))
        return window.takeIf { it.count { char -> char == '[' } >= 2 }
    }

    private fun plainLines(text: String): List<LyricLine> = text.lineSequence()
        .map { it.trim() }
        .filter { line -> line.isNotEmpty() && line.length < 500 && line.none { it.code in 1..8 } }
        .take(500)
        .map { LyricLine(-1L, it) }
        .toList()

    fun normalizeName(value: String): String =
        value.lowercase()
            .replace(Regex("""[^a-z0-9\u0600-\u06FF]+"""), "")

    private fun fuzzy(candidate: String, fileKey: String, titleKey: String): Boolean {
        if (candidate.isBlank()) return false
        if (candidate == fileKey || candidate == titleKey) return true
        val keys = listOf(fileKey, titleKey).filter { it.length >= 4 }
        return keys.any { key -> candidate.contains(key) || key.contains(candidate) }
    }

    private fun synchsafe(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readInt32(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun readInt24(bytes: ByteArray, offset: Int): Int {
        if (offset + 3 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            (bytes[offset + 2].toInt() and 0xFF)
    }

    private fun skipTerminated(bytes: ByteArray, start: Int, encoding: Int): Int {
        val end = findTerminator(bytes, start, encoding)
        if (end < 0) return bytes.size
        return end + if (encoding == 1 || encoding == 2) 2 else 1
    }

    private fun findTerminator(bytes: ByteArray, start: Int, encoding: Int): Int {
        var index = start
        if (encoding == 1 || encoding == 2) {
            while (index + 1 < bytes.size) {
                if (bytes[index] == 0.toByte() && bytes[index + 1] == 0.toByte()) return index
                index += 2
            }
            return -1
        }
        while (index < bytes.size) {
            if (bytes[index] == 0.toByte()) return index
            index++
        }
        return -1
    }

    private fun decodeText(bytes: ByteArray, start: Int, end: Int, encoding: Int): String {
        if (start >= end || start >= bytes.size) return ""
        val slice = bytes.copyOfRange(start, minOf(end, bytes.size))
        val charset: Charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return slice.toString(charset).trim { it <= ' ' || it == '\u0000' }
    }

    private fun indexOf(bytes: ByteArray, pattern: ByteArray, start: Int = 0, end: Int = bytes.size): Int {
        if (pattern.isEmpty() || start >= bytes.size) return -1
        val last = minOf(end, bytes.size) - pattern.size
        var index = start
        while (index <= last) {
            var matched = true
            for (offset in pattern.indices) {
                if (bytes[index + offset] != pattern[offset]) {
                    matched = false
                    break
                }
            }
            if (matched) return index
            index++
        }
        return -1
    }
}
