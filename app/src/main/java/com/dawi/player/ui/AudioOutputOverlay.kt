package com.dawi.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawi.player.R
import com.dawi.player.playback.AudioOutputEvent
import com.dawi.player.playback.AudioOutputKind
import com.dawi.player.playback.AudioOutputMonitor
import com.dawi.player.ui.theme.PulsePalette
import kotlinx.coroutines.delay

@Composable
fun AudioOutputOverlay(
    event: AudioOutputEvent?,
    palette: PulsePalette,
) {
    LaunchedEffect(event?.id) {
        val id = event?.id ?: return@LaunchedEffect
        delay(2_000L)
        AudioOutputMonitor.dismiss(id)
    }
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn() + slideInVertically { -it / 3 },
        exit = fadeOut() + slideOutVertically { -it / 3 },
    ) {
        val current = event ?: return@AnimatedVisibility
        val connected = current.connected
        val scale by animateFloatAsState(
            targetValue = if (connected) 1f else 0.84f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
            label = "audio route settle",
        )
        Row(
            Modifier
                .background(palette.surface.copy(alpha = 0.96f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutputGlyph(current.kind, connected, palette.accent, Modifier.size(36.dp).scale(scale))
            Text(
                stringResource(
                    when (current.kind) {
                        AudioOutputKind.BLUETOOTH -> if (connected) R.string.audio_route_bluetooth_connected else R.string.audio_route_bluetooth_disconnected
                        AudioOutputKind.WIRED -> if (connected) R.string.audio_route_wired_connected else R.string.audio_route_wired_disconnected
                    },
                ),
                color = palette.textPrimary,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun OutputGlyph(
    kind: AudioOutputKind,
    connected: Boolean,
    accent: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.14f
        if (kind == AudioOutputKind.BLUETOOTH) {
            val spread = size.width * if (connected) 0.22f else 0.34f
            drawCircle(accent.copy(alpha = if (connected) 0.28f else 0.10f), radius = radius * 2.2f, center = Offset(center.x - spread, center.y))
            drawCircle(accent, radius = radius, center = Offset(center.x - spread, center.y))
            drawCircle(accent.copy(alpha = if (connected) 0.28f else 0.10f), radius = radius * 2.2f, center = Offset(center.x + spread, center.y))
            drawCircle(accent, radius = radius, center = Offset(center.x + spread, center.y))
            drawLine(accent.copy(alpha = 0.7f), Offset(center.x - spread + radius, center.y), Offset(center.x + spread - radius, center.y), 2.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawArc(accent, 190f, 160f, false, topLeft = Offset(size.width * 0.23f, size.height * 0.15f), size = androidx.compose.ui.geometry.Size(size.width * 0.54f, size.height * 0.62f), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawRoundRect(accent, topLeft = Offset(size.width * 0.16f, size.height * 0.42f), size = androidx.compose.ui.geometry.Size(size.width * 0.16f, size.height * 0.30f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
            drawRoundRect(accent, topLeft = Offset(size.width * 0.68f, size.height * 0.42f), size = androidx.compose.ui.geometry.Size(size.width * 0.16f, size.height * 0.30f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
            drawLine(accent, Offset(center.x, size.height * 0.73f), Offset(center.x, size.height * 0.94f), 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
