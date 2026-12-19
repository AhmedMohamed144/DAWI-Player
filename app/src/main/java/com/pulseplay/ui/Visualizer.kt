package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VisualizerStyle(val title: String) {
    GlowRing("Glow ring"),
    Radial("Radial"),
    Spectrum("Spectrum"),
    Wave("Wave"),
}

@Composable
fun MusicVisualizer(
    playing: Boolean,
    style: VisualizerStyle,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            foreground = when (event) {
                Lifecycle.Event.ON_RESUME -> 1f
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> 0f
                else -> foreground
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, foreground) {
        if (playing && foreground > 0f) {
            var lastFrame = 0L
            while (isActive) {
                androidx.compose.runtime.withFrameNanos { frame ->
                    if (lastFrame != 0L) {
                        phase += ((frame - lastFrame) / 1_000_000_000f) * 2.4f
                    }
                    lastFrame = frame
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val alive = if (playing && foreground > 0f) 1f else 0.16f
        val beat = absSin(phase * 3.05f)
        val pulse = absSin(phase * 0.53f)
        val energy = alive * (0.62f + 0.38f * beat * beat) * (0.82f + 0.18f * pulse)
        when (style) {
            VisualizerStyle.GlowRing -> {
                val radius = size.minDimension * (0.43f + 0.015f * energy * sin(phase))
                drawCircle(
                    color = accent.copy(alpha = 0.16f * energy.coerceAtLeast(0.2f)),
                    radius = radius + 5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.96f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            VisualizerStyle.Radial -> {
                repeat(40) { index ->
                    val angle = (2 * PI * index / 40).toFloat()
                    val level = (0.28f + 0.72f * absSin(phase * 2.2f + index * 0.51f)) * energy
                    val inner = size.minDimension * 0.43f
                    val outer = inner + size.minDimension * 0.14f * level
                    val start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
                    val end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
                    drawLine(
                        accent.copy(alpha = 0.22f),
                        start,
                        end,
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        accent.copy(alpha = 0.94f),
                        start,
                        end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            VisualizerStyle.Spectrum -> {
                val bars = 44
                val gap = 3.dp.toPx()
                val barWidth = (size.width - gap * (bars - 1)) / bars
                repeat(bars) { index ->
                    val mirroredIndex = kotlin.math.abs(index - (bars - 1) / 2f) / ((bars - 1) / 2f)
                    val level = (0.14f + 0.86f * absSin(phase * 2.3f + kotlin.math.abs(index - bars / 2) * 0.34f) *
                        (1f - mirroredIndex * 0.32f)) * energy
                    val barHeight = size.height * level.coerceIn(0.08f, 1f)
                    val x = index * (barWidth + gap) + barWidth / 2f
                    val top = (size.height - barHeight) / 2f
                    val bottom = (size.height + barHeight) / 2f
                    drawLine(
                        accent.copy(alpha = 0.2f),
                        Offset(x, bottom),
                        Offset(x, top),
                        strokeWidth = barWidth + 5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        accent.copy(alpha = 0.95f),
                        Offset(x, bottom),
                        Offset(x, top),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
            VisualizerStyle.Wave -> {
                val points = 80
                val path = Path()
                repeat(points + 1) { index ->
                    val x = size.width * index / points
                    val y = center.y + sin(index * 0.16f + phase * 2.3f) * size.height * 0.34f * energy
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path,
                    accent.copy(alpha = 0.22f),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path,
                    accent.copy(alpha = 0.96f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun absSin(value: Float): Float = (sin(value) + 1f) / 2f
