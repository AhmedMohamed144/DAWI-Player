package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ExperimentalFoundationApi

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun DawiCompanionLogo(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onLongPress: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    var pulseId by remember { mutableIntStateOf(0) }
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(pulseId) {
        if (pulseId > 0) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(560))
        }
    }
    val transition = rememberInfiniteTransition(label = "DAWI companion")
    val motion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (isPlaying) 1500 else 4200)),
        label = "logo sequence",
    )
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
        val sx = size.width * 0.84f / 100f
        val sy = size.height * 0.84f / 100f
        val insetX = size.width * 0.08f
        val insetY = size.height * 0.08f
        val stroke = size.minDimension * 0.105f
        val eased = motion * motion * (3f - 2f * motion)
        val pausedAlpha = if (isPlaying) 1f else 0.72f + 0.12f * eased
        val mint = Color(0xFF2FF5A8).copy(alpha = pausedAlpha)
        val lavender = Color(0xFFA88BFA).copy(alpha = pausedAlpha)
        if (ripple.value < 1f) {
            drawCircle(
                color = mint,
                radius = size.minDimension * (0.22f + 0.72f * ripple.value),
                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f),
                style = Stroke(stroke * 0.55f),
                alpha = (1f - ripple.value) * 0.8f,
            )
        }

        drawLine(
            mint,
            androidx.compose.ui.geometry.Offset(24f * sx + insetX, 10f * sy + insetY),
            androidx.compose.ui.geometry.Offset(24f * sx + insetX, 90f * sy + insetY),
            stroke,
            StrokeCap.Round,
            alpha = if (!isPlaying || eased > 0.82f) pausedAlpha else 0.2f,
        )
        drawArc(
            color = mint,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(34f * sx + insetX, 10f * sy + insetY),
            size = androidx.compose.ui.geometry.Size(64f * sx, 80f * sy),
            style = Stroke(stroke, cap = StrokeCap.Round),
            alpha = if (!isPlaying || eased > 0.58f) pausedAlpha else 0.2f,
        )
        drawArc(
            color = lavender,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(38f * sx + insetX, 29f * sy + insetY),
            size = androidx.compose.ui.geometry.Size(37f * sx, 42f * sy),
            style = Stroke(stroke, cap = StrokeCap.Round),
            alpha = if (!isPlaying || eased > 0.28f) pausedAlpha else 0.22f,
        )
        drawCircle(
            lavender,
            radius = stroke * 0.72f,
            center = androidx.compose.ui.geometry.Offset(52f * sx + insetX, 50f * sy + insetY),
            alpha = if (!isPlaying || eased > 0.08f) pausedAlpha else 0.2f,
        )
    }
}
