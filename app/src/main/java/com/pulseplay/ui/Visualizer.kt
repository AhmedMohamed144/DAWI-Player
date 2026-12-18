package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.graphics.Color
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
                        phase += ((frame - lastFrame) / 1_000_000_000f) * 2.2f
                    }
                    lastFrame = frame
                }
            }
        }
    }

    Canvas(
        modifier = modifier,
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val animated = if (playing && foreground > 0f) 1f else 0.12f
        when (style) {
            VisualizerStyle.GlowRing -> {
                val radius = size.minDimension * (0.46f + 0.025f * animated * sin(phase))
                drawCircle(
                    color = accent.copy(alpha = 0.3f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 11.dp.toPx()),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.85f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            VisualizerStyle.Radial -> {
                repeat(36) { index ->
                    val angle = (2 * PI * index / 36).toFloat()
                    val level = (0.35f + 0.65f * absSin(phase * 2 + index * 0.47f)) * animated
                    val inner = size.minDimension * 0.43f
                    val outer = inner + size.minDimension * 0.13f * level
                    drawLine(
                        accent.copy(alpha = 0.84f),
                        Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
                        Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer),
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
                    val level = (0.12f + 0.78f * absSin(phase * 2.1f + kotlin.math.abs(index - bars / 2) * 0.32f) *
                        (1f - mirroredIndex * 0.35f)) * animated
                    val barHeight = size.height * level
                    drawLine(
                        accent.copy(alpha = 0.88f),
                        Offset(index * (barWidth + gap) + barWidth / 2f, (size.height + barHeight) / 2f),
                        Offset(index * (barWidth + gap) + barWidth / 2f, (size.height - barHeight) / 2f),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
            VisualizerStyle.Wave -> {
                val points = 80
                val path = androidx.compose.ui.graphics.Path()
                repeat(points + 1) { index ->
                    val x = size.width * index / points
                    val y = center.y + sin(index * 0.15f + phase * 2.2f) * size.height * 0.32f * animated
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, accent.copy(alpha = 0.9f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

private fun absSin(value: Float): Float = (sin(value) + 1f) / 2f
