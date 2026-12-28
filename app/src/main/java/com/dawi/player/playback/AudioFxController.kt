package com.dawi.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer

class AudioFxController(
    audioSessionId: Int,
    private val onError: (String) -> Unit,
) : AutoCloseable {
    private val equalizer = createEffect("Equalizer") { Equalizer(0, audioSessionId) }
    private val bassBoost = createEffect("Bass boost") { BassBoost(0, audioSessionId) }
    private val reverb = createEffect("Reverb") { PresetReverb(0, audioSessionId) }
    private val virtualizer = createEffect("Virtualizer") { Virtualizer(0, audioSessionId) }
    private val loudnessEnhancer = createEffect("Volume boost") { LoudnessEnhancer(audioSessionId) }

    val bandCount: Int
        get() = equalizer?.numberOfBands?.toInt() ?: 0

    fun setEnabled(enabled: Boolean) = safely("Equalizer") {
        equalizer?.enabled = enabled
    }

    fun applyState(state: AudioFxState) {
        val normalized = state.normalized()
        setEnabled(normalized.equalizerEnabled)
        normalized.bandLevelsDb.forEachIndexed(::setBandLevel)
        setBassBoost(normalized.bassEnabled, normalized.bassStrength)
        setReverb(normalized.reverbEnabled, normalized.reverbStrength)
        setVirtualizer(normalized.virtualizerEnabled, normalized.virtualizerStrength)
        setLoudnessBoost((normalized.volumeBoostPercent - 100) * 10)
    }

    fun setBandLevel(displayBand: Int, levelDb: Int) = safely("Equalizer") {
        equalizer?.let { eq ->
            val bands = eq.numberOfBands.toInt()
            if (bands > 0) {
                val band = (displayBand.coerceIn(0, 9) * (bands - 1) / 9).toShort()
                val range = eq.bandLevelRange
                val level = (levelDb * 100).coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                eq.setBandLevel(band, level)
            }
        }
    }

    fun setPreset(preset: String) {
        val levels = presetLevelsDb(preset)
        if (levels.isEmpty()) return
        safely("Equalizer") {
            equalizer?.let { eq ->
                levels.forEachIndexed(::setBandLevel)
                eq.enabled = true
            }
        }
    }

    fun setBassBoost(enabled: Boolean, strength: Int) = safely("Bass boost") {
        bassBoost?.apply {
            setStrength(strength.coerceIn(0, 1000).toShort())
            this.enabled = enabled
        }
    }

    fun setReverb(enabled: Boolean, strength: Int = 650) = safely("Reverb") {
        reverb?.apply {
            preset = when (strength.coerceIn(0, 100)) {
                in 0..33 -> PresetReverb.PRESET_SMALLROOM
                in 34..66 -> PresetReverb.PRESET_MEDIUMROOM
                else -> PresetReverb.PRESET_LARGEHALL
            }
            this.enabled = enabled
        }
    }

    fun setVirtualizer(enabled: Boolean, strength: Int) = safely("Virtualizer") {
        virtualizer?.apply {
            setStrength(strength.coerceIn(0, 1000).toShort())
            this.enabled = enabled
        }
    }

    fun setLoudnessBoost(gainMb: Int) = safely("Volume boost") {
        loudnessEnhancer?.apply {
            setTargetGain(gainMb.coerceIn(0, 2_000))
            enabled = gainMb > 0
        }
    }

    override fun close() {
        listOfNotNull<android.media.audiofx.AudioEffect>(
            equalizer,
            bassBoost,
            reverb,
            virtualizer,
            loudnessEnhancer,
        ).forEach { effect -> safely("Audio effect release") { effect.release() } }
    }

    private inline fun safely(effectName: String, action: () -> Unit) {
        try {
            action()
        } catch (error: RuntimeException) {
            onError("$effectName is unavailable: ${error.message ?: "device effect error"}")
        }
    }

    private fun <T> createEffect(name: String, factory: () -> T): T? = try {
        factory()
    } catch (error: RuntimeException) {
        onError("$name is unavailable: ${error.message ?: "device effect error"}")
        null
    }

    fun levelLabel(displayValue: Float): String {
        val db = ((displayValue - 0.5f) * 24f).toInt()
        return "$db dB"
    }

    companion object {
        val presetNamesPlusCustom: List<String>
            get() = presetNames + "Custom"

        fun presetLevelsDb(preset: String): List<Int> {
            val curve = presets[preset] ?: return emptyList()
            return List(10) { band ->
                val position = band * (curve.lastIndex.toFloat() / 9f)
                val lower = position.toInt()
                val upper = minOf(lower + 1, curve.lastIndex)
                val fraction = position - lower
                ((curve[lower] * (1f - fraction) + curve[upper] * fraction) * 24f).toInt()
            }
        }

        val presetNames = listOf(
            "Normal", "Classical", "Dance", "Flat", "Folk",
            "Heavy Metal", "Hip-hop", "Jazz", "Pop", "Rock", "Quran / Clarity", "Podcast",
        )

        private val presets = mapOf(
            "Normal" to floatArrayOf(0f, 0f, 0f, 0f, 0f),
            "Classical" to floatArrayOf(0.2f, 0.1f, -0.1f, 0.2f, 0.35f),
            "Dance" to floatArrayOf(0.35f, 0.15f, 0f, 0.2f, 0.3f),
            "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f),
            "Folk" to floatArrayOf(0.15f, 0.05f, 0.1f, 0.1f, 0.05f),
            "Heavy Metal" to floatArrayOf(0.35f, 0.15f, -0.1f, 0.2f, 0.4f),
            "Hip-hop" to floatArrayOf(0.4f, 0.25f, 0f, 0.1f, 0.25f),
            "Jazz" to floatArrayOf(0.2f, 0.1f, -0.05f, 0.1f, 0.2f),
            "Pop" to floatArrayOf(-0.1f, 0.1f, 0.25f, 0.1f, -0.05f),
            "Rock" to floatArrayOf(0.3f, 0.15f, -0.05f, 0.15f, 0.3f),
            "Quran / Clarity" to floatArrayOf(-0.15f, -0.05f, 0.12f, 0.22f, 0.18f),
            "Podcast" to floatArrayOf(-0.12f, 0.08f, 0.22f, 0.2f, -0.08f),
        )
    }
}
