package com.dawi.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawi.player.R
import com.dawi.player.ui.theme.PulsePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import java.util.Locale

private val chessRanks = listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King")

object ChessModelAssets {
    val rankOrder = listOf("Pawn", "Bishop", "Knight", "Rook", "Queen", "King")

    fun assetName(rank: String, darkTheme: Boolean, manualLightOverride: Boolean? = null): String {
        val stone = stoneAsset(darkTheme, manualLightOverride)
        val fileRank = rank.lowercase(Locale.ROOT)
        return "models/${fileRank}_${stone}.glb"
    }

    internal fun stoneAsset(darkTheme: Boolean, manualLightOverride: Boolean? = null): String =
        when (manualLightOverride) {
            true -> "light"
            false -> "dark"
            null -> if (darkTheme) "light" else "dark"
        }
}
private val chessInk = Color(0xFF160D33)
private val chessMint = Color(0xFF2FF7B5)
private val chessViolet = Color(0xFFA78BFA)
private val chessWhite = Color.White

data class ChessCelebrationState(
    val rank: String,
    val palette: PulsePalette,
    val promotion: Boolean = true,
)

private fun rankLabelKey(rank: String): Int = when (rank) {
    "Pawn" -> R.string.chess_rank_pawn
    "Bishop" -> R.string.chess_rank_bishop
    "Knight" -> R.string.chess_rank_knight
    "Rook" -> R.string.chess_rank_rook
    "Queen" -> R.string.chess_rank_queen
    else -> R.string.chess_rank_king
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChessCelebrationScreen(state: ChessCelebrationState, onDismiss: () -> Unit) {
    val palette = state.palette
    var displayedRank by remember(state.rank) { mutableStateOf(state.rank) }
    var manualStone by remember { mutableStateOf<Boolean?>(null) }
    val assetName = ChessModelAssets.assetName(displayedRank, darkTheme = true, manualLightOverride = manualStone)
    var modelError by remember(assetName) { mutableStateOf<String?>(null) }
    var modelReady by remember(assetName) { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(palette.background).padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Celebration, contentDescription = null, tint = palette.accent, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(if (state.promotion) R.string.chess_rank_advanced else R.string.chess_your_rank),
                color = palette.textPrimary,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(rankLabelKey(displayedRank)), color = palette.accent, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                chessRanks.forEach { rank ->
                    val selected = displayedRank == rank
                    Text(
                        stringResource(rankLabelKey(rank)),
                        color = if (selected) palette.onAccent() else palette.textPrimary,
                        maxLines = 1,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (selected) palette.accent else palette.surface)
                            .clickable { displayedRank = rank }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to R.string.chess_stone_sand, false to R.string.chess_stone_basalt).forEach { (light, label) ->
                    Text(
                        stringResource(label),
                        color = if (manualStone == light) palette.onAccent() else palette.textPrimary,
                        maxLines = 1,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (manualStone == light) palette.accent else palette.surface)
                            .clickable { manualStone = light }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val glowTransition = rememberInfiniteTransition(label = "chess showcase glow")
            val glow by glowTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "chess border breathing",
            )
            val showcaseShape = RoundedCornerShape(26.dp)
            val borderBrush = Brush.sweepGradient(
                listOf(
                    chessMint.copy(alpha = 0.30f + 0.55f * glow),
                    chessViolet.copy(alpha = 0.30f + 0.55f * (1f - glow)),
                    chessMint.copy(alpha = 0.30f + 0.55f * glow),
                ),
            )
            Box(
                Modifier.fillMaxWidth().height(280.dp)
                    .clip(showcaseShape)
                    .background(chessInk)
                    .border(1.8.dp, borderBrush, showcaseShape),
                contentAlignment = Alignment.Center,
            ) {
                FilamentChessView(
                    assetName = assetName,
                    modifier = Modifier.fillMaxSize(),
                    backgroundColor = chessInk,
                    onReady = { modelReady = true },
                    onError = { modelError = it },
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.20f),
                                palette.secondary.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = Offset.Unspecified,
                            radius = 420f,
                        ),
                    ),
                )
                if (!modelReady && modelError == null) {
                    Text(stringResource(R.string.chess_loading_model), color = chessWhite.copy(alpha = 0.7f), fontSize = 13.sp)
                }
                modelError?.let {
                    Text(it, color = chessWhite.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.chess_milestone),
                color = palette.textMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(5.dp))
            Text(stringResource(R.string.chess_drag_hint), color = palette.textMuted, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
            ) { Text(stringResource(R.string.chess_continue)) }
        }
    }
}

private data class MeshFace(val path: Path, val depth: Float, val fill: Color)

private fun DrawScope.drawChessPiece(rank: String, rotation: Float) {
    val scale = size.minDimension / 100f
    val centerX = size.width / 2f
    val baseY = size.height * 0.84f
    val height = 68f
    val slices = 40
    val rings = 34
    val faces = ArrayList<MeshFace>(slices * rings)
    drawOval(
        chessInk.copy(alpha = 0.62f),
        topLeft = androidx.compose.ui.geometry.Offset(centerX - 29f * scale, baseY - 1f * scale),
        size = androidx.compose.ui.geometry.Size(58f * scale, 8f * scale),
    )
    for (ring in 0 until rings) {
        val lowerY = ring.toFloat() / rings
        val upperY = (ring + 1f) / rings
        val lowerRadius = pieceRadius(rank, lowerY)
        val upperRadius = pieceRadius(rank, upperY)
        for (slice in 0 until slices) {
            val angleA = rotation + 2f * PI.toFloat() * slice / slices
            val angleB = rotation + 2f * PI.toFloat() * (slice + 1) / slices
            val a = meshPoint(centerX, baseY, scale, height, lowerRadius, lowerY, angleA, rank)
            val b = meshPoint(centerX, baseY, scale, height, lowerRadius, lowerY, angleB, rank)
            val c = meshPoint(centerX, baseY, scale, height, upperRadius, upperY, angleB, rank)
            val d = meshPoint(centerX, baseY, scale, height, upperRadius, upperY, angleA, rank)
            val face = Path().apply {
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(c.x, c.y)
                lineTo(d.x, d.y)
                close()
            }
            val centerAngle = (angleA + angleB) * 0.5f
            val light = max(0f, cos(centerAngle - 2.45f))
            val diffuse = (0.25f + 0.64f * light).coerceIn(0f, 1f)
            val specular = max(0f, cos(centerAngle - 2.15f)).pow(20f) * 0.64f
            val shaded = blend(chessInk, chessViolet, diffuse)
            val lit = blend(shaded, chessMint, specular)
            faces += MeshFace(face, (a.z + b.z + c.z + d.z) / 4f, lit)
        }
    }
    faces.sortBy(MeshFace::depth)
    faces.forEach { drawPath(it.path, it.fill) }

    val crownTop = androidx.compose.ui.geometry.Offset(centerX, baseY - height * scale)
    when (rank) {
        "Bishop" -> drawLine(
            chessWhite.copy(alpha = 0.72f),
            androidx.compose.ui.geometry.Offset(crownTop.x - 3f * scale, crownTop.y + 13f * scale),
            androidx.compose.ui.geometry.Offset(crownTop.x + 4f * scale, crownTop.y + 4f * scale),
            1.3f * scale,
        )
        "Queen" -> listOf(-0.25f, 0f, 0.25f).forEach { offset ->
            val point = androidx.compose.ui.geometry.Offset(centerX + offset * 31f * scale, baseY - height * 0.94f * scale)
            drawCircle(chessMint, 2.6f * scale, point)
        }
        "King" -> {
            drawCircle(chessMint, 3.2f * scale, androidx.compose.ui.geometry.Offset(centerX, baseY - height * 0.99f * scale))
            drawLine(
                chessMint.copy(alpha = 0.9f),
                androidx.compose.ui.geometry.Offset(centerX, baseY - height * 0.98f * scale),
                androidx.compose.ui.geometry.Offset(centerX, baseY - height * 0.86f * scale),
                2f * scale,
            )
        }
        "Knight" -> {
            val eye = meshPoint(centerX, baseY, scale, height, 17f, 0.84f, rotation + PI.toFloat() / 2f, rank)
            drawCircle(chessWhite.copy(alpha = 0.9f), 1.5f * scale, androidx.compose.ui.geometry.Offset(eye.x, eye.y))
        }
    }
}

private data class ProjectedPoint(val x: Float, val y: Float, val z: Float)

private fun meshPoint(
    centerX: Float,
    baseY: Float,
    scale: Float,
    height: Float,
    radius: Float,
    y: Float,
    angle: Float,
    rank: String,
): ProjectedPoint {
    var adjustedRadius = radius
    if (rank == "Queen" && y in 0.86f..0.94f) {
        val crownAngle = (angle * 8f / (2f * PI.toFloat())).let { it - kotlin.math.floor(it) }
        if (crownAngle < 0.2f) adjustedRadius += 3f * (1f - (crownAngle / 0.2f))
    }
    if (rank == "Rook" && y > 0.85f) {
        val notch = kotlin.math.floor((angle / (2f * PI.toFloat()) + 0.5f) * 8f) % 2f
        adjustedRadius += if (notch == 0f) 2.2f else -1f
    }
    if (rank == "Knight" && y > 0.73f) {
        val forward = max(0f, sin(angle))
        adjustedRadius += forward * (y - 0.73f) * 28f
    }
    val x = adjustedRadius * cos(angle)
    val z = adjustedRadius * sin(angle)
    return ProjectedPoint(
        x = centerX + (x * 0.82f + z * 0.3f) * scale,
        y = baseY - y * height * scale - z * 0.2f * scale,
        z = z,
    )
}

private fun pieceRadius(rank: String, y: Float): Float {
    val profile = when (rank) {
        "Pawn" -> listOf(0f to 25f, 0.08f to 30f, 0.15f to 20f, 0.48f to 13f, 0.58f to 20f, 0.69f to 15f, 0.78f to 9f, 0.84f to 13f, 0.92f to 17f, 0.98f to 10f, 1f to 0f)
        "Bishop" -> listOf(0f to 25f, 0.08f to 30f, 0.15f to 19f, 0.5f to 12f, 0.7f to 17f, 0.8f to 11f, 0.86f to 15f, 0.96f to 8f, 1f to 0f)
        "Knight" -> listOf(0f to 25f, 0.08f to 30f, 0.15f to 20f, 0.42f to 14f, 0.58f to 20f, 0.7f to 13f, 0.82f to 16f, 0.92f to 18f, 1f to 3f)
        "Rook" -> listOf(0f to 27f, 0.08f to 31f, 0.16f to 24f, 0.22f to 18f, 0.78f to 18f, 0.84f to 29f, 0.94f to 29f, 1f to 25f)
        "Queen" -> listOf(0f to 25f, 0.08f to 30f, 0.15f to 19f, 0.48f to 12f, 0.62f to 22f, 0.76f to 14f, 0.86f to 22f, 0.92f to 15f, 0.98f to 7f, 1f to 0f)
        else -> listOf(0f to 25f, 0.08f to 30f, 0.15f to 19f, 0.48f to 12f, 0.62f to 22f, 0.76f to 14f, 0.84f to 20f, 0.92f to 15f, 0.97f to 8f, 1f to 0f)
    }
    val upperIndex = profile.indexOfFirst { it.first >= y }.coerceAtLeast(1)
    val (lowerY, lowerRadius) = profile[upperIndex - 1]
    val (upperY, upperRadius) = profile[upperIndex]
    val progress = ((y - lowerY) / (upperY - lowerY)).coerceIn(0f, 1f)
    return lowerRadius + (upperRadius - lowerRadius) * progress
}

private fun blend(start: Color, end: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t,
    )
}
