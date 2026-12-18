package com.pulseplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

@Composable
fun PulsePlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseColors,
        content = content,
    )
}
