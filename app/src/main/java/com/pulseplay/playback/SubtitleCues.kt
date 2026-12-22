package com.pulseplay.playback

data class SubtitleCue(val startMs: Long, val endMs: Long, val text: String)

enum class SubtitleFormat { SRT, VTT, LRC }

object SubtitleCues {
    private val srtTimestamp = Regex("""(\d{1,2}:)?\d{1,2}:\d{2}[,.]\d{1,3}""")
    private val tagPattern = Regex("""<[^>]+>""")

    fun detect(fileName: String?, mime: String?): SubtitleFormat? {
        val name = fileName?.lowercase().orEmpty()
        return when {
            name.endsWith(".srt") || mime == "application/x-subrip" -> SubtitleFormat.SRT
            name.endsWith(".vtt") || mime == "text/vtt" -> SubtitleFormat.VTT
            name.endsWith(".lrc") || mime == "application/x-lrc" -> SubtitleFormat.LRC
            else -> null
        }
    }

    fun parse(format: SubtitleFormat, source: String): List<SubtitleCue> = when (format) {
        SubtitleFormat.SRT -> parseTimed(source, ',')
        SubtitleFormat.VTT -> parseTimed(source, '.')
        SubtitleFormat.LRC -> parseLrc(source)
    }

    fun active(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        val index = cues.indexOfLast { it.startMs <= positionMs }
        if (index < 0) return null
        val cue = cues[index]
        return if (positionMs < cue.endMs) cue else null
    }

    private fun parseLrc(source: String): List<SubtitleCue> {
        val lines = LrcLyrics.parse(source).filter { it.timeMs >= 0L }
        return lines.mapIndexed { index, line ->
            val end = lines.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 4_000L)
            SubtitleCue(line.timeMs, maxOf(end, line.timeMs + 1L), line.text)
        }
    }

    private fun parseTimed(source: String, fractionSeparator: Char): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val blocks = source.replace("\r\n", "\n").replace('\r', '\n').split(Regex("""\n\s*\n"""))
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val arrowIndex = lines.indexOfFirst { it.contains("-->") }
            if (arrowIndex < 0) continue
            val timing = lines[arrowIndex]
            val parts = timing.split("-->")
            if (parts.size < 2) continue
            val start = parseTimestamp(parts[0].trim(), fractionSeparator) ?: continue
            val end = parseTimestamp(parts[1].trim().split(' ').first(), fractionSeparator) ?: continue
            if (end <= start) continue
            val text = lines.drop(arrowIndex + 1)
                .joinToString("\n") { tagPattern.replace(it, "").trim() }
                .trim()
            if (text.isEmpty()) continue
            cues += SubtitleCue(start, end, text)
        }
        return cues.sortedBy(SubtitleCue::startMs)
    }

    private fun parseTimestamp(value: String, fractionSeparator: Char): Long? {
        val cleaned = value.trim()
        if (!srtTimestamp.matches(cleaned) && !cleaned.contains(':')) return null
        val fractionSplit = cleaned.split(fractionSeparator, '.', ',')
        val clock = fractionSplit[0]
        val fraction = fractionSplit.getOrElse(1) { "0" }.padEnd(3, '0').take(3)
        val segments = clock.split(':').map { it.toLongOrNull() ?: return null }
        val seconds = when (segments.size) {
            3 -> segments[0] * 3600 + segments[1] * 60 + segments[2]
            2 -> segments[0] * 60 + segments[1]
            else -> return null
        }
        return seconds * 1000 + fraction.toLong()
    }
}