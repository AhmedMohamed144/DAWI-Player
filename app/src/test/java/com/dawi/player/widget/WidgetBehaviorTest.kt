package com.dawi.player.widget

import com.dawi.player.playback.PlaybackService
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
    fun artworkFallbackUsesDocumentedSourceOrder() {
        assertEquals(
            listOf(
                "custom or album cover",
                "embedded metadata bytes",
                "metadata artwork URI",
                "MediaStore",
                "retriever",
                "ambient fallback",
            ),
            WidgetArtworkPolicy.SOURCE_ORDER,
        )
    }

    @Test
    fun artworkDecodeAndReplacementRulesStaySafe() {
        assertEquals(1, WidgetArtworkPolicy.inSampleSize(512, 256))
        assertEquals(2, WidgetArtworkPolicy.inSampleSize(513, 256))
        assertEquals(4, WidgetArtworkPolicy.inSampleSize(2048, 1024))
        assertTrue(WidgetArtworkPolicy.shouldReplaceArtwork(true, false, true))
        assertTrue(WidgetArtworkPolicy.shouldReplaceArtwork(false, true, true))
        assertTrue(WidgetArtworkPolicy.shouldReplaceArtwork(false, false, false))
        assertFalse(WidgetArtworkPolicy.shouldReplaceArtwork(false, false, true))
        assertTrue(WidgetArtworkPolicy.bytesSignature(ByteArray(0))?.startsWith("bytes:e3b0c442") == true)
    }

    @Test
    fun artworkCacheIdentityChangesWhenTrackIdOrUriChanges() {
        val first = WidgetArtworkPolicy.cacheSignature("23", "content://media/23", "none")
        val anotherTrack = WidgetArtworkPolicy.cacheSignature("24", "content://media/24", "none")
        val changedUri = WidgetArtworkPolicy.cacheSignature("23", "content://media/23-alt", "none")

        assertTrue(first != anotherTrack)
        assertTrue(first != changedUri)
        assertTrue(WidgetArtworkPolicy.shouldReplaceArtwork(false, first != anotherTrack, true))
        assertTrue(WidgetArtworkPolicy.shouldReplaceArtwork(false, first != changedUri, true))
    }

    @Test
    fun widgetArtworkSourceAndScalingArePresentInImplementations() {
        val root = findProjectRoot()
        val store = File(root, "app/src/main/java/com/dawi/player/widget/WidgetStateStore.kt").readText()
        val renderer = File(root, "app/src/main/java/com/dawi/player/widget/DawiWidgetProvider.kt").readText()
        val proguard = File(root, "app/proguard-rules.pro").readText()

        assertTrue(store.indexOf("decodeScaledFile") < store.indexOf("decodeScaledBytes"))
        assertTrue(store.indexOf("decodeScaledBytes") < store.indexOf("decodeScaledUri"))
        assertTrue(store.indexOf("decodeScaledUri") < store.indexOf("loadThumbnail"))
        assertTrue(store.contains("MAX_DECODE_EDGE = 512"))
        assertTrue(store.contains("inSampleSize"))
        assertTrue(store.contains("AtomicFile"))
        assertTrue(renderer.contains("WidgetBitmapRenderer.roundedThumbnail"))
        assertTrue(renderer.contains("WidgetBitmapBudget.backdropDimensions"))
        assertTrue(proguard.contains("-keep class com.dawi.player.widget.**"))
    }

    @Test
    fun allWidgetLayoutsExposeTheCoverImageViewUpdatedByProvider() {
        val root = findProjectRoot()
        listOf("bar", "card", "square").forEach { layout ->
            val xml = File(root, "app/src/main/res/layout/widget_$layout.xml").readText()
            assertTrue("widget_$layout is missing widget_cover", xml.contains("@+id/widget_cover"))
        }

        val provider = File(root, "app/src/main/java/com/dawi/player/widget/DawiWidgetProvider.kt").readText()
        assertTrue(provider.contains("setImageViewBitmap(R.id.widget_cover, thumb)"))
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
        val app = File(root, "app/src/main/java/com/dawi/player/ui/DawiApp.kt").readText()
        val store = File(root, "app/src/main/java/com/dawi/player/widget/WidgetStateStore.kt").readText()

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
