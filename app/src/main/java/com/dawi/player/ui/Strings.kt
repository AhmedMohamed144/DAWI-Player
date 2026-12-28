package com.dawi.player.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.dawi.player.R
import com.dawi.player.playback.LyricOrigin
import kotlin.math.abs

fun chessRankLabelRes(rank: String): Int = when (rank) {
    "Pawn" -> R.string.chess_rank_pawn
    "Bishop" -> R.string.chess_rank_bishop
    "Knight" -> R.string.chess_rank_knight
    "Rook" -> R.string.chess_rank_rook
    "Queen" -> R.string.chess_rank_queen
    else -> R.string.chess_rank_king
}

fun lyricOriginLabelRes(origin: LyricOrigin): Int = when (origin) {
    LyricOrigin.SyncedLrc -> R.string.lyric_origin_synced
    LyricOrigin.Embedded -> R.string.lyric_origin_embedded
    LyricOrigin.Manual -> R.string.lyric_origin_manual
    LyricOrigin.None -> R.string.lyric_origin_none
}

fun ltrIsolate(value: String): String = "\u2066$value\u2069"

/**
 * Time-based greeting; deterministic per dayOfYear + hour, localized via resources.
 */
fun greetingSubtitle(context: Context, firstName: String): String {
    val calendar = java.util.Calendar.getInstance()
    val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val dayOfYear = calendar.get(java.util.Calendar.DAY_OF_YEAR)
    val greetingsRes = when (hour) {
        in 4..11 -> R.array.greeting_morning
        in 12..16 -> R.array.greeting_afternoon
        in 17..23 -> R.array.greeting_evening
        else -> R.array.greeting_night
    }
    val greetings = context.resources.getStringArray(greetingsRes)
    val greeting = greetings[(dayOfYear + hour) % greetings.size]
    val prompts = context.resources.getStringArray(R.array.greeting_prompts)
    val prompt = prompts[dayOfYear % prompts.size]
    val name = firstName.trim().takeIf(String::isNotEmpty)
    val addressedGreeting = if (name != null) {
        context.getString(R.string.greeting_addressed, greeting, name)
    } else {
        greeting
    }
    return context.getString(R.string.greeting_subtitle, addressedGreeting, prompt)
}

@Composable
fun listeningSummaryLabel(listenedMs: Long, playCount: Int): String {
    val minutes = (listenedMs.coerceAtLeast(0L) / 60_000L).toInt()
    val plays = playCount.coerceAtLeast(0)
    val minutePart = pluralStringResource(R.plurals.minutes_short, minutes, minutes)
    val playPart = pluralStringResource(R.plurals.play_count, plays, plays)
    return "${ltrIsolate(minutePart)} · ${ltrIsolate(playPart)}"
}

@Composable
fun songCountLabel(count: Int): String {
    val n = abs(count)
    return pluralStringResource(R.plurals.song_count, n, n)
}

@Composable
fun trackCountLabel(count: Int): String {
    val n = abs(count)
    return pluralStringResource(R.plurals.track_count, n, n)
}

@Composable
fun playlistSummaryLabel(count: Int, durationMs: Long): String {
    val tracks = abs(count)
    val minutes = ((durationMs.coerceAtLeast(0L) + 30_000L) / 60_000L).toInt()
    val trackPart = pluralStringResource(R.plurals.track_count, tracks, tracks)
    val minutePart = pluralStringResource(R.plurals.minutes_short, minutes, minutes)
    return "$trackPart · ${ltrIsolate(minutePart)}"
}