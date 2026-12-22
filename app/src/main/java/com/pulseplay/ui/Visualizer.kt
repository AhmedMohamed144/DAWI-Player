package com.pulseplay.ui

import com.pulseplay.R

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VisualizerStyle(val title: String, val titleRes: Int) {
    GlowRing("Glow ring", R.string.visualizer_glow_ring),
    Radial("Radial", R.string.visualizer_radial),
    Spectrum("Spectrum", R.string.visualizer_spectrum),
    Wave("Wave", R.string.visualizer_wave),
}

@Composable
fun MusicVisualizer(
    playing: Boolean,
    visible: Boolean,
    phase: State<Float>,
    style: VisualizerStyle,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val glowRingStroke = remember(density) { with(density) { Stroke(14.dp.toPx(), cap = StrokeCap.Round) } }
    val ringStroke = remember(density) { with(density) { Stroke(8.dp.toPx(), cap = StrokeCap.Round) } }
    val ringHighlightStroke = remember(density) { with(density) { Stroke(2.4.dp.toPx(), cap = StrokeCap.Round) } }
    Canvas(modifier = modifier) {
        val phaseValue = phase.value
        val center = Offset(size.width / 2f, size.height / 2f)
        val alive = if (playing && visible) 1f else 0.16f
        val beat = absSin(phaseValue * 3.05f)
        val pulse = absSin(phaseValue * 0.53f)
        val energy = alive * (0.62f + 0.38f * beat * beat) * (0.82f + 0.18f * pulse)
        when (style) {
            VisualizerStyle.GlowRing -> {
                val radius = size.minDimension * (0.43f + 0.015f * energy * sin(phaseValue))
                drawCircle(
                    color = accent.copy(alpha = 0.16f * energy.coerceAtLeast(0.2f)),
                    radius = radius + 5.dp.toPx(),
                    center = center,
                    style = glowRingStroke,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = radius,
                    center = center,
                    style = ringStroke,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.96f),
                    radius = radius,
                    center = center,
                    style = ringHighlightStroke,
                )
            }
            VisualizerStyle.Radial -> {
                repeat(40) { index ->
                    val angle = (2 * PI * index / 40).toFloat()
                    val level = (0.28f + 0.72f * absSin(phaseValue * 2.2f + index * 0.51f)) * energy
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
                    val level = (0.14f + 0.86f * absSin(phaseValue * 2.3f + kotlin.math.abs(index - bars / 2) * 0.34f) *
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
                var previousX = 0f
                var previousY = center.y + sin(phaseValue * 2.3f) * size.height * 0.34f * energy
                val glowWidth = 12.dp.toPx()
                val waveWidth = 2.6.dp.toPx()
                for (index in 1..points) {
                    val x = size.width * index / points
                    val y = center.y + sin(index * 0.16f + phaseValue * 2.3f) * size.height * 0.34f * energy
                    drawLine(
                        accent.copy(alpha = 0.22f),
                        Offset(previousX, previousY),
                        Offset(x, y),
                        strokeWidth = glowWidth,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        accent.copy(alpha = 0.96f),
                        Offset(previousX, previousY),
                        Offset(x, y),
                        strokeWidth = waveWidth,
                        cap = StrokeCap.Round,
                    )
                    previousX = x
                    previousY = y
                }
            }
        }
    }
}

private fun absSin(value: Float): Float = (sin(value) + 1f) / 2f
