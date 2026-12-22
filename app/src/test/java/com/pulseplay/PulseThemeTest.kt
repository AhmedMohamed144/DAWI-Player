package com.pulseplay

import androidx.compose.ui.graphics.Color
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.ThemeMode
import com.pulseplay.ui.theme.pulsePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PulseThemeTest {
    @Test
    fun exposesExactlyTenSelectablePalettes() {
        assertEquals(10, PulseTheme.selectable.size)
        assertEquals(0, PulseTheme.selectable.indexOf(PulseTheme.DawiMidnight))
        assertEquals(0, PulseTheme.selectable.size % 2)
    }

    @Test
    fun defaultPaletteMatchesDawiMidnightAndUsesReadableTextOnAccent() {
        val palette = pulsePalette(PulseTheme.DawiMidnight)

        assertEquals(Color(0xFF0E0829), palette.background)
        assertEquals(Color(0xFF171038), palette.surface)
        assertEquals(Color(0xFF2FF5A8), palette.primary)
        assertEquals(Color(0xFFA88BFA), palette.secondary)
        assertTrue(palette.onAccent().red < 0.2f)
    }

    @Test
    fun lightPaletteUsesDarkForeground() {
        val palette = pulsePalette(PulseTheme.PureEditorialLight)

        assertTrue(palette.isLight)
        assertTrue(palette.textPrimary.red < 0.2f)
        assertTrue(palette.onAccent().red > 0.8f)
    }

    @Test
    fun explicitThemeModeOverridesPaletteBrightnessAndKeepsAccentsVisible() {
        val forcedLight = pulsePalette(PulseTheme.DawiMidnight, isLightOverride = true)
        val forcedDark = pulsePalette(PulseTheme.PureEditorialLight, isLightOverride = false)

        assertTrue(forcedLight.isLight)
        assertEquals(Color(0xFFF7F5F9), forcedLight.background)
        assertFalse(forcedDark.isLight)
        assertEquals(Color(0xFF121018), forcedDark.background)
        assertTrue(contrast(forcedLight.primary, forcedLight.background) >= 3f)
        assertTrue(contrast(forcedDark.primary, forcedDark.background) >= 3f)
        assertEquals(listOf("Dark", "Light", "Follow System"), ThemeMode.entries.map(ThemeMode::label))
    }

    @Test
    fun allThemeAccentsMeetReadableForegroundContrast() {
        PulseTheme.selectable.forEach { theme ->
            val palette = pulsePalette(theme)
            val lighter = maxOf(luminance(palette.primary), luminance(palette.onAccent()))
            val darker = minOf(luminance(palette.primary), luminance(palette.onAccent()))
            assertTrue(theme.title, (lighter + 0.05f) / (darker + 0.05f) >= 4.5f)
            val titleLighter = maxOf(luminance(palette.textPrimary), luminance(palette.surface))
            val titleDarker = minOf(luminance(palette.textPrimary), luminance(palette.surface))
            assertTrue(
                "${theme.title} title/surface",
                (titleLighter + 0.05f) / (titleDarker + 0.05f) >= 4.5f,
            )
        }
    }

    private fun luminance(color: Color): Float {
        fun linear(channel: Float): Float =
            if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * linear(color.red) + 0.7152f * linear(color.green) + 0.0722f * linear(color.blue)
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(luminance(first), luminance(second))
        val darker = minOf(luminance(first), luminance(second))
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
