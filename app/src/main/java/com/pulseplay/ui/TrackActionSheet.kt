@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pulseplay.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.library.MediaEntry
import com.pulseplay.library.SmartCategory
import com.pulseplay.ui.theme.PulsePalette
import com.pulseplay.ui.theme.Surface
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ln
import kotlin.math.roundToInt

data class TrackActionState(
    val entry: MediaEntry,
    val palette: PulsePalette,
    val category: SmartCategory,
    val speed: Float,
    val pitch: Float,
    val sleepMinutes: Int?,
    val linkPitchToSpeed: Boolean = false,
)

data class TrackActionCallbacks(
    val onDismiss: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onPlayNext: () -> Unit,
    val onShare: () -> Unit,
    val onSaveTags: (String, String, String, Uri?, Boolean) -> Unit,
    val onRestore: () -> Unit,
    val onSpeedPitch: (Float, Float, Boolean) -> Unit,
    val onRingtone: (Int) -> Unit,
    val onSleep: (Int?) -> Unit,
    val onBedside: () -> Unit,
    val onHide: () -> Unit,
    val onArtist: () -> Unit,
    val onAlbum: () -> Unit,
    val onReclassify: (SmartCategory) -> Unit,
    val onDelete: () -> Unit,
)

@Composable
fun TrackActionSheet(state: TrackActionState, callbacks: TrackActionCallbacks) {
    val context = LocalContext.current
    val entry = state.entry
    val palette = state.palette
    var editing by remember(entry.mediaKey) { mutableStateOf(false) }
    var selectedCover by remember(entry.mediaKey) { mutableStateOf<Uri?>(null) }
    var showSpeed by remember(entry.mediaKey) { mutableStateOf(false) }
    var showTimer by remember(entry.mediaKey) { mutableStateOf(false) }
    var showRingtone by remember(entry.mediaKey) { mutableStateOf(false) }
    var confirmDelete by remember(entry.mediaKey) { mutableStateOf(false) }
    var customTitle by remember(entry.mediaKey, entry.title) { mutableStateOf(entry.title) }
    var customArtist by remember(entry.mediaKey, entry.artist) { mutableStateOf(entry.artist) }
    var customAlbum by remember(entry.mediaKey, entry.album) { mutableStateOf(entry.album) }
    var useAlbumCover by remember(entry.mediaKey) { mutableStateOf(false) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedCover = it }
    val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = selectedCover) {
        val uri = selectedCover
        value = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }

    ModalBottomSheet(onDismissRequest = callbacks.onDismiss, containerColor = palette.background) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 680.dp).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(82.dp).clip(RoundedCornerShape(18.dp))) {
                    val preview = previewBitmap
                    if (editing && preview != null) {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = entry.displayTitle(tx("Untitled media")),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Artwork(entry, Modifier.fillMaxSize(), accent = palette.accent)
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(entry.displayTitle(tx("Untitled media")), color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(entry.displayArtist(tx("Unknown artist")), color = TextMuted, fontSize = 12.sp, maxLines = 1)
                    Text(entry.displayAlbum(tx("Unknown album")), color = TextMuted, fontSize = 11.sp, maxLines = 1)
                }
                IconButton(onClick = { editing = !editing }) {
                    Icon(Icons.Rounded.Edit, contentDescription = tx("Edit tags & cover"), tint = palette.accent)
                }
            }
            if (editing) {
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(customTitle, { customTitle = it }, label = { Text(tx("Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customArtist, { customArtist = it }, label = { Text(tx("Artist")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customAlbum, { customAlbum = it }, label = { Text(tx("Album")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = { coverPicker.launch("image/*") }) { Text(tx(if (selectedCover == null) "Choose cover" else "Cover selected")) }
                    Spacer(Modifier.weight(1f))
                    Text(tx("Use for album"), color = TextMuted, fontSize = 12.sp)
                    Switch(checked = useAlbumCover, onCheckedChange = { useAlbumCover = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        selectedCover = null
                        editing = false
                        callbacks.onRestore()
                    }) { Text(tx("Restore original")) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        selectedCover = null
                        editing = false
                    }) { Text(tx("Cancel")) }
                    TextButton(onClick = {
                        callbacks.onSaveTags(customTitle.trim(), customArtist.trim(), customAlbum.trim(), selectedCover, useAlbumCover)
                        selectedCover = null
                        editing = false
                    }) { Text(tx("Save")) }
                }
            } else {
                ActionEntry(Icons.Rounded.PlaylistAdd, "Add to playlist", palette.accent, callbacks.onAddToPlaylist)
                ActionEntry(Icons.Rounded.SkipNext, "Play next", palette.accent, callbacks.onPlayNext)
                ActionEntry(Icons.Rounded.Share, "Share audio", palette.accent, callbacks.onShare)
                ActionEntry(Icons.Rounded.Edit, "Edit tags & cover", palette.accent) { editing = true }
                ActionEntry(Icons.Rounded.Speed, "Speed & Pitch", palette.accent) { showSpeed = true }
                ActionEntry(Icons.Rounded.RingVolume, "Make as ringtone", palette.accent) { showRingtone = true }
                ActionEntry(Icons.Rounded.Timer, "Sleep timer", palette.accent) { showTimer = true }
                ActionEntry(Icons.Rounded.Bedtime, "Power saving mode", palette.accent, callbacks.onBedside)
                ActionEntry(Icons.Rounded.VisibilityOff, "Hide", palette.accent, callbacks.onHide)
                ActionEntry(Icons.Rounded.MusicNote, "Go to Artist", palette.accent, callbacks.onArtist)
                ActionEntry(Icons.Rounded.Album, "Go to Album", palette.accent, callbacks.onAlbum)
                ActionEntry(Icons.Rounded.Tune, "Reclassify", palette.accent) {
                    callbacks.onReclassify(
                        when (state.category) {
                            SmartCategory.MUSIC -> SmartCategory.QURAN
                            SmartCategory.QURAN -> SmartCategory.PODCAST
                            else -> SmartCategory.MUSIC
                        },
                    )
                }
                ActionEntry(Icons.Rounded.Delete, "Delete", Color(0xFFFF8B80)) { confirmDelete = true }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showSpeed) {
        SpeedPitchSheet(
            initialSpeed = state.speed,
            initialPitch = state.pitch,
            initialLinked = state.linkPitchToSpeed,
            palette = palette,
            onDismiss = { showSpeed = false },
            onApply = callbacks.onSpeedPitch,
        )
    }
    if (showTimer) {
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text(tx("Sleep timer")) },
            text = { Text(tx("Choose when playback should stop.")) },
            confirmButton = {
                Row {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(onClick = { callbacks.onSleep(minutes); showTimer = false }) {
                            Text(ltrIsolate("${minutes}m"))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { callbacks.onSleep(null); showTimer = false }) {
                    Text(tx(if (state.sleepMinutes == null) "Cancel" else "Turn off"))
                }
            },
        )
    }
    if (showRingtone) {
        AlertDialog(
            onDismissRequest = { showRingtone = false },
            title = { Text(tx("Make as ringtone")) },
            text = { Text(tx("Choose where Android should use this audio.")) },
            confirmButton = {
                Column {
                    listOf(
                        android.media.RingtoneManager.TYPE_RINGTONE to "Ringtone",
                        android.media.RingtoneManager.TYPE_NOTIFICATION to "Notification",
                        android.media.RingtoneManager.TYPE_ALARM to "Alarm",
                    ).forEach { (type, label) ->
                        TextButton(onClick = { callbacks.onRingtone(type); showRingtone = false }) { Text(tx(label)) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showRingtone = false }) { Text(tx("Cancel")) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tx("Delete selected audio?")) },
            text = { Text(tx("DAWI will ask Android to move these files to Recently deleted.")) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; callbacks.onDelete() }) { Text(tx("Delete"), color = Color(0xFFFF8B80)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tx("Cancel")) } },
        )
    }
}

@Composable
private fun ActionEntry(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        Text(tx(label), color = if (label == "Delete") accent else TextPrimary, modifier = Modifier.weight(1f).padding(start = 13.dp), fontSize = 14.sp)
    }
}

fun linkedSemitonesForSpeed(speed: Float): Float =
    (12f * ln(speed.coerceIn(0.25f, 3f)) / ln(2f)).coerceIn(-12f, 12f)

@Composable
fun SpeedPitchSheet(
    initialSpeed: Float,
    initialPitch: Float,
    initialLinked: Boolean = false,
    palette: PulsePalette,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Boolean) -> Unit,
) {
    var speed by remember(initialSpeed) { mutableFloatStateOf(initialSpeed.coerceIn(0.25f, 3f)) }
    var pitch by remember(initialPitch) { mutableFloatStateOf(initialPitch.coerceIn(-12f, 12f)) }
    var linked by remember(initialLinked) { mutableStateOf(initialLinked) }
    val roundedPitch = pitch.roundToInt()
    val pitchText = if (roundedPitch > 0) "+$roundedPitch st" else "$roundedPitch st"
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.background) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tx("Speed & Pitch"), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(
                "${tx("Speed")}: ${ltrIsolate(String.format(Locale.US, "%.2fx", speed))}",
                color = TextPrimary,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = speed,
                    onValueChange = { next ->
                        speed = next.coerceIn(0.25f, 3f)
                        if (linked) pitch = linkedSemitonesForSpeed(speed)
                    },
                    valueRange = 0.25f..3f,
                )
            }
            Text("${tx("Pitch")}: ${ltrIsolate(pitchText)}", color = TextPrimary)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = pitch,
                    onValueChange = { next ->
                        pitch = next.coerceIn(-12f, 12f)
                        if (linked) linked = false
                    },
                    valueRange = -12f..12f,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tx("Link Pitch to Speed"), color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(
                    checked = linked,
                    onCheckedChange = { enable ->
                        linked = enable
                        if (enable) pitch = linkedSemitonesForSpeed(speed)
                    },
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "0.25x" to 0.25f,
                        "0.5x" to 0.5f,
                        "0.75x" to 0.75f,
                        "1.0x" to 1f,
                        "1.25x" to 1.25f,
                        "1.5x" to 1.5f,
                        "2.0x" to 2f,
                        "2.5x" to 2.5f,
                        "3.0x" to 3f,
                    ).forEach { (label, preset) ->
                        FilterChip(
                            selected = kotlin.math.abs(speed - preset) < 0.03f,
                            onClick = {
                                speed = preset
                                if (linked) pitch = linkedSemitonesForSpeed(preset)
                            },
                            label = { Text(label, fontSize = 12.sp) },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                TextButton(onClick = {
                    speed = 1f
                    pitch = 0f
                    linked = false
                    onApply(1f, 0f, false)
                }) { Text(tx("Reset")) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(tx("Cancel")) }
                TextButton(onClick = {
                    onApply(speed.coerceIn(0.25f, 3f), pitch.coerceIn(-12f, 12f), linked)
                    onDismiss()
                }) { Text(tx("Apply")) }
            }
        }
    }
}
