package com.pulseplay.data

import android.content.Context
import android.database.Cursor

data class ListeningRow(val label: String, val count: Int, val listenedMs: Long)
data class HeatCell(val dayOfWeek: Int, val hourOfDay: Int, val count: Int)
data class StatsSnapshot(
    val totalListenedMs: Long,
    val countedPlays: Int,
    val topSongs: List<ListeningRow>,
    val topArtists: List<ListeningRow>,
    val topAlbums: List<ListeningRow>,
    val mostSkipped: List<ListeningRow>,
    val heatmap: List<HeatCell>,
)

class StatsRepository(context: Context) {
    private val database = PulsePlayDatabase.get(context)

    fun snapshot(sinceDayKey: Int = 0): StatsSnapshot {
        val db = database.openHelper.readableDatabase
        val sinceSql = if (sinceDayKey > 0) " AND dayKey >= $sinceDayKey" else ""
        val total = queryOne(db, "SELECT COALESCE(SUM(listenedMs),0), COALESCE(SUM(CASE WHEN counted=1 THEN 1 ELSE 0 END),0) FROM play_events WHERE 1=1$sinceSql")
        return StatsSnapshot(
            totalListenedMs = total.first,
            countedPlays = total.second,
            topSongs = grouped(db, "SELECT title, COUNT(*), SUM(listenedMs) FROM play_events WHERE counted=1$sinceSql GROUP BY title ORDER BY COUNT(*) DESC LIMIT 20"),
            topArtists = grouped(db, "SELECT artist, COUNT(*), SUM(listenedMs) FROM play_events WHERE counted=1$sinceSql GROUP BY artist ORDER BY COUNT(*) DESC LIMIT 20"),
            topAlbums = grouped(db, "SELECT album, COUNT(*), SUM(listenedMs) FROM play_events WHERE counted=1$sinceSql GROUP BY album ORDER BY COUNT(*) DESC LIMIT 20"),
            mostSkipped = grouped(db, "SELECT title, COUNT(*), SUM(listenedMs) FROM play_events WHERE skipped=1$sinceSql GROUP BY title ORDER BY COUNT(*) DESC LIMIT 20"),
            heatmap = heatmap(db, sinceSql),
        )
    }

    private fun queryOne(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String): Pair<Long, Int> =
        db.query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) to cursor.getInt(1) else 0L to 0
        }

    private fun grouped(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String): List<ListeningRow> =
        db.query(sql).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(ListeningRow(
                    cursor.getString(0).ifBlank { "Unknown" },
                    cursor.getInt(1),
                    cursor.getLong(2),
                ))
            }
        }

    private fun heatmap(db: androidx.sqlite.db.SupportSQLiteDatabase, sinceSql: String): List<HeatCell> =
        db.query("SELECT dayOfWeek,hourOfDay,COUNT(*) FROM play_events WHERE counted=1$sinceSql GROUP BY dayOfWeek,hourOfDay").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(HeatCell(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2)))
            }
        }
}
