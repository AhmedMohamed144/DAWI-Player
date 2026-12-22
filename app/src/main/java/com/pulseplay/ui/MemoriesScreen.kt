@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.pulseplay.ui

import androidx.compose.ui.res.stringResource
import com.pulseplay.R

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.pulseplay.data.StatsSnapshot
import com.pulseplay.stats.MemoriesDemo
import com.pulseplay.ui.theme.PulsePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import java.io.FileOutputStream

@Composable
fun MemoriesScreen(
    snapshot: StatsSnapshot,
    unlockMonthly: Boolean,
    unlockAnnual: Boolean,
    palette: PulsePalette,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var annual by remember { mutableStateOf(false) }
    var demo by remember { mutableStateOf(false) }
    val unlocked = if (annual) unlockAnnual else unlockMonthly
    val data = if (demo) MemoriesDemo.build(144) else null
    val cards = listOf(
        R.string.total_minutes to (data?.totalMinutes ?: (snapshot.totalListenedMs / 60000)).toString(),
        R.string.top_song to (data?.topSong ?: snapshot.topSongs.firstOrNull()?.label.orEmpty()),
        R.string.top_artist to (data?.topArtist ?: snapshot.topArtists.firstOrNull()?.label.orEmpty()),
        R.string.top_album to (data?.topAlbum ?: snapshot.topAlbums.firstOrNull()?.label.orEmpty()),
        R.string.personality to (data?.personality ?: stringResource(R.string.night_owl)),
        R.string.late_night_track to (snapshot.topSongs.firstOrNull()?.label.orEmpty()),
        R.string.share_save to "DAWI",
    )
    val pagerState = rememberPagerState(pageCount = { cards.size })
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, held) {
        if (held) return@LaunchedEffect
        delay(5000)
        if (pagerState.currentPage < cards.lastIndex) pagerState.animateScrollToPage(pagerState.currentPage + 1)
        else pagerState.animateScrollToPage(0)
    }
    Column(Modifier.fillMaxSize().background(palette.background)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.textPrimary) }
            Text(stringResource(if (annual) R.string.annual else R.string.monthly), color = palette.textPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(stringResource(if (annual) R.string.monthly else R.string.annual), color = palette.accent, modifier = Modifier.padding(8.dp).combinedClickable(onClick = { annual = !annual }, onLongClick = {}))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(cards.size) { index ->
                Box(Modifier.weight(1f).padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp)).background(if (index <= pagerState.currentPage) palette.accent else palette.elevated).fillMaxWidth()) {}
            }
        }
        if (!unlocked && !demo) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.memories_locked), color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.keep_listening_to_unlock_this_recap), color = palette.textMuted)
                Text(stringResource(R.string.demo_preview), color = palette.accent, modifier = Modifier.padding(top = 18.dp).combinedClickable(onClick = { demo = true }, onLongClick = {}))
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth().combinedClickable(
                        onClick = {},
                        onLongClick = { held = true },
                    ),
                ) { page ->
                    val (title, value) = cards[page]
                    Box(
                        Modifier.fillMaxSize().padding(18.dp).clip(RoundedCornerShape(28.dp))
                            .background(Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.42f), palette.background, palette.secondary.copy(alpha = 0.25f))))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (demo) Text(stringResource(R.string.demo_badge), color = Color.White, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 5.dp))
                            Text(stringResource(title), color = palette.textMuted)
                            Text(value, color = palette.textPrimary, fontSize = 34.sp, fontWeight = FontWeight.Black)
                            if (title == R.string.share_save) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.share), color = palette.onAccent(), modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(palette.accent).padding(12.dp).combinedClickable(onClick = { sharePlaceholder(context, demo) }, onLongClick = {}))
                                    Text(stringResource(R.string.save), color = palette.textPrimary, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(palette.elevated).padding(12.dp).combinedClickable(onClick = { savePlaceholder(context, demo) }, onLongClick = {}))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sharePlaceholder(context: Context, demo: Boolean) {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, "pulseplay-memory-${if (demo) "demo" else "recap"}.png")
    val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(if (demo) android.graphics.Color.DKGRAY else android.graphics.Color.BLACK)
    val paint = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = 96f; textAlign = android.graphics.Paint.Align.CENTER }
    canvas.drawText("DAWI", 540f, 960f, paint)
    if (demo) canvas.drawText("DEMO", 540f, 1080f, paint)
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), context.getString(android.R.string.ok)))
}

private fun savePlaceholder(context: Context, demo: Boolean) {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, "pulseplay-memory-${if (demo) "demo" else "recap"}.png")
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        context.contentResolver.openOutputStream(uri)?.use { file.inputStream().use { input -> input.copyTo(it) } }
    } else {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/png").putExtra(Intent.EXTRA_TITLE, file.name)
        context.startActivity(intent)
    }
}
