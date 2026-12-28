package com.dawi.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

class PcmEnergyProcessorTest {
    @Test
    fun pcmTapKeepsAudioBufferAndReportsNormalizedEnergy() {
        val processor = PcmEnergyProcessor()
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_16BIT))
        val buffer = ByteBuffer.allocateDirect(4_800 * 2).order(ByteOrder.LITTLE_ENDIAN)
        repeat(4_800) { index ->
            val sample = (sin(2.0 * Math.PI * 80.0 * index / 48_000.0) * 29_000).toInt().toShort()
            buffer.putShort(sample)
        }
        buffer.flip()

        processor.queueInput(buffer)
        assertSame(buffer, processor.output)
        val energy = PlaybackAudioEnergy.snapshot()
        assertTrue("Expected loud signal energy, got ${energy.overall}", energy.overall > 0.5f)
        assertTrue(energy.bass in 0f..1f)
        assertTrue(energy.mid in 0f..1f)
        assertTrue(energy.overall in 0f..1f)
    }

    @Test
    fun silenceIsNearZeroAndPauseSmoothingDecaysWithoutAJump() {
        val processor = PcmEnergyProcessor()
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_16BIT))
        val silence = ByteBuffer.allocateDirect(4_800 * 2).order(ByteOrder.LITTLE_ENDIAN)
        repeat(4_800) { silence.putShort(0) }
        silence.flip()
        processor.queueInput(silence)
        assertEquals(0f, PlaybackAudioEnergy.overall, 0.001f)

        val smoother = AudioEnergySmoother()
        val audible = smoother.update(AudioEnergySample(0.8f, 0.7f, 0.9f), playing = true)
        val decay = smoother.update(AudioEnergySample(), playing = false)
        assertTrue(audible.overall > decay.overall)
        assertTrue(decay.overall > 0f)
        var settled = decay
        repeat(60) { settled = smoother.update(AudioEnergySample(), playing = false) }
        assertTrue(settled.overall < 0.01f)
    }

    @Test
    fun perceptualEnergyMappingMakesQuietAudioVisibleAndClampsLoudInput() {
        val quiet = PcmEnergyMapping.fromRms(0.01f)
        val loud = PcmEnergyMapping.fromRms(0.5f)
        val silence = PcmEnergyMapping.fromRms(0f)

        assertTrue("Quiet signal should be visibly above zero, got $quiet", quiet > 0.1f)
        assertTrue("Loud signal should be strong, got $loud", loud > 0.9f)
        assertTrue(loud <= 1f)
        assertEquals(0f, silence, 0.001f)
        assertEquals(0f, PcmEnergyMapping.fromRms(0.001f), 0.001f)
    }
}
