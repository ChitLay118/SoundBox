package com.example

import com.example.audio.DualDeckAudioEngine
import com.example.data.RemoteAppUpdate
import com.example.data.RemoteConfigRepository
import com.example.data.SavedScreenRepository
import com.example.data.TrackDownloader
import com.example.model.MASTER_EQ_PRESETS
import com.example.model.buildSeededWaveformShape
import com.example.model.formatFileSize
import com.example.model.formatTimeMs
import com.example.ui.components.ScreenZoomMath
import com.example.update.UpdateDownloadService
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

    @Test
    fun screenZoomMath_mapsExtremeRangeFromMinus500ToPlus1000() {
        assertEquals(0.05f, ScreenZoomMath.zoomPercentToScale(-500), 0.0001f)
        assertEquals(1.0f, ScreenZoomMath.zoomPercentToScale(100), 0.0001f)
        assertEquals(10.0f, ScreenZoomMath.zoomPercentToScale(1000), 0.0001f)

        assertEquals(5, ScreenZoomMath.zoomPercentToInitialScale(-500))
        assertEquals(100, ScreenZoomMath.zoomPercentToInitialScale(100))
        assertEquals(1000, ScreenZoomMath.zoomPercentToInitialScale(1000))

        assertEquals(0f, ScreenZoomMath.zoomPercentToSlider(-500), 0.001f)
        assertEquals(0.4f, ScreenZoomMath.zoomPercentToSlider(100), 0.001f)
        assertEquals(1.0f, ScreenZoomMath.zoomPercentToSlider(1000), 0.001f)

        assertEquals(-500, ScreenZoomMath.sliderToZoomPercent(0f))
        assertEquals(100, ScreenZoomMath.sliderToZoomPercent(0.4f))
        assertEquals(1000, ScreenZoomMath.sliderToZoomPercent(1.0f))

        assertEquals("-500%", ScreenZoomMath.formatZoomPercent(-500))
        assertEquals("100%", ScreenZoomMath.formatZoomPercent(100))
        assertEquals("+1000%", ScreenZoomMath.formatZoomPercent(1000))
    }

    @Test
    fun trackDownloaderHelpers_sanitizeFilenamesAndValidateSizes() {
        assertEquals("song.mp3", TrackDownloader.sanitizeFilename("../../evil/song.mp3", 1L, "mp3"))
        assertEquals("track_42.flac", TrackDownloader.sanitizeFilename("...", 42L, "flac"))
        assertEquals("track_title.mp3", TrackDownloader.sanitizeFilename("track_title", 5L, "mp3"))

        assertFalse(TrackDownloader.isAcceptableSize(0L, 1000L))
        assertFalse(TrackDownloader.isAcceptableSize(500L, 1000L))
        assertTrue(TrackDownloader.isAcceptableSize(950L, 1000L))
        assertTrue(TrackDownloader.isAcceptableSize(1024L, 0L))

        assertEquals("149 KB", formatFileSize(152_474L))
        assertEquals("4.5 MB", formatFileSize((4.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun remoteControlHelpers_sanitizeUrlsAndFormatApkFilenames() {
        assertEquals(
            "https://github.com/org/repo/releases/download/v2/app.apk",
            RemoteConfigRepository.sanitizeUrl("[apk](https://github.com/org/repo/releases/download/v2/app.apk)")
        )
        assertEquals("https://t.me/waiyanfelix", RemoteConfigRepository.sanitizeUrl("  https://t.me/waiyanfelix "))

        assertEquals(5, RemoteConfigRepository.CONTACT_LINKS.size)
        assertTrue(RemoteConfigRepository.CONTACT_LINKS.any { it.url == "https://t.me/waiyanfelix" })
        assertTrue(RemoteConfigRepository.CONTACT_LINKS.any { it.url == "https://t.me/novanexsoundbox" })

        val withDirectApk = RemoteAppUpdate(
            latestVersionCode = 2,
            latestVersionName = "2.0",
            downloadUrl = "https://github.com/org/repo/releases/latest",
            directApkUrl = "https://github.com/org/repo/releases/download/v2/app.apk"
        )
        assertTrue(withDirectApk.hasDirectApkDownload)
        assertEquals("https://github.com/org/repo/releases/download/v2/app.apk", withDirectApk.preferredInstallUrl)

        val fallbackWebOnly = RemoteAppUpdate(
            latestVersionCode = 2,
            latestVersionName = "2.0",
            downloadUrl = "https://github.com/org/repo/releases/latest",
            directApkUrl = ""
        )
        assertFalse(fallbackWebOnly.hasDirectApkDownload)
        assertEquals("https://github.com/org/repo/releases/latest", fallbackWebOnly.preferredInstallUrl)

        assertEquals("SoundBox-v2.0.1-c12.apk", UpdateDownloadService.buildApkFileName("2.0.1", 12))
        assertEquals("SoundBox-v1.0_beta-c3.apk", UpdateDownloadService.buildApkFileName("1.0 beta", 3))
    }
}
