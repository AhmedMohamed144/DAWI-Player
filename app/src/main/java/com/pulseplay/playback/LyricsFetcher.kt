package com.pulseplay.playback

import android.content.Context
import com.pulseplay.data.LyricsCacheEntity
import com.pulseplay.data.PulsePlayDatabase
import com.pulseplay.library.MediaEntry
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class CleanedFilename(val title: String, val artist: String, val alternateTitle: String?, val durationTolerant: Boolean)

object FilenameCleaner {
    private val uploader = Regex("""^@([\w.\-]+)\s*[-–—]\s*""")
    private val separator = Regex("""\s[-–—]\s""")
    private val arabicParenthetical = Regex("""\([^)]*[\u0600-\u06FF][^)]*\)""")
    private val junkPart = Regex("""[\[\(](?:official|lyrics?|audio|video|hd|hq|4k|visualizer|m/v|full song|explicit)[\]\)]""", RegexOption.IGNORE_CASE)
    private val editMarkers = listOf("slowed", "sped up", "nightcore", "reverb", "remix", "cover", "live", "8d")

    fun clean(value: String): CleanedFilename {
        var name = value.substringBeforeLast('.').trim()
        val alternate = arabicParenthetical.find(name)?.value?.removePrefix("(")?.removeSuffix(")")?.trim()
        val uploaderMatch = uploader.find(name)
        val uploaderArtist = uploaderMatch?.groupValues?.getOrNull(1)
        name = uploader.replace(name, "")
        name = name.substringBefore('|').substringBefore('｜').trim()
        name = junkPart.replace(name, "").trim()
        name = name.replace(Regex("""\s[-–—]\s(Official|Lyrics?|Audio|Video).*""", RegexOption.IGNORE_CASE), "").trim()
        val split = separator.find(name)
        val artistTitle = if (split != null) {
            name.substring(0, split.range.first).trim() to name.substring(split.range.last + 1).trim()
        } else uploaderArtist.orEmpty() to name.trim()
        val lower = value.lowercase(Locale.ROOT)
        return CleanedFilename(
            title = artistTitle.second.ifBlank { name },
            artist = artistTitle.first,
            alternateTitle = alternate,
            durationTolerant = editMarkers.any(lower::contains),
        )
    }

    fun normalizeArabic(value: String): String {
        var text = value.lowercase(Locale.ROOT)
        text = text.replace(Regex("[\\u064B-\\u0652\\u0670]"), "")
            .replace(Regex("\u0640"), "")
            .replace(Regex("[\\u200B-\\u200F\\u2060]"), "")
            .replace(Regex("[أإآ]"), "ا")
            .replace('ى', 'ي')
            .replace(Regex("ة"), "ه")
            .replace(Regex("[٠١٢٣٤٥٦٧٨٩]"), { match -> ('0' + match.value[0].digitToInt()).toString() })
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        return text.trim().replace(Regex("\\s+"), " ")
    }

    fun tokenJaccard(left: String, right: String): Double {
        val a = normalizeArabic(left).split(' ').filter(String::isNotBlank).toSet()
        val b = normalizeArabic(right).split(' ').filter(String::isNotBlank).toSet()
        if (a.isEmpty() && b.isEmpty()) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        return a.intersect(b).size.toDouble() / a.union(b).size
    }

    fun levenshtein(left: String, right: String): Int {
        val a = normalizeArabic(left)
        val b = normalizeArabic(right)
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var previous = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val old = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, previous + if (a[i - 1] == b[j - 1]) 0 else 1)
                previous = old
            }
        }
        return dp[b.length]
    }

    fun normalizedLevenshtein(left: String, right: String): Double {
        val maxLen = max(left.length, right.length).toDouble()
        return if (maxLen == 0.0) 1.0 else 1.0 - levenshtein(left, right) / maxLen
    }

    fun score(title: String, artist: String, candidateTitle: String, candidateArtist: String, candidateDurationSec: Int, targetDurationSec: Int, durationTolerant: Boolean, synced: Boolean): Double {
        val delta = if (targetDurationSec > 0 && candidateDurationSec > 0) abs(candidateDurationSec - targetDurationSec).toDouble() / targetDurationSec else 1.0
        val durationFit = if (durationTolerant) {
            if (delta <= 0.35) 0.5 else 0.0
        } else 1.0 - delta.coerceIn(0.0, 1.0)
        var score = 0.5 * tokenJaccard(title, candidateTitle) +
            0.3 * normalizedLevenshtein(artist, candidateArtist) +
            0.2 * durationFit
        if (synced) score += 0.1
        return score
    }
}

class LyricsFetcher(private val context: Context) {
    private val prefs = context.getSharedPreferences("pulseplay_settings", Context.MODE_PRIVATE)

    fun strictOffline(): Boolean = prefs.getBoolean("strict_offline", false)

    suspend fun fetch(entry: MediaEntry): LyricsCacheEntity? {
        if (strictOffline() || !prefs.getBoolean("lyrics_consent", false)) return null
        val dao = PulsePlayDatabase.get(context).playlistDao()
        dao.getLyricsCache(entry.mediaKey)?.let { cached ->
            if (!cached.isNegative || System.currentTimeMillis() - cached.fetchedAt < 7L * 24L * 60L * 60L * 1000L) return cached
        }
        val clean = FilenameCleaner.clean(entry.fileName.ifBlank { "${entry.artist} - ${entry.title}" })
        val durationSec = (entry.durationMs / 1000).toInt()
        val ladder = mutableListOf<String>()
        if (durationSec in 1..3600) ladder.add(getUrl(entry.title, entry.artist, entry.album, durationSec))
        if (durationSec in 1..3600 && clean.artist.isNotBlank()) ladder.add(getUrl(clean.title, clean.artist, entry.album, durationSec))
        if (durationSec in 1..3600 && clean.alternateTitle != null) ladder.add(getUrl(clean.alternateTitle, entry.artist, entry.album, durationSec))
        ladder.add(searchUrl("${clean.title} ${clean.artist}".trim()))
        ladder.add(searchUrl(clean.title))

        for (url in ladder) {
            val tryResult = request(url)
            if (tryResult != null) {
                val json = tryResult
                val candidates = if (json is JSONObject && json.has("id")) listOf(json) else buildList {
                    val array = when (json) {
                        is org.json.JSONArray -> json
                        is JSONObject -> json.optJSONArray("items") ?: org.json.JSONArray()
                        else -> org.json.JSONArray()
                    }
                    for (i in 0 until array.length()) add(array.optJSONObject(i))
                }
                val best = candidates.filterNotNull().mapNotNull { candidate ->
                    val title = candidate.optString("trackName")
                    val artist = candidate.optString("artistName")
                    val candidateDuration = candidate.optInt("duration")
                    val synced = candidate.optString("syncedLyrics").takeIf(String::isNotBlank)
                    val score = FilenameCleaner.score(clean.title, clean.artist, title, artist, candidateDuration, durationSec, clean.durationTolerant, synced != null)
                    candidate to score
                }.maxWithOrNull(compareBy<Pair<JSONObject, Double>> { it.second })
                val accepted = best?.takeIf { it.second >= 0.72 }?.first
                val synced = accepted?.optString("syncedLyrics")?.takeIf(String::isNotBlank)
                val plain = accepted?.optString("plainLyrics")?.takeIf(String::isNotBlank)
                if (accepted != null) {
                    val cache = LyricsCacheEntity(
                        mediaKey = entry.mediaKey,
                        queryHash = url.hashCode().toString(),
                        source = "lrclib",
                        syncedLrc = synced,
                        plainLyrics = plain,
                        matchScore = best.second.toFloat(),
                        language = null,
                        fetchedAt = System.currentTimeMillis(),
                        isNegative = false,
                    )
                    cacheSynced(entry.mediaKey, synced)
                    cacheEntity(cache)
                    return cache
                }
            }
        }
        val negative = LyricsCacheEntity(
            mediaKey = entry.mediaKey,
            queryHash = clean.title.hashCode().toString(),
            source = "lrclib",
            matchScore = 0f,
            fetchedAt = System.currentTimeMillis(),
            isNegative = true,
        )
        cacheEntity(negative)
        return negative
    }

    private fun getUrl(track: String, artist: String, album: String, duration: Int): String =
        "https://lrclib.net/api/get?" +
            "track_name=${encode(track)}&artist_name=${encode(artist)}&album_name=${encode(album)}&duration=$duration"

    private fun searchUrl(query: String): String =
        "https://lrclib.net/api/search?q=${encode(query)}"

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private fun request(urlString: String): Any? {
        repeat(3) { attempt ->
            var connection: HttpURLConnection? = null
            try {
                connection = URL(urlString).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "PulsePlay v1.0 (https://github.com/AhmedMohamed144)")
                val code = connection.responseCode
                if (code in 200..299) {
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    val trimmed = text.trimStart()
                    return if (trimmed.startsWith("[")) org.json.JSONArray(trimmed)
                    else JSONObject(trimmed)
                }
                if (code == 429 || code >= 500) {
                    val retryAfter = connection.getHeaderField("Retry-After")?.toLongOrNull()
                    val millis = retryAfter?.times(1000) ?: (2000L shl attempt)
                    Thread.sleep(millis)
                } else return null
            } catch (_: Exception) {
                if (attempt < 2) Thread.sleep(2000L shl attempt)
            } finally {
                connection?.disconnect()
            }
        }
        return null
    }

    private fun cacheSynced(mediaKey: String, synced: String?) {
        if (synced.isNullOrBlank()) return
        val dir = File(context.filesDir, "lyrics").apply { mkdirs() }
        File(dir, "$mediaKey.lrc").writeText(synced)
    }

    suspend fun cacheEntity(cache: LyricsCacheEntity) {
        PulsePlayDatabase.get(context).playlistDao().insertLyricsCache(cache)
    }
}
