package com.pulseplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.playback.AudioFxController
import com.pulseplay.ui.theme.Elevated
import com.pulseplay.ui.theme.Ink
import com.pulseplay.ui.theme.Mint
import com.pulseplay.ui.theme.TextMuted
import com.pulseplay.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioFxSheet(
    audioSessionId: Int,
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
    LaunchedEffect(effects, equalizerEnabled) {
        effects.setEnabled(equalizerEnabled)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF17201A)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(tx("Sound studio"), color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text(tx("Shape the sound on this device"), color = TextMuted, fontSize = 13.sp)
                }
                Switch(
                    checked = equalizerEnabled,
                    onCheckedChange = {
                        equalizerEnabled = it
                        effects.setEnabled(it)
                    },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    tx("Reset"),
                    color = Mint,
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
            Spacer(Modifier.height(17.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioFxController.presetNames) { preset ->
                    val active = selectedPreset == preset
                    Text(
                        tx(preset),
                        color = if (active) Ink else TextPrimary,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (active) Mint else Elevated)
                            .clickable {
                                selectedPreset = preset
                                effects.setPreset(preset)
                                equalizerEnabled = true
                                repeat(values.size) { values[it] = 0.5f }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        fontSize = 13.sp,
                    )
                }
                item {
                    val active = selectedPreset == "Custom"
                    Text(
                        tx("Custom"),
                        color = if (active) Ink else TextPrimary,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (active) Mint else Elevated)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        fontSize = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(170.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                val labels = listOf("31", "63", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
                repeat(10) { band ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${((values[band] - 0.5f) * 24).toInt()} dB", color = TextMuted, fontSize = 10.sp)
                        VerticalBandSlider(
                            value = values[band],
                            onChange = { value ->
                                values[band] = value
                                val db = ((value - 0.5f) * 24).toInt()
                                effects.setBandLevel(band, db)
                                selectedPreset = "Custom"
                            },
                            modifier = Modifier.weight(1f).width(23.dp).padding(vertical = 5.dp),
                        )
                        Text(labels[band], color = TextMuted, fontSize = 9.sp)
                    }
                }
            }
            Spacer(Modifier.height(19.dp))
            EffectToggle(tx("Bass boost"), bassEnabled, { bassEnabled = it; effects.setBassBoost(it, (bassIntensity * 10).toInt()) }, bassIntensity, {
                bassIntensity = it
                effects.setBassBoost(bassEnabled, (it * 10).toInt())
                selectedPreset = "Custom"
            })
            EffectToggle(tx("Room reverb"), reverbEnabled, { reverbEnabled = it; effects.setReverb(it, reverbIntensity.toInt()) }, reverbIntensity, {
                reverbIntensity = it
                effects.setReverb(reverbEnabled, it.toInt())
                selectedPreset = "Custom"
            })
            EffectToggle(tx("Virtualizer"), virtualizerEnabled, { virtualizerEnabled = it; effects.setVirtualizer(it, (virtualizerIntensity * 10).toInt()) }, virtualizerIntensity, {
                virtualizerIntensity = it
                effects.setVirtualizer(virtualizerEnabled, (it * 10).toInt())
                selectedPreset = "Custom"
            })
            Spacer(Modifier.height(10.dp))
            Text(tx("Volume boost"), color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThinSlider(
                    value = boost,
                    onValueChange = {
                        boost = it
                        selectedPreset = "Custom"
                        effects.setLoudnessBoost((it * 1_000).toInt())
                    },
                    modifier = Modifier.weight(1f),
                    accent = Mint,
                )
                Text("${(100f + boost * 100f).toInt()}%", color = TextMuted, fontSize = 11.sp)
            }
            if (boost > 0.5f) {
                Text(
                    "⚠ 150%+",
                    color = Color(0xFFFFB45E),
                    modifier = Modifier.clip(CircleShape).background(Color(0x33FFB45E)).padding(horizontal = 8.dp, vertical = 4.dp),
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
private fun EffectToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    intensity: Float = 0f,
    onIntensityChange: ((Float) -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = TextPrimary, fontSize = 14.sp)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (onIntensityChange != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThinSlider(
                    value = intensity / 100f,
                    onValueChange = { onIntensityChange(it * 100f) },
                    modifier = Modifier.weight(1f),
                    accent = Mint,
                    height = 24.dp,
                )
                Text("${intensity.toInt()}%", color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun VerticalBandSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectVerticalDragGestures { change, _ ->
                val normalized = 1f - change.position.y / size.height
                onChange(normalized.coerceIn(0f, 1f))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(125.dp)) {
            val centerX = size.width / 2f
            val top = size.height * 0.08f
            val bottom = size.height * 0.92f
            drawLine(Color.White.copy(alpha = 0.11f), androidx.compose.ui.geometry.Offset(centerX, top), androidx.compose.ui.geometry.Offset(centerX, bottom), 3.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.18f), androidx.compose.ui.geometry.Offset(centerX - 7.dp.toPx(), size.height / 2f), androidx.compose.ui.geometry.Offset(centerX + 7.dp.toPx(), size.height / 2f), 1.dp.toPx())
            drawCircle(Mint, radius = 6.dp.toPx(), center = androidx.compose.ui.geometry.Offset(centerX, top + (bottom - top) * (1f - value)))
        }
    }
}
