package com.pulseplay.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF090B0A)
val Surface = Color(0xFF151A17)
val Elevated = Color(0xFF202A23)
val Mint = Color(0xFFB8F28B)
val TextPrimary = Color(0xFFF4F6F2)
val TextMuted = Color(0xFFA3ADA5)

private val WarmCrimson = Color(0xFFE15A45)
private val WarmAmber = Color(0xFFFFB15A)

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
    CoverGlow("Cover Glow (Dynamic)", WarmCrimson, WarmAmber, Ink),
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
    val accentGlow: Color,
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val isLight: Boolean,
) {
    val accent: Color get() = primary
    fun onAccent(): Color = primary.readableOn()
}

fun pulsePalette(theme: PulseTheme, cover: Color? = null): PulsePalette {
    val accent: Color
    val secondary: Color
    if (theme == PulseTheme.CoverGlow) {
        accent = (cover ?: WarmCrimson).harmonizedAccent()
        secondary = if (cover != null) accent.companionAccent() else WarmAmber.harmonizedAccent()
    } else {
        accent = theme.primary
        secondary = theme.secondary
    }
    val glow = accent.lighten()
    val textPrimary = if (theme.isLight) Color(0xFF1B1E22) else TextPrimary
    val textMuted = if (theme.isLight) Color(0xFF5C656C) else TextMuted
    val surface = if (theme.isLight) Color.White else theme.background.lift(0.055f)
    val elevated = if (theme.isLight) Color(0xFFE7EEF3) else theme.background.lift(0.11f)
    return PulsePalette(
        primary = accent,
        secondary = secondary,
        accentGlow = glow,
        background = theme.background,
        surface = surface,
        elevated = elevated,
        textPrimary = textPrimary,
        textMuted = textMuted,
        isLight = theme.isLight,
    )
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

fun Color.lift(amount: Float): Color = Color(
    red = (red + amount).coerceIn(0f, 1f),
    green = (green + amount).coerceIn(0f, 1f),
    blue = (blue + amount).coerceIn(0f, 1f),
)

fun Color.harmonizedAccent(): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (red * 255f).toInt().coerceIn(0, 255),
        (green * 255f).toInt().coerceIn(0, 255),
        (blue * 255f).toInt().coerceIn(0, 255),
        hsv,
    )
    if (hsv[1] < 0.08f) return WarmCrimson
    hsv[1] = hsv[1].coerceIn(0.48f, 0.86f)
    hsv[2] = hsv[2].coerceIn(0.62f, 0.94f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun Color.companionAccent(): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (red * 255f).toInt().coerceIn(0, 255),
        (green * 255f).toInt().coerceIn(0, 255),
        (blue * 255f).toInt().coerceIn(0, 255),
        hsv,
    )
    hsv[0] = (hsv[0] + 28f) % 360f
    hsv[1] = (hsv[1] * 0.72f).coerceIn(0.28f, 0.7f)
    hsv[2] = (hsv[2] * 0.78f).coerceIn(0.32f, 0.72f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun Color.readableOn(): Color {
    val luminance = red * 0.299f + green * 0.587f + blue * 0.114f
    return if (luminance > 0.64f) Color(0xFF141210) else Color(0xFFF7F4EF)
}

fun pulseBackground(palette: PulsePalette, coverSecondary: Color = palette.secondary): Brush =
    Brush.verticalGradient(listOf(palette.background, coverSecondary.copy(alpha = 0.48f), palette.background))

@Composable
fun ThemePreviewCard(
    title: String,
    palette: PulsePalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .height(96.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accent else Color.White.copy(alpha = 0.08f),
                shape = shape,
            )
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.background,
                        palette.secondary.copy(alpha = 0.72f),
                        palette.accent.copy(alpha = 0.42f),
                        palette.background,
                    ),
                ),
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(
                title,
                color = if (palette.isLight) Color(0xFF1B1E22) else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = palette.onAccent(),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.size(8.dp))
                Box(
                    Modifier.weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                ) {
                    Box(
                        Modifier.fillMaxWidth(0.64f).height(4.dp).clip(CircleShape)
                            .background(palette.accentGlow),
                    )
                }
            }
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
            )
        }
    }
}

@Composable
fun PulsePlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseColors,
        content = content,
    )
}
