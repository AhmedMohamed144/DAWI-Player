package com.pulseplay

import androidx.compose.ui.graphics.Color
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.pulsePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PulseThemeTest {
    @Test
    fun exposesThirtySelectablePalettesAndKeepsCoverGlowAsAMode() {
        assertEquals(30, PulseTheme.selectable.size)
        assertFalse(PulseTheme.selectable.contains(PulseTheme.CoverGlow))
        assertEquals(10, PulseTheme.selectable.indexOf(PulseTheme.DawiMidnight))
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
    fun allThemeAccentsMeetReadableForegroundContrast() {
        PulseTheme.selectable.forEach { theme ->
            val palette = pulsePalette(theme)
            val lighter = maxOf(luminance(palette.primary), luminance(palette.onAccent()))
            val darker = minOf(luminance(palette.primary), luminance(palette.onAccent()))
            assertTrue(theme.title, (lighter + 0.05f) / (darker + 0.05f) >= 4.5f)
        }
    }

    private fun luminance(color: Color): Float {
        fun linear(channel: Float): Float =
            if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * linear(color.red) + 0.7152f * linear(color.green) + 0.0722f * linear(color.blue)
    }
}
