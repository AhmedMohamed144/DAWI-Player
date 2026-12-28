package com.dawi.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ExperimentalFoundationApi
import com.dawi.player.ui.theme.PulsePalette
import com.dawi.player.ui.theme.pulsePalette

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun DawiCompanionLogo(
    isPlaying: Boolean,
    palette: PulsePalette = pulsePalette(com.dawi.player.ui.theme.PulseTheme.DawiMidnight),
    modifier: Modifier = Modifier,
    onLongPress: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    var pulseId by remember { mutableIntStateOf(0) }
    var rippleProgress by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(pulseId) {
        if (pulseId > 0) {
            animate(0f, 1f, animationSpec = tween(560)) { value, _ ->
                rippleProgress = value
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { rippleProgress = 1f }
    }
    val transition = rememberInfiniteTransition(label = "DAWI companion")
    val motion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (isPlaying) 1500 else 4200)),
        label = "logo sequence",
    )
    val outerArcPath = remember { Path() }
    val innerArcPath = remember { Path() }
    Canvas(
        modifier = modifier.size(40.dp).combinedClickable(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pulseId++
            },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress()
            },
        ),
    ) {
        // Unified 108x108 emblem geometry matching ic_dawi_mark and launcher aliases
        val scale = size.minDimension / 108f
        val offsetX = (size.width - 108f * scale) / 2f
        val offsetY = (size.height - 108f * scale) / 2f
        fun px(v: Float) = offsetX + v * scale
        fun py(v: Float) = offsetY + v * scale
        val outerStroke = 7f * scale
        val innerStroke = 5.5f * scale
        val eased = motion * motion * (3f - 2f * motion)
        val pausedAlpha = if (isPlaying) 1f else 0.72f + 0.12f * eased
        val mint = palette.primary.copy(alpha = pausedAlpha)
        val lavender = palette.secondary.copy(alpha = pausedAlpha)
        if (rippleProgress < 1f) {
            drawCircle(
                color = mint,
                radius = size.minDimension * (0.22f + 0.72f * rippleProgress),
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(outerStroke * 0.6f),
                alpha = (1f - rippleProgress) * 0.8f,
            )
        }

        drawLine(
            mint,
            Offset(px(34f), py(22f)),
            Offset(px(34f), py(86f)),
            outerStroke,
            StrokeCap.Round,
            alpha = if (!isPlaying || eased > 0.82f) pausedAlpha else 0.2f,
        )
        outerArcPath.reset()
        outerArcPath.moveTo(px(46f), py(22f))
        outerArcPath.cubicTo(px(84f), py(22f), px(84f), py(86f), px(46f), py(86f))
        drawPath(
            path = outerArcPath,
            color = mint,
            style = Stroke(outerStroke, cap = StrokeCap.Round),
            alpha = if (!isPlaying || eased > 0.58f) pausedAlpha else 0.2f,
        )
        innerArcPath.reset()
        innerArcPath.moveTo(px(48f), py(38f))
        innerArcPath.cubicTo(px(69f), py(38f), px(69f), py(70f), px(48f), py(70f))
        drawPath(
            path = innerArcPath,
            color = lavender,
            style = Stroke(innerStroke, cap = StrokeCap.Round),
            alpha = if (!isPlaying || eased > 0.28f) pausedAlpha else 0.22f,
        )
        drawCircle(
            lavender,
            radius = 4.2f * scale,
            center = Offset(px(52f), py(54f)),
            alpha = if (!isPlaying || eased > 0.08f) pausedAlpha else 0.2f,
        )
    }
}
