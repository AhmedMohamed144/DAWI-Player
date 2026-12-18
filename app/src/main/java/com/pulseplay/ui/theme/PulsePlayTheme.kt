package com.pulseplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

val Ink = Color(0xFF090B0A)
val Surface = Color(0xFF151A17)
val Elevated = Color(0xFF202A23)
val Mint = Color(0xFFB8F28B)
val TextPrimary = Color(0xFFF4F6F2)
val TextMuted = Color(0xFFA3ADA5)

private val PulseColors = darkColorScheme(
    primary = Mint,
    onPrimary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    secondary = Color(0xFF80D6C1),
    onSurfaceVariant = TextMuted,
)

enum class PulseTheme(val title: String, val primary: Color, val secondary: Color, val background: Color, val isLight: Boolean = false) {
    CoverGlow("Cover Glow (Dynamic)", Mint, Color(0xFF80D6C1), Ink),
    AmoledMint("AMOLED Mint", Color(0xFF77FFC9), Color(0xFF3DAF88), Color.Black),
    CyberNeon("Cyber Neon", Color(0xFF00E5FF), Color(0xFFFF4FD8), Color.Black),
    CrimsonPulse("Crimson Pulse", Color(0xFFFF6868), Color(0xFFD94B63), Color(0xFF120708)),
    PurpleSynth("Purple Synth", Color(0xFFD66EFF), Color(0xFFFF79C6), Color(0xFF10091A)),
    OceanAbyss("Ocean Abyss", Color(0xFF52D8D8), Color(0xFF2A79A8), Color(0xFF071219)),
    SunsetEmber("Sunset Ember", Color(0xFFFFB45E), Color(0xFFE66A3C), Color(0xFF1A0D0C)),
    EmeraldStudio("Emerald Studio", Color(0xFF8CF5A5), Color(0xFF58C978), Color(0xFF07130E)),
    RoseVelvet("Rose Velvet", Color(0xFFECA7A7), Color(0xFFC98B79), Color(0xFF180E10)),
    ArcticFrost("Arctic Frost", Color(0xFF1976D2), Color(0xFF56A7A0), Color(0xFFF4F7FA), true),
    WarmSand("Warm Sand", Color(0xFFA66B3C), Color(0xFFD2A36B), Color(0xFFF7F1E7), true),
}

data class PulsePalette(
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val isLight: Boolean,
)

fun pulsePalette(theme: PulseTheme, cover: Color? = null): PulsePalette {
    if (theme == PulseTheme.CoverGlow && cover != null) {
        val darkCover = cover.copy(alpha = 1f).darken()
        return PulsePalette(cover.lighten(), darkCover, Color(0xFF090B0A), darkCover.copy(alpha = 0.72f), false)
    }
    return PulsePalette(theme.primary, theme.secondary, theme.background,
        if (theme.isLight) theme.background else theme.background.copy(alpha = 0.88f),
        theme.isLight)
}

fun Color.darken(): Color = Color(
    red = red * 0.42f,
    green = green * 0.42f,
    blue = blue * 0.42f,
)

fun Color.lighten(): Color = Color(
    red = (red * 0.55f + 0.45f).coerceAtMost(1f),
    green = (green * 0.55f + 0.45f).coerceAtMost(1f),
    blue = (blue * 0.55f + 0.45f).coerceAtMost(1f),
)

fun pulseBackground(palette: PulsePalette, coverSecondary: Color = palette.secondary): Brush =
    Brush.verticalGradient(listOf(palette.background, coverSecondary.copy(alpha = 0.48f), palette.background))

@Composable
fun PulsePlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseColors,
        content = content,
    )
}
