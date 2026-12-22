package com.pulseplay.widget

import com.pulseplay.playback.PlaybackService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicInteger
import java.io.File

class WidgetBehaviorTest {
    @Test
    fun repeatedActionIsDebouncedPerWidgetAndAction() {
        val debouncer = WidgetActionDebouncer()

        assertTrue(debouncer.shouldAccept(12, PlaybackService.ACTION_WIDGET_PLAY_PAUSE, 1_000L))
        assertFalse(debouncer.shouldAccept(12, PlaybackService.ACTION_WIDGET_PLAY_PAUSE, 1_199L))
        assertTrue(debouncer.shouldAccept(12, PlaybackService.ACTION_WIDGET_PLAY_PAUSE, 1_200L))
        assertTrue(debouncer.shouldAccept(12, PlaybackService.ACTION_WIDGET_NEXT, 1_200L))
        assertTrue(debouncer.shouldAccept(13, PlaybackService.ACTION_WIDGET_PLAY_PAUSE, 1_200L))
    }

    @Test
    fun concurrentWidgetCommandsRunSingleFlight() = runBlocking {
        val singleFlight = WidgetCommandSingleFlight()
        val active = AtomicInteger()
        val maximumActive = AtomicInteger()
        val commands = List(3) {
            async {
                singleFlight.run {
                    val nowActive = active.incrementAndGet()
                    maximumActive.updateAndGet { previous -> maxOf(previous, nowActive) }
                    delay(20L)
                    active.decrementAndGet()
                }
            }
        }

        commands.forEach { it.await() }

        assertEquals(1, maximumActive.get())
    }

    @Test
    fun allCanvasBitmapsStayWithinRemoteViewsBudget() {
        WidgetTemplate.values().forEach { template ->
            assertTrue(
                "$template bitmap is too large",
                WidgetBitmapBudget.byteCount(template) < 400L * 1024L,
            )
            assertTrue(WidgetBitmapBudget.byteCount(template) < 300_000L)
        }
    }

    @Test
    fun backdropDimensionsReactToWidgetOptionsAndStayWithinPayloadBudget() {
        val (smallWidth, smallHeight) = WidgetBitmapBudget.dimensionsFromDp(250, 60, 3f)
        assertEquals(240, smallWidth)
        assertEquals(180, smallHeight)

        val (squareWidth, squareHeight) = WidgetBitmapBudget.dimensionsFromDp(120, 120, 3f)
        assertEquals(240, squareWidth)
        assertEquals(240, squareHeight)

        val payloadBytes = WidgetBitmapBudget.byteCount(240, 240, 4) + WidgetBitmapBudget.THUMBNAIL_MAX_BYTES
        assertTrue(payloadBytes < WidgetBitmapBudget.MAX_PAYLOAD_BYTES)
    }

    @Test
    fun blurHelperHandlesSmallAndMissingDimensionsSafely() {
        assertEquals(1 to 1, WidgetBitmapBudget.blurSafetyDimension(0, 0))
        assertEquals(64 to 64, WidgetBitmapBudget.blurSafetyDimension(64, 64))
        assertEquals(1 to 32, WidgetBitmapBudget.blurSafetyDimension(-4, 32))
    }

    @Test
    fun thumbnailStaysWithinCompactByteLimit() {
        assertEquals(128 to 128, WidgetBitmapBudget.thumbnailDimensions(256, 256))
        assertEquals(128 to 128, WidgetBitmapBudget.thumbnailDimensions(0, 0))
        assertEquals(128 * 128 * 4L, WidgetBitmapBudget.thumbnailByteCount())
        assertTrue(WidgetBitmapBudget.thumbnailByteCount() <= 128 * 128 * 4L)
    }

    @Test
    fun commandRouteTargetsApplicationPackageAndPlaybackService() {
        val route = widgetCommandRoute(
            packageName = "com.dawi.player",
            action = PlaybackService.ACTION_WIDGET_NEXT,
        )

        assertEquals("com.dawi.player", route.packageName)
        assertEquals(PlaybackService::class.java.name, route.serviceClassName)
        assertEquals(PlaybackService.ACTION_WIDGET_NEXT, route.action)
    }

    @Test
    fun allWidgetCommandsHaveDistinctActionsAndRequestCodesPerWidget() {
        val actions = listOf(
            PlaybackService.ACTION_WIDGET_PLAY_PAUSE,
            PlaybackService.ACTION_WIDGET_NEXT,
            PlaybackService.ACTION_WIDGET_PREV,
            PlaybackService.ACTION_WIDGET_SHUFFLE,
            PlaybackService.ACTION_WIDGET_REPEAT,
            PlaybackService.ACTION_WIDGET_FAVORITE,
        )

        assertEquals(actions.size, actions.toSet().size)
        listOf(1, 2, 3).forEach { widgetId ->
            val requestCodes = actions.map { DawiWidgetProvider.widgetPendingRequestCode(widgetId, it) }
            assertEquals(requestCodes.size, requestCodes.toSet().size)
        }
    }

    @Test
    fun themeChangesUpdateWidgetColorsAndPushRefreshForEveryProvider() {
        val root = findProjectRoot()
        val app = File(root, "app/src/main/java/com/pulseplay/ui/PulsePlayApp.kt").readText()
        val store = File(root, "app/src/main/java/com/pulseplay/widget/WidgetStateStore.kt").readText()

        assertTrue(app.contains("LaunchedEffect(currentResolvedEntry?.id, theme, themeMode, isLightMode"))
        assertTrue(app.contains("WidgetStateStore.updateFromApp("))
        assertTrue(store.contains("DawiWidgetProvider.refreshAll(context)"))
    }

    @Test
    fun emptyAndRestoredWidgetStateHaveStableDisplayText() {
        assertEquals(
            WidgetText("DAWI", "Tap to listen"),
            WidgetDisplayText.resolve("", null),
        )
        assertEquals(
            WidgetText("Restored track", "Restored artist"),
            WidgetDisplayText.resolve("Restored track", "Restored artist"),
        )
    }

    private fun findProjectRoot(): File {
        var dir = File(System.getProperty("user.dir"))
        repeat(4) {
            if (File(dir, "app/src/main").isDirectory) return dir
            dir = dir.parentFile ?: return@repeat
        }
        return File(System.getProperty("user.dir"))
    }
}
