package com.dawi.player.playback

object VideoNavigationRules {
    data class VolumeDragResult(val volume: Int, val unprocessedDragPx: Float)
    data class ControlOverlayState(
        val locked: Boolean,
        val queueVisible: Boolean,
        val sleepTimerVisible: Boolean,
        val trackMenuVisible: Boolean,
        val subtitleStyleVisible: Boolean,
        val audioEffectsVisible: Boolean,
    )

    fun shouldAutoHideControls(visible: Boolean, overlay: ControlOverlayState): Boolean =
        visible &&
            !overlay.locked &&
            !overlay.queueVisible &&
            !overlay.sleepTimerVisible &&
            !overlay.trackMenuVisible &&
            !overlay.subtitleStyleVisible &&
            !overlay.audioEffectsVisible

    fun isSimpleTap(
        locked: Boolean,
        moved: Boolean,
        durationMs: Long,
        longPressTimeoutMs: Long,
    ): Boolean = !locked && !moved && durationMs >= 0L &&
        longPressTimeoutMs > 0L && durationMs < longPressTimeoutMs

    fun isDoubleTap(
        previousTapUptimeMs: Long,
        releaseUptimeMs: Long,
        doubleTapTimeoutMs: Long,
    ): Boolean = previousTapUptimeMs != Long.MIN_VALUE &&
        releaseUptimeMs >= previousTapUptimeMs &&
        doubleTapTimeoutMs > 0L &&
        releaseUptimeMs - previousTapUptimeMs < doubleTapTimeoutMs

    fun shouldPauseLocalPlaybackOnLifecycleLeave(playInBackground: Boolean): Boolean = !playInBackground

    fun shouldHandOffToBackground(playInBackground: Boolean): Boolean = playInBackground

    fun shouldReclaimBackgroundPlayback(playInBackground: Boolean): Boolean = playInBackground

    fun zoomScaleAfterPinch(currentScale: Float, distanceRatio: Float): Float =
        (currentScale * distanceRatio).coerceIn(1f, 3f)

    fun seekTargetMs(positionMs: Long, durationMs: Long, offsetMs: Long): Long {
        val duration = durationMs.coerceAtLeast(0L)
        val position = positionMs.coerceIn(0L, duration)
        val boundedOffset = offsetMs.coerceIn(-position, duration - position)
        return position + boundedOffset
    }

    fun brightnessAfterDrag(current: Float, dragAmountPx: Float, heightPx: Float): Float {
        if (heightPx <= 0f) return current.coerceIn(0.05f, 1f)
        return (current - dragAmountPx / heightPx).coerceIn(0.05f, 1f)
    }

    fun volumeAfterDrag(
        currentVolume: Int,
        accumulatedDragPx: Float,
        dragAmountPx: Float,
        maxVolume: Int,
    ): VolumeDragResult {
        val totalDrag = accumulatedDragPx + dragAmountPx
        val steps = (totalDrag / 35f).toInt()
        return VolumeDragResult(
            volume = (currentVolume - steps).coerceIn(0, maxVolume.coerceAtLeast(1)),
            unprocessedDragPx = totalDrag - steps * 35f,
        )
    }

    fun neighborIndex(currentIndex: Int, itemCount: Int, direction: Int): Int? {
        if (itemCount <= 0 || currentIndex !in 0 until itemCount || direction !in -1..1 || direction == 0) {
            return null
        }
        return (currentIndex + direction).takeIf { it in 0 until itemCount }
    }
}
