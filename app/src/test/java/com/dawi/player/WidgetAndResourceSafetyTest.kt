package com.dawi.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class WidgetAndResourceSafetyTest {
    private val root = findProjectRoot()

    @Test
    fun everyWidgetLayoutUsesOnlyRemoteViewCoreViews() {
        val whitelist = setOf(
            "FrameLayout", "LinearLayout", "RelativeLayout", "ImageView",
            "ImageButton", "TextView", "ProgressBar",
        )
        listOf("widget_bar.xml", "widget_card.xml", "widget_square.xml").forEach { name ->
            val layout = File(root, "app/src/main/res/layout/$name")
            val document = parse(layout)
            val elements = document.getElementsByTagName("*")
            for (index in 0 until elements.length) {
                val element = elements.item(index) as Element
                assertTrue("$name contains disallowed ${element.tagName}", element.tagName in whitelist)
            }
        }
    }

    @Test
    fun squareLayoutContainsNoViewOrSpaceSpacer() {
        val text = File(root, "app/src/main/res/layout/widget_square.xml").readText()
        assertFalse(text.contains("<View"))
        assertFalse(text.contains("<Space"))
        assertTrue(text.contains("<FrameLayout"))
    }

    @Test
    fun widgetOpenClickIsRestrictedToInfoAreasAndControlsAreBoundById() {
        val provider = File(root, "app/src/main/java/com/dawi/player/widget/DawiWidgetProvider.kt").readText()
        assertTrue(provider.contains("setOnClickPendingIntent(R.id.widget_info"))
        assertFalse(provider.contains("setOnClickPendingIntent(R.id.widget_root"))

        listOf("widget_bar.xml", "widget_card.xml", "widget_square.xml").forEach { name ->
            val layout = File(root, "app/src/main/res/layout/$name").readText()
            assertTrue("$name lacks the info click target", layout.contains("@+id/widget_info"))
            listOf("widget_previous", "widget_play", "widget_next").forEach { id ->
                assertTrue("$name lacks $id", layout.contains("@+id/$id"))
                assertTrue("Kotlin binding for $id is missing", provider.contains("R.id.$id"))
            }
        }

        assertFalse(provider.contains("MediaController.Builder"))
        assertFalse(provider.contains("bindService("))
    }

    @Test
    fun widgetInfoFilesUsePreviewImageAndNoPreviewLayout() {
        listOf("widget_bar_info.xml", "widget_card_info.xml", "widget_square_info.xml").forEach { name ->
            val text = File(root, "app/src/main/res/xml/$name").readText()
            assertTrue(text.contains("android:previewImage"))
            assertFalse(text.contains("android:previewLayout"))
            assertTrue(text.contains("android:updatePeriodMillis=\"0\""))
        }
    }

    @Test
    fun backdropFallbackDrawableAndAllGlbAssetsExist() {
        assertTrue(File(root, "app/src/main/res/drawable/widget_backdrop_fallback.xml").isFile)
        val rankNames = listOf("pawn", "bishop", "knight", "rook", "queen", "king")
        listOf("light", "dark").forEach { stone ->
            rankNames.forEach { rank ->
                assertTrue(
                    "Missing $rank $stone",
                    File(root, "app/src/main/assets/models/${rank}_${stone}.glb").isFile,
                )
            }
        }
    }

    @Test
    fun twelveLocaleResourcesMatchEnglishKeys() {
        val english = readStringKeys(File(root, "app/src/main/res/values/strings.xml"))
        val localeDirs = listOf(
            "values", "values-ar", "values-es", "values-fr", "values-de",
            "values-pt-rBR", "values-tr", "values-ru", "values-zh-rCN",
            "values-ja", "values-ko", "values-hi",
        )
        localeDirs.forEach { dir ->
            val keys = readStringKeys(File(root, "app/src/main/res/$dir/strings.xml"))
            assertEquals("Missing or extra keys in $dir", english, keys)
        }
    }

    @Test
    fun manifestLocaleConfigAndAliasesStayAtRequiredCounts() {
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:localeConfig=\"@xml/locales_config\""))
        assertFalse(manifest.contains("android.permission.RECORD_AUDIO"))
        assertFalse(manifest.contains("android.permission.SYSTEM_ALERT_WINDOW"))
        assertTrue(manifest.contains("android:theme=\"@style/Theme.DAWI\""))
        assertEquals(10, Regex("""<activity-alias""").findAll(manifest).count())
        assertEquals(10, Regex("""IconDawi\d{2}""").findAll(manifest).count())
        assertEquals(3, Regex("""<receiver android:name="\.widget\.[^"]+WidgetProvider""").findAll(manifest).count())
    }

    @Test
    fun appCompatThemeExistsWithoutPlatformThemeOverride() {
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:theme=\"@style/Theme.DAWI\""))
        assertTrue(manifest.contains("android:theme=\"@android:style/Theme.NoDisplay\""))
        val qualifierFiles = listOf(
            File(root, "app/src/main/res/values/themes.xml"),
            File(root, "app/src/main/res/values-night/themes.xml"),
        )
        qualifierFiles.forEach { file ->
            assertTrue("${file.path} missing", file.isFile)
            val text = file.readText()
            assertTrue(text.contains("Theme.AppCompat.DayNight.NoActionBar"))
            assertFalse(text.contains("Theme.NoDisplay"))
        }
    }

    private fun findProjectRoot(): File {
        var dir = File(System.getProperty("user.dir"))
        repeat(4) {
            if (File(dir, "app/src/main").isDirectory) return dir
            dir = dir.parentFile ?: return@repeat
        }
        return File(System.getProperty("user.dir"))
    }

    private fun parse(file: File) =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(file)

    private fun readStringKeys(file: File): Set<String> {
        val document = parse(file)
        val elements = document.getElementsByTagName("string")
        return (0 until elements.length).map { index ->
            (elements.item(index) as Element).getAttribute("name")
        }.toSet()
    }
}
