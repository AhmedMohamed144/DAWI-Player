package com.pulseplay.ui.theme

import com.pulseplay.R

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
import kotlin.math.pow

val Ink = Color(0xFF0E0829)
val Surface = Color(0xFF171038)
val Elevated = Color(0xFF252047)
val Mint = Color(0xFF2FF5A8)
val TextPrimary = Color(0xFFFFFFFF)
val TextMuted = Color(0xFFA8A2BE)

private val WarmCrimson = Color(0xFFE15A45)
private val WarmAmber = Color(0xFFFFB15A)
private fun color(hex: String): Color =
    Color(0xFF000000L or hex.removePrefix("#").toLong(16))

enum class PulseTheme(
    val title: String,
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val group: String = "Dark",
    val isLight: Boolean = false,
    val surfaceColor: Color? = null,
    val titleRes: Int = 0,
) {
    DawiMidnight("DAWI Midnight", color("#2FF5A8"), color("#A88BFA"), color("#0E0829"), "Neon", false, surfaceColor = color("#171038"), titleRes = R.string.theme_dawi_midnight),
    PureAmoled("Pure AMOLED", color("#FFFFFF"), color("#9CA3AF"), color("#000000"), "Classic", titleRes = R.string.theme_pure_amoled),
    ObsidianGold("Obsidian Gold", color("#E6B84C"), color("#F5D680"), color("#0D0B08"), titleRes = R.string.theme_obsidian_gold),
    MidnightIce("Midnight Ice", color("#FFFFFF"), color("#66BFFF"), color("#061326"), titleRes = R.string.theme_midnight_ice),
    ForestMintSand("Forest Mint Sand", color("#3FD6A8"), color("#E6C292"), color("#07261E"), titleRes = R.string.theme_forest_mint_sand),
    RoyalPurple("Royal Purple", color("#8B5CF6"), color("#FFB59E"), color("#1B0B3B"), titleRes = R.string.theme_royal_purple),
    CyberAqua("Cyber Aqua", color("#14E2F5"), color("#A5F3FC"), color("#080D16"), "Neon", titleRes = R.string.theme_cyber_aqua),
    PureEditorialLight("Pure Editorial Light", color("#141414"), color("#666666"), color("#F8F8F8"), "Light", true, titleRes = R.string.theme_pure_editorial_light),
    WarmCreamRust("Warm Cream Rust", color("#C45C3E"), color("#234B3E"), color("#FAF4EC"), "Light", true, titleRes = R.string.theme_warm_cream_rust),
    SnowCobalt("Snow Cobalt", color("#1D4ED8"), color("#3B82F6"), color("#F5F7FA"), "Light", true, titleRes = R.string.theme_snow_cobalt);

    val isLightTheme: Boolean get() = isLight

    companion object {
        val selectable: List<PulseTheme> = entries.toList()
        val groups = listOf("Dark", "Neon", "Light", "Classic")
    }
}

enum class ThemeMode(val label: String, val labelRes: Int) {
    Dark("Dark", R.string.theme_mode_dark),
    Light("Light", R.string.theme_mode_light),
    FollowSystem("Follow System", R.string.theme_mode_follow_system),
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

fun pulsePalette(theme: PulseTheme, cover: Color? = null, isLightOverride: Boolean? = null): PulsePalette {
    val baseAccent = theme.primary
    val isLight = isLightOverride ?: theme.isLight
    val background = if (isLight == theme.isLight) theme.background else if (isLight) {
        Color(0xFFF7F5F9)
    } else {
        Color(0xFF121018)
    }
    val accent = if (isLight == theme.isLight) baseAccent else baseAccent.withContrastAgainst(background)
    val secondary = theme.secondary
    val textPrimary = if (isLight) Color(0xFF141414) else TextPrimary
    val textMuted = if (isLight) Color(0xFF555555) else TextMuted
    val surface = theme.surfaceColor?.takeIf { isLight == theme.isLight } ?: if (isLight) {
        background.lift(-0.035f)
    } else background.lift(0.055f)
    val elevated = if (isLight) background.lift(-0.075f) else background.lift(0.11f)
    return PulsePalette(
        primary = accent,
        secondary = secondary,
        accentGlow = accent.lighten(),
        background = background,
        surface = surface,
        elevated = elevated,
        textPrimary = textPrimary,
        textMuted = textMuted,
        isLight = isLight,
    )
}

private fun Color.withContrastAgainst(background: Color): Color {
    fun contrast(color: Color): Float {
        val foregroundLuminance = color.relativeLuminance()
        val backgroundLuminance = background.relativeLuminance()
        return (maxOf(foregroundLuminance, backgroundLuminance) + 0.05f) /
            (minOf(foregroundLuminance, backgroundLuminance) + 0.05f)
    }

    var adjusted = this
    repeat(4) {
        if (contrast(adjusted) >= 3f) return adjusted
        adjusted = if (background.relativeLuminance() > 0.5f) adjusted.darken() else adjusted.lighten()
    }
    return adjusted
}

fun Color.darken(): Color = Color(red * 0.42f, green * 0.42f, blue * 0.42f)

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
    val luminance = relativeLuminance()
    val dark = Color.Black
    val light = Color.White
    val darkContrast = (luminance + 0.05f) / (dark.relativeLuminance() + 0.05f)
    val lightContrast = (light.relativeLuminance() + 0.05f) / (luminance + 0.05f)
    return if (darkContrast >= lightContrast) dark else light
}

private fun Color.relativeLuminance(): Float {
    fun linear(channel: Float): Float =
        if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * linear(red) + 0.7152f * linear(green) + 0.0722f * linear(blue)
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
            .background(palette.surface)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 24.dp),
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(palette.accent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.onAccent(), modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.size(8.dp))
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(0.64f).height(4.dp).clip(CircleShape).background(palette.accentGlow))
                }
            }
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.onAccent(), modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun PulsePlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Mint, onPrimary = Ink, background = Ink, onBackground = TextPrimary, surface = Surface, onSurface = TextPrimary, secondary = Color(0xFFA88BFA), onSurfaceVariant = TextMuted), content = content)
}
