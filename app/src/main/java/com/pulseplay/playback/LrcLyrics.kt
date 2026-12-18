package com.pulseplay.playback

data class LyricLine(val timeMs: Long, val text: String)

object LrcLyrics {
    private val timestamp = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")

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
                    val fraction = match.groupValues[3].padEnd(3, '0').ifEmpty { "000" }.toLong()
                    LyricLine((minutes * 60 + seconds) * 1_000 + fraction, lyric)
                }
            }
        }
        .sortedBy(LyricLine::timeMs)
        .toList()

    fun activeLine(lines: List<LyricLine>, positionMs: Long): Int =
        lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
}
