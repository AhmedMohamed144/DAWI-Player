package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.pulseplay.ui.theme.PulsePalette

data class ChessCelebrationState(
    val rank: String,
    val palette: PulsePalette,
    val promotion: Boolean = true,
)

@Composable
fun ChessCelebrationScreen(state: ChessCelebrationState, onDismiss: () -> Unit) {
    val palette = state.palette
    var rotation by remember { mutableFloatStateOf(-12f) }
    Box(
        Modifier.fillMaxSize().background(palette.background).padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Celebration, contentDescription = null, tint = palette.accent, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                tx(if (state.promotion) "Rank advanced!" else "Your chess rank"),
                color = palette.textPrimary,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(tx(state.rank), color = palette.accent, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Canvas(
                Modifier.size(230.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            rotation = (rotation + drag.x * 0.7f).mod(360f)
                        }
                    }
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 14f * density
                    },
            ) {
                drawChessPiece(state.rank, palette.accent, palette.secondary)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                tx("Thank you for supporting DAWI and its developers."),
                color = palette.textMuted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(6.dp))
            Text(tx("Drag the chess piece to rotate it."), color = palette.textMuted, fontSize = 13.sp)
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
            ) { Text(tx("Continue")) }
        }
    }
}

private fun DrawScope.drawChessPiece(rank: String, primary: Color, secondary: Color) {
    val unit = size.minDimension / 100f
    val left = (size.width - 100f * unit) / 2f
    val top = (size.height - 100f * unit) / 2f
    fun point(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(left + x * unit, top + y * unit)
    val gold = Brush.linearGradient(listOf(primary, secondary), start = point(20f, 20f), end = point(80f, 90f))
    val outline = Color.White.copy(alpha = 0.34f)
    drawOval(Color.Black.copy(alpha = 0.26f), topLeft = point(16f, 85f), size = androidx.compose.ui.geometry.Size(68f * unit, 9f * unit))
    drawRoundRect(gold, topLeft = point(22f, 78f), size = androidx.compose.ui.geometry.Size(56f * unit, 8f * unit), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * unit))
    drawRoundRect(gold, topLeft = point(28f, 71f), size = androidx.compose.ui.geometry.Size(44f * unit, 8f * unit), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * unit))

    val body = Path()
    when (rank) {
        "Knight" -> {
            body.moveTo(point(34f, 71f).x, point(34f, 71f).y)
            listOf(40f to 57f, 32f to 48f, 37f to 39f, 49f to 34f, 48f to 26f, 57f to 32f, 69f to 31f, 65f to 40f, 72f to 48f, 63f to 56f, 68f to 71f).forEach { (x, y) -> body.lineTo(point(x, y).x, point(x, y).y) }
            body.close()
        }
        "Rook" -> {
            listOf(34f to 71f, 34f to 35f, 29f to 35f, 29f to 24f, 39f to 24f, 39f to 30f, 46f to 30f, 46f to 24f, 54f to 24f, 54f to 30f, 61f to 30f, 61f to 24f, 71f to 24f, 71f to 35f, 66f to 35f, 66f to 71f).forEachIndexed { index, (x, y) ->
                val p = point(x, y)
                if (index == 0) body.moveTo(p.x, p.y) else body.lineTo(p.x, p.y)
            }
            body.close()
        }
        else -> {
            listOf(40f to 71f, 45f to 59f, 39f to 48f, 46f to 40f, 44f to 32f, 50f to 24f, 56f to 32f, 54f to 40f, 61f to 48f, 55f to 59f, 60f to 71f).forEachIndexed { index, (x, y) ->
                val p = point(x, y)
                if (index == 0) body.moveTo(p.x, p.y) else body.lineTo(p.x, p.y)
            }
            body.close()
        }
    }
    drawPath(body, gold)

    when (rank) {
        "Pawn" -> drawCircle(gold, 10f * unit, point(50f, 22f))
        "Bishop" -> {
            drawCircle(gold, 6f * unit, point(50f, 28f))
            drawLine(outline, point(47f, 32f), point(54f, 39f), 2f * unit)
        }
        "Queen" -> listOf(35f, 50f, 65f).forEach { x ->
            drawCircle(gold, 4f * unit, point(x, 25f))
        }
        "King" -> {
            drawRoundRect(gold, topLeft = point(47f, 12f), size = androidx.compose.ui.geometry.Size(6f * unit, 19f * unit), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * unit))
            drawRoundRect(gold, topLeft = point(42f, 17f), size = androidx.compose.ui.geometry.Size(16f * unit, 6f * unit), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * unit))
        }
    }
    drawPath(body, outline, style = Stroke(width = 1.1f * unit))
}
