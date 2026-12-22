package com.pulseplay.ui

import androidx.compose.ui.res.stringResource
import com.pulseplay.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.playback.AudioFxController
import com.pulseplay.ui.theme.PulsePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioFxSheet(
    audioSessionId: Int,
    palette: PulsePalette,
    onDismiss: () -> Unit,
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val effects = remember(audioSessionId) {
        AudioFxController(audioSessionId) { errorMessage = it }
    }
    DisposableEffect(effects) {
        onDispose { effects.close() }
    }
    val values = remember { mutableStateListOf<Float>().apply { repeat(10) { add(0.5f) } } }
    var equalizerEnabled by remember { mutableStateOf(true) }
    var bassEnabled by remember { mutableStateOf(false) }
    var reverbEnabled by remember { mutableStateOf(false) }
    var virtualizerEnabled by remember { mutableStateOf(false) }
    var boost by remember { mutableFloatStateOf(0f) }
    var bassIntensity by remember { mutableFloatStateOf(65f) }
    var reverbIntensity by remember { mutableFloatStateOf(65f) }
    var virtualizerIntensity by remember { mutableFloatStateOf(50f) }
    var selectedPreset by remember { mutableStateOf("Normal") }
    val accent = palette.accent
    LaunchedEffect(effects, equalizerEnabled) {
        effects.setEnabled(equalizerEnabled)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.background) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 96.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.sound_studio), color = palette.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.shape_the_sound_on_this_device), color = palette.textMuted, fontSize = 13.sp)
                }
                Switch(
                    checked = equalizerEnabled,
                    onCheckedChange = {
                        equalizerEnabled = it
                        effects.setEnabled(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent(),
                        checkedTrackColor = accent,
                    ),
                    modifier = Modifier.graphicsLayer { scaleX = 0.86f; scaleY = 0.86f },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    stringResource(R.string.reset),
                    color = accent,
                    modifier = Modifier.clickable {
                        equalizerEnabled = true
                        bassEnabled = false
                        reverbEnabled = false
                        virtualizerEnabled = false
                        bassIntensity = 65f
                        reverbIntensity = 65f
                        virtualizerIntensity = 50f
                        boost = 0f
                        selectedPreset = "Normal"
                        repeat(values.size) { values[it] = 0.5f }
                        effects.setEnabled(true)
                        effects.setPreset("Normal")
                        effects.setBassBoost(false, 650)
                        effects.setReverb(false, 65)
                        effects.setVirtualizer(false, 500)
                        effects.setLoudnessBoost(0)
                    }.padding(8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(AudioFxController.presetNames + "Custom") { preset ->
                    PresetChip(
                        label = stringResource(presetLabelRes(preset)),
                        active = selectedPreset == preset,
                        palette = palette,
                        onClick = {
                            if (preset != "Custom") {
                                selectedPreset = preset
                                effects.setPreset(preset)
                                equalizerEnabled = true
                                repeat(values.size) { values[it] = 0.5f }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(188.dp).graphicsLayer { alpha = if (equalizerEnabled) 1f else 0.38f },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val labels = listOf("31 Hz", "63 Hz", "125 Hz", "250 Hz", "500 Hz", "1K Hz", "2K Hz", "4K Hz", "8K Hz", "16K Hz")
                    repeat(10) { band ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                effects.levelLabel(values[band]),
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                style = TextStyle(textDirection = TextDirection.Ltr),
                            )
                            VerticalBandSlider(
                                value = values[band],
                                enabled = equalizerEnabled,
                                accent = accent,
                                tertiary = palette.secondary,
                                onChange = { value ->
                                    values[band] = value
                                    val db = ((value - 0.5f) * 24).toInt()
                                    effects.setBandLevel(band, db)
                                    selectedPreset = "Custom"
                                },
                                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                            )
                            Text(
                                labels[band],
                                color = palette.textMuted,
                                fontSize = 8.sp,
                                maxLines = 1,
                                style = TextStyle(textDirection = TextDirection.Ltr),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            EffectToggle(
                label = stringResource(R.string.bass_boost),
                checked = bassEnabled,
                value = bassIntensity / 100f,
                palette = palette,
                onCheckedChange = { bassEnabled = it; effects.setBassBoost(it, (bassIntensity * 10).toInt()) },
                onIntensityChange = {
                    val next = it * 100f
                    bassIntensity = next
                    effects.setBassBoost(bassEnabled, (next * 10).toInt())
                    selectedPreset = "Custom"
                },
            )
            EffectToggle(
                label = stringResource(R.string.room_reverb),
                checked = reverbEnabled,
                value = reverbIntensity / 100f,
                palette = palette,
                onCheckedChange = { reverbEnabled = it; effects.setReverb(it, reverbIntensity.toInt()) },
                onIntensityChange = {
                    val next = it * 100f
                    reverbIntensity = next
                    effects.setReverb(reverbEnabled, next.toInt())
                    selectedPreset = "Custom"
                },
            )
            EffectToggle(
                label = stringResource(R.string.virtualizer),
                checked = virtualizerEnabled,
                value = virtualizerIntensity / 100f,
                palette = palette,
                onCheckedChange = { virtualizerEnabled = it; effects.setVirtualizer(it, (virtualizerIntensity * 10).toInt()) },
                onIntensityChange = {
                    val next = it * 100f
                    virtualizerIntensity = next
                    effects.setVirtualizer(virtualizerEnabled, (next * 10).toInt())
                    selectedPreset = "Custom"
                },
            )
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.volume_boost), color = palette.textPrimary, modifier = Modifier.weight(1f))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            ltrIsolate("${(100f + boost * 100f).toInt()}%"),
                            color = palette.textMuted,
                            style = TextStyle(textDirection = TextDirection.Ltr),
                        )
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    ThinSlider(
                        value = (boost / 2f).coerceIn(0f, 1f),
                        onValueChange = { fraction ->
                            boost = fraction * 2f
                            selectedPreset = "Custom"
                            effects.setLoudnessBoost((fraction * 2_000f).toInt())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        accent = palette.accent,
                        height = 28.dp,
                    )
                }
            }
            if (boost > 0.8f) {
                Text(
                    stringResource(R.string.high_volume_may_damage_hearing_use_carefully),
                    color = Color(0xFFFFB45E),
                    fontSize = 11.sp,
                )
            }
            if (errorMessage != null) {
                Text(errorMessage!!, color = Color(0xFFFF9D8F), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    active: Boolean,
    palette: PulsePalette,
    onClick: (() -> Unit)?,
) {
    val primary = palette.accent
    FilterChip(
        selected = active,
        onClick = onClick ?: {},
        label = { Text(label, maxLines = 1, fontSize = 13.sp) },
        enabled = onClick != null,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.elevated,
            labelColor = palette.textPrimary,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = onClick != null,
            selected = active,
            borderColor = Color.Transparent,
            selectedBorderColor = primary,
            borderWidth = 0.dp,
            selectedBorderWidth = 1.dp,
        ),
    )
}

@Composable
private fun EffectToggle(
    label: String,
    checked: Boolean,
    value: Float,
    palette: PulsePalette,
    onCheckedChange: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit,
    showSwitch: Boolean = true,
) {
    val percentLabel = "${(value * 100f).toInt()}%"
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = palette.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
            Text(
                ltrIsolate(percentLabel),
                color = palette.textMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                style = TextStyle(textDirection = TextDirection.Ltr),
                modifier = Modifier.width(56.dp),
            )
            if (showSwitch) {
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent(),
                        checkedTrackColor = palette.accent,
                    ),
                    modifier = Modifier.graphicsLayer { scaleX = 0.82f; scaleY = 0.82f },
                )
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            DimmedSlider(
                enabled = if (showSwitch) checked else true,
                value = value.coerceIn(0f, 1f),
                accent = palette.accent,
                onValueChange = onIntensityChange,
            )
        }
    }
}

@Composable
private fun DimmedSlider(
    enabled: Boolean,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Box(Modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.35f }) {
        ThinSlider(
            value = value,
            onValueChange = { if (enabled) onValueChange(it) },
            modifier = Modifier.fillMaxWidth(),
            accent = if (enabled) accent else accent.copy(alpha = 0.35f),
            height = 28.dp,
        )
        if (!enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false).consume()
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    },
            )
        }
    }
}

@Composable
private fun VerticalBandSlider(
    value: Float,
    enabled: Boolean,
    accent: Color,
    tertiary: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectVerticalDragGestures { change, _ ->
                val normalized = 1f - change.position.y / size.height
                onChange(normalized.coerceIn(0f, 1f))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val centerX = size.width / 2f
            val top = size.height * 0.08f
            val bottom = size.height * 0.92f
            val centerY = size.height / 2f
            val thumbY = top + (bottom - top) * (1f - value)
            drawLine(Color.White.copy(alpha = 0.11f), androidx.compose.ui.geometry.Offset(centerX, top), androidx.compose.ui.geometry.Offset(centerX, bottom), 3.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.24f), androidx.compose.ui.geometry.Offset(centerX - 7.dp.toPx(), centerY), androidx.compose.ui.geometry.Offset(centerX + 7.dp.toPx(), centerY), 1.dp.toPx())
            if (thumbY != centerY) {
                drawLine(
                    Brush.linearGradient(
                        colors = listOf(accent, tertiary),
                        start = androidx.compose.ui.geometry.Offset(centerX, centerY),
                        end = androidx.compose.ui.geometry.Offset(centerX, thumbY),
                    ),
                    androidx.compose.ui.geometry.Offset(centerX, centerY),
                    androidx.compose.ui.geometry.Offset(centerX, thumbY),
                    strokeWidth = 5.dp.toPx(),
                )
            }
            drawCircle(accent.copy(alpha = 0.28f), radius = 13.dp.toPx(), center = androidx.compose.ui.geometry.Offset(centerX, thumbY))
            drawCircle(accent, radius = 9.dp.toPx(), center = androidx.compose.ui.geometry.Offset(centerX, thumbY))
        }
    }
}

private fun presetLabelRes(name: String): Int = when (name) {
    "Normal" -> R.string.preset_normal
    "Classical" -> R.string.preset_classical
    "Dance" -> R.string.preset_dance
    "Flat" -> R.string.preset_flat
    "Folk" -> R.string.preset_folk
    "Heavy Metal" -> R.string.preset_heavy_metal
    "Hip-hop" -> R.string.preset_hip_hop
    "Jazz" -> R.string.preset_jazz
    "Pop" -> R.string.preset_pop
    "Rock" -> R.string.preset_rock
    "Quran / Clarity" -> R.string.preset_quran_clarity
    "Podcast" -> R.string.preset_podcast
    else -> R.string.preset_custom
}
