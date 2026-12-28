package com.dawi.player.playback

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors

class WidgetPlaybackSnapshotTest {
    @Test
    fun snapshotIsCapturedOnMainBeforeIoReceivesOnlySnapshotValues() {
        val mainDispatcher = Executors.newSingleThreadExecutor { Thread(it, "widget-snapshot-main") }
            .asCoroutineDispatcher()
        val ioDispatcher = Executors.newSingleThreadExecutor { Thread(it, "widget-snapshot-io") }
            .asCoroutineDispatcher()
        try {
            runBlocking {
                var capturedOn = ""
                dispatchWidgetSnapshot(
                    captureDispatcher = mainDispatcher,
                    ioDispatcher = ioDispatcher,
                    capture = {
                        capturedOn = Thread.currentThread().name
                        WidgetPlaybackSnapshot(
                            mediaKey = "track-7",
                            title = "Track",
                            artist = "Artist",
                            album = "Album",
                            uri = null,
                            playing = true,
                            positionMs = 1_200L,
                            durationMs = 4_000L,
                            shuffleModeEnabled = true,
                            repeatMode = 2,
                        )
                    },
                    update = { snapshot ->
                        assertTrue(Thread.currentThread().name.startsWith("widget-snapshot-io"))
                        assertTrue(capturedOn.startsWith("widget-snapshot-main"))
                        assertEquals("track-7", snapshot.mediaKey)
                        assertEquals(1_200L, snapshot.positionMs)
                        assertEquals(4_000L, snapshot.durationMs)
                        assertEquals(true, snapshot.shuffleModeEnabled)
                        assertEquals(2, snapshot.repeatMode)
                    },
                )
            }
        } finally {
            mainDispatcher.close()
            ioDispatcher.close()
        }
    }
}
