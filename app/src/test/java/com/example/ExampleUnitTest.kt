package com.example

import com.example.audio.DualDeckAudioEngine
import com.example.data.SavedScreenRepository
import com.example.model.MASTER_EQ_PRESETS
import com.example.model.buildSeededWaveformShape
import com.example.model.formatTimeMs
import com.example.viewmodel.MixerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {

    @Test
    fun formatTimeMs_formatsZeroAndStandardDurations() {
        assertEquals("00:00", formatTimeMs(0L))
        assertEquals("00:00", formatTimeMs(-500L))
        assertEquals("00:09", formatTimeMs(9_400L))
        assertEquals("03:47", formatTimeMs(227_000L))
    }

    @Test
    fun equalPowerCrossfade_maintainsConstantPowerAcrossSweep() {
        val (leftA, leftB) = DualDeckAudioEngine.computeEqualPowerGains(-1f)
        assertEquals(1f, leftA, 0.001f)
        assertEquals(0f, leftB, 0.001f)

        val (midA, midB) = DualDeckAudioEngine.computeEqualPowerGains(0f)
        val midPower = midA * midA + midB * midB
        assertEquals(1f, midPower, 0.002f)
        assertTrue(abs(midA - midB) < 0.001f)

        val (rightA, rightB) = DualDeckAudioEngine.computeEqualPowerGains(1f)
        assertEquals(0f, rightA, 0.001f)
        assertEquals(1f, rightB, 0.001f)
    }

    @Test
    fun wrappedTrackIndex_cyclesForwardAndBackwardSafely() {
        assertEquals(1, MixerViewModel.computeWrappedTrackIndex(0, 1, 3))
        assertEquals(0, MixerViewModel.computeWrappedTrackIndex(2, 1, 3))
        assertEquals(2, MixerViewModel.computeWrappedTrackIndex(0, -1, 3))
        assertEquals(0, MixerViewModel.computeWrappedTrackIndex(-1, 1, 3))
        assertEquals(2, MixerViewModel.computeWrappedTrackIndex(-1, -1, 3))
        assertEquals(-1, MixerViewModel.computeWrappedTrackIndex(0, 1, 0))
    }

    @Test
    fun masterEqPresets_haveFiveBoundedBands() {
        assertTrue(MASTER_EQ_PRESETS.isNotEmpty())
        MASTER_EQ_PRESETS.forEach { preset ->
            assertEquals(5, preset.bands.size)
            assertTrue(preset.bands.all { it in -1f..1f })
        }
    }

    @Test
    fun seededWaveform_isDeterministicAndNormalized() {
        val first = buildSeededWaveformShape("content://media/external/audio/media/42", 64)
        val second = buildSeededWaveformShape("content://media/external/audio/media/42", 64)
        assertEquals(64, first.size)
        assertEquals(first, second)
        assertTrue(first.all { it in 0.14f..0.96f })
    }

    @Test
    fun binaryNullByteCheck_distinguishesHtmlFromBinary() {
        assertFalse(SavedScreenRepository.containsBinaryNullByte("<!doctype html><html></html>".toByteArray()))
        assertTrue(SavedScreenRepository.containsBinaryNullByte(byteArrayOf(0x48, 0x00, 0x49)))
    }
}
