@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.dawi.player.library.MediaEntry
import com.dawi.player.library.SmartCategory
import com.dawi.player.playback.PlaybackTuningRules
import com.dawi.player.playback.PlaybackTuningStore
import com.dawi.player.ui.theme.PulsePalette
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
                            contentDescription = entry.displayTitle(stringResource(R.string.untitled_media)),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Artwork(entry, Modifier.fillMaxSize(), accent = palette.accent)
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(entry.displayTitle(stringResource(R.string.untitled_media)), color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(entry.displayArtist(stringResource(R.string.unknown_artist)), color = palette.textMuted, fontSize = 12.sp, maxLines = 1)
                    Text(entry.displayAlbum(stringResource(R.string.unknown_album)), color = palette.textMuted, fontSize = 11.sp, maxLines = 1)
                }
                IconButton(onClick = { editing = !editing }) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit_tags_cover), tint = palette.accent)
                }
            }
            if (editing) {
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(customTitle, { customTitle = it }, label = { Text(stringResource(R.string.title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customArtist, { customArtist = it }, label = { Text(stringResource(R.string.artist)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customAlbum, { customAlbum = it }, label = { Text(stringResource(R.string.album)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = { coverPicker.launch("image/*") }) { Text(stringResource(if (selectedCover == null) R.string.choose_cover else R.string.cover_selected)) }
                    Spacer(Modifier.weight(1f))
                    Text(stringResource(R.string.use_for_album), color = palette.textMuted, fontSize = 12.sp)
                    Switch(checked = useAlbumCover, onCheckedChange = { useAlbumCover = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        selectedCover = null
                        editing = false
                        callbacks.onRestore()
                    }) { Text(stringResource(R.string.restore_original)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        selectedCover = null
                        editing = false
                    }) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        callbacks.onSaveTags(customTitle.trim(), customArtist.trim(), customAlbum.trim(), selectedCover, useAlbumCover)
                        selectedCover = null
                        editing = false
                    }) { Text(stringResource(R.string.save)) }
                }
            } else {
                ActionEntry(Icons.Rounded.PlaylistAdd, R.string.add_to_playlist, palette.accent, palette, callbacks.onAddToPlaylist)
                ActionEntry(Icons.Rounded.SkipNext, R.string.play_next, palette.accent, palette, callbacks.onPlayNext)
                ActionEntry(Icons.Rounded.Share, R.string.share_audio, palette.accent, palette, callbacks.onShare)
                ActionEntry(Icons.Rounded.Edit, R.string.edit_tags_cover, palette.accent, palette) { editing = true }
                ActionEntry(Icons.Rounded.Speed, R.string.speed_pitch, palette.accent, palette) { showSpeed = true }
                ActionEntry(Icons.Rounded.RingVolume, R.string.set_as_ringtone, palette.accent, palette) { showRingtone = true }
                ActionEntry(Icons.Rounded.Timer, R.string.sleep_timer, palette.accent, palette) { showTimer = true }
                ActionEntry(Icons.Rounded.Bedtime, R.string.power_saving_mode, palette.accent, palette, callbacks.onBedside)
                ActionEntry(Icons.Rounded.VisibilityOff, R.string.hide, palette.accent, palette, callbacks.onHide)
                ActionEntry(Icons.Rounded.MusicNote, R.string.go_to_artist, palette.accent, palette, callbacks.onArtist)
                ActionEntry(Icons.Rounded.Album, R.string.go_to_album, palette.accent, palette, callbacks.onAlbum)
                ActionEntry(Icons.Rounded.Tune, R.string.reclassify, palette.accent, palette) {
                    callbacks.onReclassify(
                        when (state.category) {
                            SmartCategory.MUSIC -> SmartCategory.QURAN
                            SmartCategory.QURAN -> SmartCategory.PODCAST
                            else -> SmartCategory.MUSIC
                        },
                    )
                }
                ActionEntry(Icons.Rounded.Delete, R.string.delete, Color(0xFFFF8B80), palette) { confirmDelete = true }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showSpeed) {
        SpeedPitchSheet(
            palette = palette,
            onDismiss = { showSpeed = false },
            onApply = callbacks.onSpeedPitch,
        )
    }
    if (showTimer) {
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text(stringResource(R.string.sleep_timer)) },
            text = { Text(stringResource(R.string.choose_when_playback_should_stop)) },
            confirmButton = {
                Row {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(onClick = { callbacks.onSleep(minutes); showTimer = false }) {
                            Text(ltrIsolate(stringResource(R.string.minutes_suffix, minutes)))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { callbacks.onSleep(null); showTimer = false }) {
                    Text(stringResource(if (state.sleepMinutes == null) R.string.cancel else R.string.turn_off))
                }
            },
        )
    }
    if (showRingtone) {
        AlertDialog(
            onDismissRequest = { showRingtone = false },
            title = { Text(stringResource(R.string.make_as_ringtone)) },
            text = { Text(stringResource(R.string.choose_where_android_should_use_this_audio)) },
            confirmButton = {
                Column {
                    listOf(
                        android.media.RingtoneManager.TYPE_RINGTONE to R.string.ringtone,
                        android.media.RingtoneManager.TYPE_NOTIFICATION to R.string.notification,
                        android.media.RingtoneManager.TYPE_ALARM to R.string.alarm,
                    ).forEach { (type, labelRes) ->
                        TextButton(onClick = { callbacks.onRingtone(type); showRingtone = false }) { Text(stringResource(labelRes)) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showRingtone = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_selected_audio)) },
            text = { Text(stringResource(R.string.dawi_will_ask_android_to_move_these_files_to_recently_deleted)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; callbacks.onDelete() }) { Text(stringResource(R.string.delete), color = Color(0xFFFF8B80)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ActionEntry(icon: androidx.compose.ui.graphics.vector.ImageVector, labelRes: Int, accent: Color, palette: PulsePalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(palette.surface, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        Text(stringResource(labelRes), color = if (labelRes == R.string.delete) accent else palette.textPrimary, modifier = Modifier.weight(1f).padding(start = 13.dp), fontSize = 14.sp)
    }
}

fun linkedSemitonesForSpeed(speed: Float): Float =
    PlaybackTuningRules.semitonesForRatio(speed)

@Composable
fun SpeedPitchSheet(
    palette: PulsePalette,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val tuning by PlaybackTuningStore.observe(context).collectAsState()
    val originalTuning = remember(context) { PlaybackTuningStore.read(context) }
    val speed = tuning.speed
    val pitch = PlaybackTuningRules.semitonesForRatio(tuning.pitch)
    val linked = tuning.linkPitchToSpeed
    val roundedPitch = pitch.roundToInt()
    val pitchText = stringResource(R.string.pitch_value_format, roundedPitch)
    fun preview(nextSpeed: Float, nextPitch: Float, nextLinked: Boolean) {
        PlaybackTuningStore.preview(context, PlaybackTuningRules.tuning(nextSpeed, nextPitch, nextLinked))
    }
    fun applyCurrent() {
        val current = PlaybackTuningStore.read(context)
        onApply(current.speed, PlaybackTuningRules.semitonesForRatio(current.pitch), current.linkPitchToSpeed)
    }
    ModalBottomSheet(
        onDismissRequest = {
            applyCurrent()
            onDismiss()
        },
        containerColor = palette.background,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.speed_pitch), color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(
                "${stringResource(R.string.speed)}: ${ltrIsolate(String.format(Locale.US, "%.2fx", speed))}",
                color = palette.textPrimary,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = speed,
                    onValueChange = { next ->
                        preview(PlaybackTuningRules.speed(next), pitch, linked)
                    },
                    onValueChangeFinished = ::applyCurrent,
                    valueRange = 0.25f..3f,
                )
            }
            Text("${stringResource(R.string.pitch)}: ${ltrIsolate(pitchText)}", color = palette.textPrimary)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = pitch,
                    onValueChange = { next ->
                        preview(speed, next.coerceIn(-12f, 12f), false)
                    },
                    onValueChangeFinished = ::applyCurrent,
                    valueRange = -12f..12f,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.link_pitch_to_speed), color = palette.textPrimary, modifier = Modifier.weight(1f))
                Switch(
                    checked = linked,
                    onCheckedChange = { enable ->
                        preview(speed, pitch, enable)
                        applyCurrent()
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
                                preview(preset, pitch, linked)
                                applyCurrent()
                            },
                            label = { Text(label, fontSize = 12.sp) },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                TextButton(onClick = { onApply(1f, 0f, false) }) { Text(stringResource(R.string.reset)) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    PlaybackTuningStore.update(context, originalTuning)
                    onDismiss()
                }) { Text(stringResource(R.string.cancel)) }
                TextButton(onClick = {
                    applyCurrent()
                    onDismiss()
                }) { Text(stringResource(R.string.apply)) }
            }
        }
    }
}
