package com.pulseplay.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlayEventEntity::class,
        TrackStatsEntity::class,
        LyricsCacheEntity::class,
        EqProfileEntity::class,
        TrackOverrideEntity::class,
        AlbumOverrideEntity::class,
        TrackBookmarkEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class PulsePlayDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var instance: PulsePlayDatabase? = null

        fun get(context: Context): PulsePlayDatabase =
            instance ?: synchronized(this) {
                val appContext = context.applicationContext
                backupWalFiles(appContext)
                instance ?: Room.databaseBuilder(
                    appContext,
                    PulsePlayDatabase::class.java,
                    "pulseplay.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `play_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `mediaKey` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `durationMs` INTEGER NOT NULL, `listenedMs` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `dayKey` INTEGER NOT NULL, `hourOfDay` INTEGER NOT NULL, `dayOfWeek` INTEGER NOT NULL, `counted` INTEGER NOT NULL, `skipped` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_events_startedAt` ON `play_events` (`startedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_events_mediaKey` ON `play_events` (`mediaKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_events_dayKey` ON `play_events` (`dayKey`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `track_stats` (`mediaKey` TEXT NOT NULL, `playCount` INTEGER NOT NULL DEFAULT 0, `skipCount` INTEGER NOT NULL DEFAULT 0, `totalListenedMs` INTEGER NOT NULL DEFAULT 0, `lastPlayedAt` INTEGER, `firstPlayedAt` INTEGER, `dateAddedMs` INTEGER NOT NULL DEFAULT 0, `isFavorite` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`mediaKey`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `lyrics_cache` (`mediaKey` TEXT NOT NULL, `queryHash` TEXT NOT NULL, `source` TEXT NOT NULL, `syncedLrc` TEXT, `plainLyrics` TEXT, `matchScore` REAL NOT NULL, `language` TEXT, `fetchedAt` INTEGER NOT NULL, `isNegative` INTEGER NOT NULL, `userOffsetMs` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`mediaKey`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `eq_profiles` (`deviceKey` TEXT NOT NULL, `label` TEXT NOT NULL, `bandsCsv` TEXT NOT NULL, `bassBoost` INTEGER NOT NULL, `virtualizer` INTEGER NOT NULL, `reverbPreset` INTEGER NOT NULL, `volumeBoostPct` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`deviceKey`))")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `track_overrides` (`mediaKey` TEXT NOT NULL, `customTitle` TEXT, `customArtist` TEXT, `customAlbum` TEXT, `customCoverPath` TEXT, `isHidden` INTEGER NOT NULL DEFAULT 0, `categoryOverride` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mediaKey`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `album_overrides` (`albumKey` TEXT NOT NULL, `customCoverPath` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`albumKey`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `track_bookmarks` (`mediaKey` TEXT NOT NULL, `resumePositionMs` INTEGER NOT NULL, `abLoopStartMs` INTEGER, `abLoopEndMs` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mediaKey`))",
                )
            }
        }

        private fun backupWalFiles(context: Context) {
            val db = context.getDatabasePath("pulseplay.db")
            if (!db.exists()) return
            val backup = File(context.filesDir, "backup")
            if (!backup.isDirectory && !backup.mkdirs()) {
                throw java.io.IOException("The database backup folder could not be created.")
            }
            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS", java.util.Locale.US).format(java.util.Date())
            listOf(db, File(db.path + "-wal"), File(db.path + "-shm")).forEach { source ->
                if (!source.exists()) return@forEach
                source.copyTo(File(backup, "${source.name}-$stamp"), overwrite = false)
            }
        }
    }
}
