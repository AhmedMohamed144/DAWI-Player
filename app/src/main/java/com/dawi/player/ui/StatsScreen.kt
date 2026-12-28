package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawi.player.data.StatsRepository
import com.dawi.player.data.StatsSnapshot
import com.dawi.player.ui.theme.PulsePalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatsScreen(
    repository: StatsRepository,
    palette: PulsePalette,
    onBack: () -> Unit,
    onMemories: () -> Unit,
    onDemoPreview: () -> Unit,
) {
    var period by remember { mutableStateOf("30d") }
    val now = remember(period) {
        val calendar = java.util.Calendar.getInstance()
        val suffix = when (period) {
            "7d" -> 7
            "30d" -> 30
            "365d" -> 365
            else -> 0
        }
        if (suffix == 0) 0 else {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -suffix)
            calendar.get(java.util.Calendar.YEAR) * 10000 +
                (calendar.get(java.util.Calendar.MONTH) + 1) * 100 +
                calendar.get(java.util.Calendar.DAY_OF_MONTH)
        }
    }
    var snapshot by remember(period) { mutableStateOf<StatsSnapshot?>(null) }
    var loadFailed by remember(period) { mutableStateOf(false) }
    LaunchedEffect(repository, now) {
        loadFailed = false
        try {
            snapshot = withContext(Dispatchers.IO) { repository.snapshot(now) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: android.database.sqlite.SQLiteException) {
            android.util.Log.e("DAWI_STATS", "Could not load listening statistics.", error)
            loadFailed = true
        } catch (error: IllegalStateException) {
            android.util.Log.e("DAWI_STATS", "Listening statistics are unavailable.", error)
            loadFailed = true
        }
    }
    Column(Modifier.fillMaxSize().background(palette.background)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.textPrimary) }
            Text(stringResource(R.string.stats_memories), color = palette.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        val loadedSnapshot = snapshot
        if (loadedSnapshot == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (loadFailed) {
                    Text(stringResource(R.string.fallback_storage_error), color = palette.textMuted)
                } else {
                    CircularProgressIndicator(color = palette.accent)
                }
            }
        } else {
        Row(
            Modifier.fillMaxWidth().background(palette.background)
                .horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("7d", "30d", "365d", "All").forEach { option ->
                Text(
                    stringResource(when (option) { "7d" -> R.string.period_7d; "30d" -> R.string.period_30d; "365d" -> R.string.period_365d; else -> R.string.all }),
                    color = if (period == option) palette.onAccent() else palette.textPrimary,
                    modifier = Modifier.clip(CircleShape).background(if (period == option) palette.accent else palette.elevated)
                        .clickable { period = option }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(palette.surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.listening_memories), color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.open_your_listening_story_or_preview_the_cards_now), color = palette.textMuted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onMemories,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent(),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(5.dp))
                        Text(stringResource(R.string.open_memories))
                    }
                    OutlinedButton(onClick = onDemoPreview, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.size(5.dp))
                        Text(stringResource(R.string.demo_preview), color = palette.accent)
                    }
                }
            }
            Text(stringResource(R.string.minutes_count_format, loadedSnapshot.totalListenedMs / 60000), color = palette.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text(trackCountLabel(loadedSnapshot.countedPlays), color = palette.textMuted)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.listening_heatmap), color = palette.textPrimary, fontWeight = FontWeight.Bold)
                val hasActivity = loadedSnapshot.heatmap.any { it.count > 0 }
                Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                    val cellW = size.width / 24f
                    val cellH = size.height / 7f
                    val max = loadedSnapshot.heatmap.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                    if (hasActivity) {
                        loadedSnapshot.heatmap.forEach { cell ->
                            val x = cell.hourOfDay * cellW
                            val y = (cell.dayOfWeek - 1).coerceIn(0, 6) * cellH
                            val alpha = (cell.count.toFloat() / max).coerceIn(0.12f, 1f)
                            drawRect(palette.accent.copy(alpha = alpha), Offset(x, y), Size(cellW - 2f, cellH - 2f))
                        }
                    } else {
                        for (day in 0 until 7) {
                            for (hour in 0 until 24) {
                                drawRect(
                                    color = palette.textMuted.copy(alpha = 0.22f),
                                    topLeft = Offset(hour * cellW, day * cellH),
                                    size = Size(cellW - 2f, cellH - 2f),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }
                    }
                }
                if (!hasActivity) Text(stringResource(R.string.keep_listening_to_fill_your_heatmap), color = palette.textMuted, fontSize = 12.sp)
            }
            RowSection(stringResource(R.string.top_songs), loadedSnapshot.topSongs.map { it.label to it.count }, palette)
            RowSection(stringResource(R.string.top_artists), loadedSnapshot.topArtists.map { it.label to it.count }, palette)
            RowSection(stringResource(R.string.top_albums), loadedSnapshot.topAlbums.map { it.label to it.count }, palette)
            RowSection(stringResource(R.string.most_skipped), loadedSnapshot.mostSkipped.map { it.label to it.count }, palette)
        }
        }
    }
}

@Composable
private fun RowSection(title: String, rows: List<Pair<String, Int>>, palette: PulsePalette) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.surface).padding(14.dp),
    ) {
        Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        if (rows.isEmpty()) {
            Text(stringResource(R.string.keep_listening_to_see_your_listening_insights), color = palette.textMuted, fontSize = 12.sp)
        } else {
            rows.take(10).forEach { (label, count) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(label, color = palette.textMuted, modifier = Modifier.weight(1f))
                    Text(count.toString(), color = palette.textPrimary)
                }
            }
        }
    }
}
