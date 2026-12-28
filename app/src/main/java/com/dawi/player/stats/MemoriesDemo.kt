package com.dawi.player.stats

data class MemoriesDemoData(
    val totalMinutes: Int,
    val totalSongs: Int,
    val topSong: String,
    val topArtist: String,
    val topAlbum: String,
    val personality: String,
)

object MemoriesDemo {
    fun build(seed: Int): MemoriesDemoData {
        val songIndex = seed.mod(4)
        val songs = listOf("Midnight Drive", "Ocean Eyes", "Golden Hour", "Pulse")
        val artists = listOf("Luma", "Noor", "Serein", "Pulse")
        val albums = listOf("Afterglow", "Blue Room", "Solar", "Frequency")
        return MemoriesDemoData(
            totalMinutes = 420 + seed.mod(600),
            totalSongs = 28 + seed.mod(80),
            topSong = songs[songIndex],
            topArtist = artists[songIndex],
            topAlbum = albums[songIndex],
            personality = if (seed % 2 == 0) "Night Owl" else "Explorer",
        )
    }
}
