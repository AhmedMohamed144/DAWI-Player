package com.dawi.player.widget

import com.dawi.player.playback.PlaybackService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetCommandRoutingTest {
    private val allCommands = listOf(
        PlaybackService.ACTION_WIDGET_PLAY_PAUSE,
        PlaybackService.ACTION_WIDGET_NEXT,
        PlaybackService.ACTION_WIDGET_PREV,
        PlaybackService.ACTION_WIDGET_SHUFFLE,
        PlaybackService.ACTION_WIDGET_REPEAT,
        PlaybackService.ACTION_WIDGET_FAVORITE,
    )

    @Test
    fun requestCodesStayUniqueAcrossWidgetIdsAndActions() {
        val codes = mutableSetOf<Int>()
        for (widgetId in 1..64) {
            for (action in allCommands + DawiWidgetProvider.ACTION_OPEN) {
                val code = DawiWidgetProvider.widgetPendingRequestCode(widgetId, action)
                assertTrue("Duplicate request code for widget $widgetId action $action", codes.add(code))
            }
        }
    }

    @Test
    fun shuffleRepeatAndFavoriteDebounceIndependentlyPerWidget() {
        val debouncer = WidgetActionDebouncer()
        assertTrue(debouncer.shouldAccept(7, PlaybackService.ACTION_WIDGET_SHUFFLE, 1_000L))
        assertFalse(debouncer.shouldAccept(7, PlaybackService.ACTION_WIDGET_SHUFFLE, 1_150L))
        assertTrue(debouncer.shouldAccept(7, PlaybackService.ACTION_WIDGET_REPEAT, 1_150L))
        assertTrue(debouncer.shouldAccept(7, PlaybackService.ACTION_WIDGET_FAVORITE, 1_150L))
        assertTrue(debouncer.shouldAccept(8, PlaybackService.ACTION_WIDGET_SHUFFLE, 1_150L))
        assertTrue(debouncer.shouldAccept(7, PlaybackService.ACTION_WIDGET_SHUFFLE, 1_200L))
    }

    @Test
    fun everyBlockedCommandFallsBackToTheTrampoline() {
        val source = File(root, "app/src/main/java/com/dawi/player/widget/DawiWidgetProvider.kt").readText()
        val receiveBody = source.substringAfter("override fun onReceive").substringBefore("private fun startTrampoline")
        assertEquals(
            "Each FGS failure catch block must fall back to the trampoline for any command.",
            3,
            Regex("startTrampoline\\(context, action\\)").findAll(receiveBody).count(),
        )
        assertFalse(
            "Trampoline fallback must not be restricted to PLAY_PAUSE.",
            receiveBody.contains("action == PlaybackService.ACTION_WIDGET_PLAY_PAUSE"),
        )
    }

    @Test
    fun trampolineAcceptsAllSixWidgetCommands() {
        allCommands.forEach { action ->
            assertTrue("Trampoline must accept $action", PlaybackService.isWidgetCommand(action))
        }
        val source = File(root, "app/src/main/java/com/dawi/player/widget/WidgetCommandTrampolineActivity.kt").readText()
        assertTrue(source.contains("PlaybackService.isWidgetCommand(action)"))
        assertFalse("Trampoline must not gate on a single action.", source.contains("ACTION_WIDGET_PLAY_PAUSE"))
    }

    @Test
    fun artworkIsRetriedWhenTheCachedFileIsMissing() {
        val source = File(root, "app/src/main/java/com/dawi/player/widget/WidgetStateStore.kt").readText()
        assertTrue(
            "Service playback must retry artwork when the cached file is gone.",
            source.contains("shouldReplaceArtwork(isNewTrack, artworkChanged, artworkFile(context).exists())"),
        )
        assertTrue(
            "App-side updates must not erase artwork for the same track.",
            source.contains("artwork != null || previousKey != entry.mediaKey || previousSignature != artworkSignature"),
        )
    }

    @Test
    fun favoriteToggleFlipsImmediatelyAndGuardsStaleReads() {
        val source = File(root, "app/src/main/java/com/dawi/player/playback/PlaybackService.kt").readText()
        val toggle = source.substringAfter("private suspend fun toggleWidgetFavorite").substringBefore("private val favoriteCommand")
        assertTrue("Favorite must flip the widget state before the DB round-trip.", toggle.indexOf("WidgetStateStore.setFavorite") < toggle.indexOf("withContext(Dispatchers.IO)"))
        assertTrue("Stale favorite reads must be generation-guarded.", source.contains("generation == favoriteGeneration"))
    }

    private val root: File by lazy {
        var dir = File(System.getProperty("user.dir"))
        repeat(4) {
            if (File(dir, "app/src/main").isDirectory) return@lazy dir
            dir = dir.parentFile ?: return@repeat
        }
        File(System.getProperty("user.dir"))
    }
}
