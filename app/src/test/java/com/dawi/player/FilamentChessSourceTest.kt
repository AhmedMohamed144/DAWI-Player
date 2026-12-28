package com.dawi.player

import com.dawi.player.ui.ChessModelAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FilamentChessSourceTest {
    @Test
    fun nativeUtilsAreInitializedBeforeEngineCreation() {
        val source = File(findProjectRoot(), "app/src/main/java/com/dawi/player/ui/FilamentChessView.kt").readText()
        val initialization = source.indexOf("initializeFilament()")
        val engineCreation = source.indexOf("Engine.create()")

        assertTrue("Filament initializer must appear before Engine.create().", initialization >= 0)
        assertTrue("Engine.create() must follow Filament initialization.", engineCreation > initialization)
        assertTrue(source.contains("Utils.init()"))
    }

    @Test
    fun defaultChessMaterialsFollowThemeBrightnessAndManualOverride() {
        assertEquals("light", ChessModelAssets.stoneAsset(darkTheme = true))
        assertEquals("dark", ChessModelAssets.stoneAsset(darkTheme = false))
        assertEquals("light", ChessModelAssets.stoneAsset(darkTheme = false, manualLightOverride = true))
        assertEquals("dark", ChessModelAssets.stoneAsset(darkTheme = true, manualLightOverride = false))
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
