package com.dawi.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

data class AudioEnergySample(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val overall: Float = 0f,
)

object PlaybackAudioEnergy {
    @Volatile
    var bass: Float = 0f
        private set
    @Volatile
    var mid: Float = 0f
        private set
    @Volatile
    var overall: Float = 0f
        private set

    fun publish(bass: Float, mid: Float, overall: Float) {
        this.bass = bass.coerceIn(0f, 1f)
        this.mid = mid.coerceIn(0f, 1f)
        this.overall = overall.coerceIn(0f, 1f)
    }

    fun snapshot() = AudioEnergySample(bass, mid, overall)

    fun reset() = publish(0f, 0f, 0f)
}

class AudioEnergySmoother {
    private var current = AudioEnergySample()

    fun update(target: AudioEnergySample, playing: Boolean, frameSeconds: Float = 1f / 30f): AudioEnergySample {
        val targetBass = if (playing) target.bass else 0f
        val targetMid = if (playing) target.mid else 0f
        val targetOverall = if (playing) target.overall else 0f
        fun follow(value: Float, next: Float): Float {
            val timeConstant = if (next > value) 0.045f else 0.32f
            val amount = (1f - exp(-frameSeconds.coerceIn(0f, 0.1f) / timeConstant)).coerceIn(0f, 1f)
            return (value + (next - value) * amount).coerceIn(0f, 1f)
        }
        current = AudioEnergySample(
            bass = follow(current.bass, targetBass),
            mid = follow(current.mid, targetMid),
            overall = follow(current.overall, targetOverall),
        )
        return current
    }
}

internal object PcmEnergyMapping {
    private const val NOISE_GATE = 0.0015f
    private const val INPUT_GAIN = 3.2f
    private const val PERCEPTUAL_EXPONENT = 0.55f

    fun fromRms(rms: Float): Float {
        val safeRms = rms.coerceAtLeast(0f)
        if (safeRms <= NOISE_GATE) return 0f
        return ((safeRms - NOISE_GATE) * INPUT_GAIN)
            .coerceIn(0f, 1f)
            .pow(PERCEPTUAL_EXPONENT)
    }
}

class PcmEnergyProcessor : AudioProcessor {
    private var audioFormat = AudioProcessor.AudioFormat.NOT_SET
    private var enabled = false
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var ended = false
    private var bassFilter = FloatArray(0)
    private var midFilter = FloatArray(0)
    private var bassAlpha = 0f
    private var midAlpha = 0f

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        enabled = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!enabled) {
            audioFormat = AudioProcessor.AudioFormat.NOT_SET
            return audioFormat
        }
        audioFormat = inputAudioFormat
        bassFilter = FloatArray(inputAudioFormat.channelCount)
        midFilter = FloatArray(inputAudioFormat.channelCount)
        bassAlpha = lowPassCoefficient(180f, inputAudioFormat.sampleRate)
        midAlpha = lowPassCoefficient(2_800f, inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    override fun isActive(): Boolean = enabled

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!enabled || !inputBuffer.hasRemaining()) return
        val encoding = audioFormat.encoding
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val start = inputBuffer.position()
        val sampleCount = inputBuffer.remaining() / bytesPerSample
        var squareOverall = 0.0
        var squareBass = 0.0
        var squareMid = 0.0
        for (sampleIndex in 0 until sampleCount) {
            val offset = start + sampleIndex * bytesPerSample
            val sample = if (encoding == C.ENCODING_PCM_FLOAT) {
                inputBuffer.order(ByteOrder.LITTLE_ENDIAN).getFloat(offset).coerceIn(-1f, 1f)
            } else {
                inputBuffer.order(ByteOrder.LITTLE_ENDIAN).getShort(offset) / 32768f
            }
            val channel = sampleIndex % audioFormat.channelCount
            val bass = bassFilter[channel] + bassAlpha * (sample - bassFilter[channel])
            val midLowPass = midFilter[channel] + midAlpha * (sample - midFilter[channel])
            bassFilter[channel] = bass
            midFilter[channel] = midLowPass
            val mid = midLowPass - bass
            squareOverall += sample * sample
            squareBass += bass * bass
            squareMid += mid * mid
        }
        if (sampleCount > 0) {
            val denominator = sampleCount.toDouble()
            PlaybackAudioEnergy.publish(
                bass = PcmEnergyMapping.fromRms(sqrt(squareBass / denominator).toFloat()),
                mid = PcmEnergyMapping.fromRms(sqrt(squareMid / denominator).toFloat()),
                overall = PcmEnergyMapping.fromRms(sqrt(squareOverall / denominator).toFloat()),
            )
        }
        outputBuffer = inputBuffer
    }

    override fun queueEndOfStream() {
        ended = true
    }

    override fun getOutput(): ByteBuffer {
        val output = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return output
    }

    override fun isEnded(): Boolean = ended && !outputBuffer.hasRemaining()

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        ended = false
        bassFilter.fill(0f)
        midFilter.fill(0f)
        PlaybackAudioEnergy.reset()
    }

    override fun reset() {
        flush()
        audioFormat = AudioProcessor.AudioFormat.NOT_SET
        enabled = false
        bassFilter = FloatArray(0)
        midFilter = FloatArray(0)
    }

    private fun lowPassCoefficient(cutoffHz: Float, sampleRate: Int): Float =
        (1.0 - exp(-2.0 * PI * cutoffHz / sampleRate.coerceAtLeast(1))).toFloat()
}
