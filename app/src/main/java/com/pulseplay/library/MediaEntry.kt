package com.pulseplay.library

import android.net.Uri

data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val isVideo: Boolean = false,
) {
    val durationLabel: String
        get() {
            val seconds = durationMs / 1_000
            return "%d:%02d".format(seconds / 60, seconds % 60)
        }
}
