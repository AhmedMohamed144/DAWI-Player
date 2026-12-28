package com.dawi.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoNavigationRulesTest {
    @Test
    fun seekOffsetsClampAtBothEndsAndHandleInvalidDuration() {
        assertEquals(0L, VideoNavigationRules.seekTargetMs(2_000L, 10_000L, -5_000L))
        assertEquals(10_000L, VideoNavigationRules.seekTargetMs(9_000L, 10_000L, 5_000L))
        assertEquals(0L, VideoNavigationRules.seekTargetMs(500L, -1L, 10_000L))
    }

    @Test
    fun brightnessAndVolumeGesturesClampAndPreserveFractionalDrag() {
        assertEquals(1f, VideoNavigationRules.brightnessAfterDrag(0.9f, -300f, 100f))
        assertEquals(0.05f, VideoNavigationRules.brightnessAfterDrag(0.1f, 100f, 100f))
        assertEquals(0.4f, VideoNavigationRules.brightnessAfterDrag(0.4f, 50f, 0f))

        val firstDrag = VideoNavigationRules.volumeAfterDrag(5, 0f, 20f, 10)
        assertEquals(VideoNavigationRules.VolumeDragResult(5, 20f), firstDrag)
        assertEquals(
            VideoNavigationRules.VolumeDragResult(4, 5f),
            VideoNavigationRules.volumeAfterDrag(firstDrag.volume, firstDrag.unprocessedDragPx, 20f, 10),
        )
        assertEquals(
            VideoNavigationRules.VolumeDragResult(10, -15f),
            VideoNavigationRules.volumeAfterDrag(10, 0f, -50f, 10),
        )
        assertEquals(
            VideoNavigationRules.VolumeDragResult(0, 0f),
            VideoNavigationRules.volumeAfterDrag(1, 0f, 350f, 10),
        )
    }

    @Test
    fun navigationMovesOnlyToAnExistingNeighbor() {
        assertEquals(1, VideoNavigationRules.neighborIndex(0, 3, 1))
        assertEquals(1, VideoNavigationRules.neighborIndex(2, 3, -1))
        assertNull(VideoNavigationRules.neighborIndex(0, 3, -1))
        assertNull(VideoNavigationRules.neighborIndex(2, 3, 1))
        assertNull(VideoNavigationRules.neighborIndex(4, 3, 1))
    }

    @Test
    fun controlTimerKeepsControlsVisibleWhileLockedOrAnOverlayIsOpen() {
        val base = VideoNavigationRules.ControlOverlayState(
            locked = false,
            queueVisible = false,
            sleepTimerVisible = false,
            trackMenuVisible = false,
            subtitleStyleVisible = false,
            audioEffectsVisible = false,
        )

        assertEquals(true, VideoNavigationRules.shouldAutoHideControls(true, base))
        assertEquals(false, VideoNavigationRules.shouldAutoHideControls(false, base))
        assertEquals(
            false,
            VideoNavigationRules.shouldAutoHideControls(true, base.copy(locked = true)),
        )
        assertEquals(
            false,
            VideoNavigationRules.shouldAutoHideControls(true, base.copy(subtitleStyleVisible = true)),
        )
        assertEquals(
            false,
            VideoNavigationRules.shouldAutoHideControls(true, base.copy(audioEffectsVisible = true)),
        )
    }

    @Test
    fun tapClassificationExcludesLockedMovedAndHeldGestures() {
        assertEquals(true, VideoNavigationRules.isSimpleTap(false, false, 80L, 400L))
        assertEquals(false, VideoNavigationRules.isSimpleTap(true, false, 80L, 400L))
        assertEquals(false, VideoNavigationRules.isSimpleTap(false, true, 80L, 400L))
        assertEquals(false, VideoNavigationRules.isSimpleTap(false, false, 400L, 400L))
        assertEquals(false, VideoNavigationRules.isSimpleTap(false, false, -1L, 400L))

        assertEquals(true, VideoNavigationRules.isDoubleTap(1_000L, 1_250L, 300L))
        assertEquals(false, VideoNavigationRules.isDoubleTap(1_000L, 1_350L, 300L))
        assertEquals(false, VideoNavigationRules.isDoubleTap(Long.MIN_VALUE, 1_250L, 300L))
    }

    @Test
    fun lifecycleAndPinchRulesRespectBackgroundAudioAndZoomBounds() {
        assertEquals(false, VideoNavigationRules.shouldPauseLocalPlaybackOnLifecycleLeave(true))
        assertEquals(true, VideoNavigationRules.shouldPauseLocalPlaybackOnLifecycleLeave(false))
        assertEquals(true, VideoNavigationRules.shouldHandOffToBackground(true))
        assertEquals(false, VideoNavigationRules.shouldHandOffToBackground(false))
        assertEquals(true, VideoNavigationRules.shouldReclaimBackgroundPlayback(true))
        assertEquals(false, VideoNavigationRules.shouldReclaimBackgroundPlayback(false))

        assertEquals(1f, VideoNavigationRules.zoomScaleAfterPinch(1f, 0.5f))
        assertEquals(3f, VideoNavigationRules.zoomScaleAfterPinch(2f, 2f))
        assertEquals(1.5f, VideoNavigationRules.zoomScaleAfterPinch(1f, 1.5f))
    }
}
