package com.dawi.player.playback

data class KaraokeRevealBounds(val left: Float, val right: Float)

object RtlKaraoke {
    fun revealBounds(
        width: Float,
        progress: Float,
        layoutIsRtl: Boolean,
        text: String,
    ): KaraokeRevealBounds {
        val safeWidth = width.coerceAtLeast(0f)
        val revealWidth = safeWidth * progress.coerceIn(0f, 1f)
        val rightToLeft = layoutIsRtl || text.any { it in '\u0600'..'\u06FF' }
        return if (rightToLeft) {
            KaraokeRevealBounds(safeWidth - revealWidth, safeWidth)
        } else {
            KaraokeRevealBounds(0f, revealWidth)
        }
    }
}
