package com.dawi.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dawi.player.ui.theme.Mint

@Composable
fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    accent: Color = Mint,
    height: Dp = 28.dp,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    var dragging by remember { mutableStateOf(false) }
    val start = valueRange.start
    val end = valueRange.endInclusive
    Canvas(
        modifier = modifier.fillMaxWidth().height(height)
            .pointerInput(valueRange) {
                detectTapGestures(onPress = {
                    dragging = true
                    val fraction = (it.x / size.width).coerceIn(0f, 1f)
                    onValueChange(start + (end - start) * fraction)
                    val released = tryAwaitRelease()
                    dragging = false
                    if (released) onValueChangeFinished?.invoke()
                })
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onValueChange(start + (end - start) * fraction)
                }
            },
    ) {
        val fraction = ((value - start) / (end - start)).coerceIn(0f, 1f)
        val cy = size.height / 2f
        val rail = 3.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, cy), Offset(size.width, cy), rail, StrokeCap.Round)
        drawLine(accent, Offset(0f, cy), Offset(size.width * fraction, cy), rail, StrokeCap.Round)
        drawCircle(accent.copy(alpha = 0.16f), radius = if (dragging) 12.dp.toPx() else 8.dp.toPx(), center = Offset(size.width * fraction, cy))
        drawCircle(accent, radius = if (dragging) 8.dp.toPx() else 6.dp.toPx(), center = Offset(size.width * fraction, cy))
    }
}
