package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.data.StatsRepository
import com.pulseplay.ui.theme.PulsePalette

@Composable
fun StatsScreen(
    repository: StatsRepository,
    palette: PulsePalette,
    onBack: () -> Unit,
    onMemories: () -> Unit,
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
    val snapshot = remember(period) { repository.snapshot(now) }
    Column(Modifier.fillMaxSize().background(palette.background)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tx("Back"), tint = palette.textPrimary) }
            Text(tx("Stats & Memories"), color = palette.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(tx("Memories"), color = palette.accent, modifier = Modifier.clickable(onClick = onMemories).padding(8.dp))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("7d", "30d", "365d", "All").forEach { option ->
                Text(
                    option,
                    color = if (period == option) palette.onAccent() else palette.textPrimary,
                    modifier = Modifier.clip(CircleShape).background(if (period == option) palette.accent else palette.elevated)
                        .clickable { period = option }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${snapshot.totalListenedMs / 60000} ${tx("minutes")}", color = palette.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text("${snapshot.countedPlays} ${tx("track")}", color = palette.textMuted)
            Text(tx("Listening heatmap"), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val cellW = size.width / 24f
                val cellH = size.height / 7f
                val max = snapshot.heatmap.maxOfOrNull { it.count } ?: 1
                snapshot.heatmap.forEach { cell ->
                    val x = cell.hourOfDay * cellW
                    val y = (cell.dayOfWeek - 1).coerceIn(0, 6) * cellH
                    val alpha = (cell.count.toFloat() / max).coerceIn(0.12f, 1f)
                    drawRect(palette.accent.copy(alpha = alpha), Offset(x, y), Size(cellW - 2f, cellH - 2f))
                }
            }
            RowSection(tx("Top Songs"), snapshot.topSongs.map { it.label to it.count }, palette)
            RowSection(tx("Top Artists"), snapshot.topArtists.map { it.label to it.count }, palette)
            RowSection(tx("Top Albums"), snapshot.topAlbums.map { it.label to it.count }, palette)
            RowSection(tx("Most skipped"), snapshot.mostSkipped.map { it.label to it.count }, palette)
        }
    }
}

private typealias HeatCount = com.pulseplay.data.HeatCell

@Composable
private fun RowSection(title: String, rows: List<Pair<String, Int>>, palette: PulsePalette) {
    Column {
        Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        rows.take(10).forEach { (label, count) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(label, color = palette.textMuted, modifier = Modifier.weight(1f))
                Text(count.toString(), color = palette.textPrimary)
            }
        }
    }
}
