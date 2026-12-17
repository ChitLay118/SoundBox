package com.example

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.audio.DjDeckAudioProcessor
import com.example.audio.DualDeckAudioEngine
import com.example.data.RemoteAppUpdate
import com.example.data.RemoteConfigRepository
import com.example.data.SavedScreenRepository
import com.example.data.TrackDownloader
import com.example.data.YouTubeSearchRepository
import com.example.data.YouTubeStreamResolver
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.DeckVideoState
import com.example.model.FloatingVideoSize
import com.example.model.FxType
import com.example.model.GRAPHIC_EQ_14_LABELS
import com.example.model.GRAPHIC_EQ_14_PRESETS
import com.example.model.MASTER_EQ_PRESETS
import com.example.model.MasterDspState
import com.example.model.MixerSkin
import com.example.model.MixerUiState
import com.example.model.PadAction
import com.example.model.YouTubePlaybackTier
import com.example.model.buildSeededWaveformShape
import com.example.model.formatFileSize
import com.example.model.formatTimeMs
import com.example.ui.components.DeckViewportRect
import com.example.ui.components.DeckWebDspState
import com.example.ui.components.DualDeckViewportRegistry
import com.example.ui.components.ScreenZoomMath
import com.example.ui.components.buildDeckYouTubeControlJs
import com.example.ui.components.buildMobileWatchBridgeJs
import com.example.ui.components.buildMobileWatchUrl
import com.example.ui.skins.Rack11UnitId
import com.example.ui.skins.RackUnitId
import com.example.update.UpdateDownloadService
import com.example.viewmodel.MixerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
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

    @Test
    fun mixerSkinsAndSharedDefaults_areConsistentAndComplete() {
        assertEquals(15, MixerSkin.entries.size)
        assertEquals((1..15).toList(), MixerSkin.entries.map { it.number })
        assertEquals(15, MixerSkin.entries.map { it.testTagSuffix }.toSet().size)
        assertEquals(MixerSkin.CLASSIC_VINYL, MixerUiState().activeSkin)
        assertEquals(22, RackUnitId.entries.size)
        assertEquals(11, RackUnitId.entries.count { it.deckId == DeckId.A })
        assertEquals(11, RackUnitId.entries.count { it.deckId == DeckId.B })
        assertEquals(18, Rack11UnitId.entries.size)
        assertEquals(9, Rack11UnitId.entries.count { it.deckId == DeckId.A })
        assertEquals(9, Rack11UnitId.entries.count { it.deckId == DeckId.B })

        val defaultState = MixerUiState()
        assertEquals(0.85f, defaultState.masterVolume, 0.0001f)
        assertEquals(0.5f, defaultState.cueMix, 0.0001f)
        assertEquals(0.75f, defaultState.boothVolume, 0.0001f)
        assertFalse(defaultState.linkEqChAB)

        val defaultDeck = DeckUiState(DeckId.A)
        assertEquals(0.7f, defaultDeck.gain, 0.0001f)
        assertEquals(0.5f, defaultDeck.eqMidHigh, 0.0001f)
        assertEquals(0.5f, defaultDeck.eqSubBass, 0.0001f)
        assertEquals(0f, defaultDeck.pitchPercent, 0.0001f)
        assertEquals(0f, defaultDeck.fxWetDry, 0.0001f)
        assertEquals(14, defaultDeck.graphicEq14.size)
        assertTrue(defaultDeck.graphicEq14.all { it == 0.5f })
        assertEquals(14, GRAPHIC_EQ_14_LABELS.size)
        assertEquals(5, GRAPHIC_EQ_14_PRESETS.size)
        GRAPHIC_EQ_14_PRESETS.values.forEach { bands ->
            assertEquals(14, bands.size)
            assertTrue(bands.all { it in 0f..1f })
        }
        assertEquals(13, PadAction.entries.size)
    }

    @Test
    fun graphicEq14AndCutFilters_mapAndBypassCleanly() {
        val boostedBands = List(14) { idx -> if (idx == 0) 1f else if (idx == 13) 0f else 0.5f }
        val activeDeck = DeckUiState(
            deckId = DeckId.A,
            graphicEq14 = boostedBands,
            graphicEqEnabled = true,
            lowCut = 0.6f,
            highCut = 0.4f,
            subBassLevel = 0.8f
        )
        val activeParams = DjDeckAudioProcessor.buildParams(2L, activeDeck, MasterDspState())
        assertEquals(14, activeParams.graphicEq14Db.size)
        assertEquals(12f, activeParams.graphicEq14Db[0], 0.01f)
        assertEquals(-12f, activeParams.graphicEq14Db[13], 0.01f)
        assertTrue(activeParams.lowCutHz > 30f)
        assertTrue(activeParams.highCutHz < 18_000f)

        val bypassedParams = DjDeckAudioProcessor.buildParams(
            3L,
            activeDeck.copy(graphicEqEnabled = false),
            MasterDspState()
        )
        assertTrue(bypassedParams.graphicEq14Db.all { it == 0f })
    }

    @Test
    fun djDeckAudioProcessor_processesPcm16SafelyAndComputesVu() {
        assertEquals(0.5f, DjDeckAudioProcessor.softLimit(0.5f), 0.0001f)
        assertTrue(DjDeckAudioProcessor.softLimit(2.5f) in 0.78f..0.995f)
        assertTrue(DjDeckAudioProcessor.softLimit(-2.5f) in -0.995f..-0.78f)

        val deck = DeckUiState(
            deckId = DeckId.A,
            eqSubBass = 0.8f,
            eqLow = 0.75f,
            filter = 0.3f,
            selectedFx = FxType.ECHO,
            fxWetDry = 0.5f,
            isShiftLocked = true
        )
        val master = MasterDspState(reverbLevel = 0.35f, virtualizer = 0.4f, bassBoost = 0.5f)
        val params = DjDeckAudioProcessor.buildParams(1L, deck, master)
        assertTrue(params.subBassDb > 0f)
        assertTrue(params.bassDb > 0f)
        assertTrue(params.echoWet > 0f)
        assertTrue(params.reverbWet >= 0.35f)

        val processor = DjDeckAudioProcessor()
        val format = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)
        assertEquals(format, processor.configure(format))
        processor.flush()
        processor.updateParams(params)

        val input = ByteBuffer.allocateDirect(512 * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until 512) {
            val s = (kotlin.math.sin(2.0 * Math.PI * 440.0 * i / 44_100.0) * 14_000.0).toInt().toShort()
            input.putShort(s)
            input.putShort(s)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        assertEquals(512 * 4, output.remaining())
        assertTrue(processor.currentPcmRms > 0.1f)
        processor.reset()
    }

    @Test
    fun youtubeVideoIdExtraction_parsesAllUrlFormatsAndRejectsQueries() {
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeSearchRepository.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeSearchRepository.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc")
        )
        assertEquals(
            "abcDEF12345",
            YouTubeSearchRepository.extractYouTubeVideoId("https://youtube.com/shorts/abcDEF12345")
        )
        assertEquals(
            "xyz_987-654",
            YouTubeSearchRepository.extractYouTubeVideoId("https://www.youtube.com/embed/xyz_987-654")
        )
        assertNull(YouTubeSearchRepository.extractYouTubeVideoId("Myanmar DJ Remix 2026"))
        assertNull(YouTubeSearchRepository.extractYouTubeVideoId("https://example.com/live.m3u8"))
    }

    @Test
    fun youtubeSearchHelpers_extractInitialDataAndFormatDurations() {
        val htmlSample = """
            <html><head><title>YouTube</title></head><body><script>var ytInitialData = {"contents":{"label":"brace } inside string { ok","twoColumnSearchResultsRenderer":{"videoId":"zXcVbN54321"}}};</script><script>var other = 1;</script></body></html>
        """.trimIndent()
        val extracted = YouTubeSearchRepository.extractBalancedYtInitialDataJson(htmlSample)
        assertEquals(
            """{"contents":{"label":"brace } inside string { ok","twoColumnSearchResultsRenderer":{"videoId":"zXcVbN54321"}}}""",
            extracted
        )
        assertNull(YouTubeSearchRepository.extractBalancedYtInitialDataJson("<html><body>no data</body></html>"))

        assertEquals("LIVE", YouTubeSearchRepository.formatDurationSeconds(0L))
        assertEquals("03:35", YouTubeSearchRepository.formatDurationSeconds(215L))
        assertEquals("1:01:01", YouTubeSearchRepository.formatDurationSeconds(3661L))
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            YouTubeSearchRepository.buildDefaultThumbnailUrl("dQw4w9WgXcQ")
        )
    }

    @Test
    fun embeddedDeckVideoHelpers_buildMobileWatchBridgeAndCrossfaderGain() {
        assertEquals(FloatingVideoSize.MEDIUM, FloatingVideoSize.SMALL.next())
        assertEquals(FloatingVideoSize.LARGE, FloatingVideoSize.MEDIUM.next())
        assertEquals(FloatingVideoSize.SMALL, FloatingVideoSize.LARGE.next())

        val watchUrl = buildMobileWatchUrl("dQw4w9WgXcQ")
        assertEquals("https://m.youtube.com/watch?v=dQw4w9WgXcQ", watchUrl)
        assertFalse(watchUrl.contains("/embed/"))

        val sampleDsp = DeckWebDspState(
            subBassDb = 6.5f,
            bassDb = 8.0f,
            midDb = -3.0f,
            midHighDb = 2.0f,
            highDb = 5.5f,
            lowCutHz = 85f,
            highCutHz = 14_000f,
            djFilter = -0.4f
        )

        val ctrlJs = buildDeckYouTubeControlJs(
            play = false,
            volumePercent = 140,
            playbackRate = 1.12f,
            dspState = sampleDsp
        )
        assertTrue(ctrlJs.contains("setDeckVolume(100)"))
        assertTrue(ctrlJs.contains("setDeckPlaybackRate(1.120)"))
        assertTrue(ctrlJs.contains("setDeckDsp("))
        assertTrue(ctrlJs.contains("pauseDeckVideo()"))

        val mobileJs = buildMobileWatchBridgeJs(
            initialVolume = 50,
            initialPlaybackRate = 1.08f,
            desiredPlaying = true,
            dspState = sampleDsp
        )
        assertTrue(mobileJs.contains("setDeckVolume"))
        assertTrue(mobileJs.contains("setDeckPlaybackRate"))
        assertTrue(mobileJs.contains("setDeckDsp"))
        assertTrue(mobileJs.contains("createMediaElementSource"))
        assertTrue(mobileJs.contains("seekDeckVideo"))
        assertTrue(mobileJs.contains("SoundBoxYtBridge.onTelemetry"))
        assertTrue(mobileJs.contains("playDeckVideo"))

        val registry = DualDeckViewportRegistry()
        val token1 = Any()
        val token2 = Any()
        val rect1 = DeckViewportRect(10, 20, 300, 180, compactOverlay = false)
        val rect2 = DeckViewportRect(40, 50, 260, 150, compactOverlay = true)
        registry.updatePlacement(DeckId.A, token1, rect1, {}, {}, {})
        assertEquals(rect1, registry.rectFor(DeckId.A))
        // Skin 2 attaches before Skin 1 disposes: stale token1 must not wipe rect2
        registry.updatePlacement(DeckId.A, token2, rect2, {}, {}, {})
        registry.clearIfMatches(DeckId.A, token1)
        assertEquals(rect2, registry.rectFor(DeckId.A))
        registry.clearIfMatches(DeckId.A, token2)
        assertNull(registry.rectFor(DeckId.A))

        val fullLeftDeckA = DualDeckAudioEngine.computeEffectiveDeckGain(
            volume = 1f,
            crossfader = -1f,
            gain = 0.7f,
            masterVolume = 1f,
            isDeckA = true
        )
        val fullLeftDeckB = DualDeckAudioEngine.computeEffectiveDeckGain(
            volume = 1f,
            crossfader = -1f,
            gain = 0.7f,
            masterVolume = 1f,
            isDeckA = false
        )
        assertTrue(fullLeftDeckA > 0.7f)
        assertEquals(0f, fullLeftDeckB, 0.0001f)

        val exoVideoState = DeckVideoState(
            title = "Test",
            youtubeVideoId = "dQw4w9WgXcQ",
            playbackTier = YouTubePlaybackTier.EXO_STREAM
        )
        assertTrue(exoVideoState.isUsingExoPlayer)
        assertFalse(exoVideoState.copy(playbackTier = YouTubePlaybackTier.MOBILE_WEB).isUsingExoPlayer)

        val videoDeckVisible = DeckUiState(
            deckId = DeckId.A,
            mediaMode = DeckMediaMode.YOUTUBE_VIDEO,
            videoState = exoVideoState,
            isVideoViewportVisible = true
        )
        assertTrue(videoDeckVisible.showEmbeddedVideo)
        assertFalse(videoDeckVisible.copy(isVideoViewportVisible = false).showEmbeddedVideo)
        assertFalse(videoDeckVisible.copy(mediaMode = DeckMediaMode.AUDIO).showEmbeddedVideo)
    }

    @Test
    fun youtubeStreamResolver_prefersMuxedMp4ThenPairsAdaptiveStreams() {
        assertEquals(720, YouTubeStreamResolver.parseHeightFromLabel("720p60"))
        assertEquals(360, YouTubeStreamResolver.parseHeightFromLabel("360p"))
        assertEquals(0, YouTubeStreamResolver.parseHeightFromLabel("audio"))

        val muxedPick = YouTubeStreamResolver.selectBestStreams(
            videoId = "dQw4w9WgXcQ",
            videoCandidates = listOf(
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/video_1080_adaptive.mp4",
                    mimeType = "video/mp4",
                    bitrate = 2_500_000,
                    height = 1080,
                    videoOnly = true,
                    quality = "1080p"
                ),
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/video_720_muxed.mp4",
                    mimeType = "video/mp4",
                    bitrate = 1_200_000,
                    height = 720,
                    videoOnly = false,
                    quality = "720p"
                ),
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/video_360_muxed.webm",
                    mimeType = "video/webm",
                    bitrate = 500_000,
                    height = 360,
                    videoOnly = false,
                    quality = "360p"
                )
            ),
            audioCandidates = listOf(
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/audio.m4a",
                    mimeType = "audio/mp4",
                    bitrate = 128_000,
                    height = 0,
                    videoOnly = true,
                    quality = "128k"
                )
            ),
            durationMs = 212_000L,
            sourceMirror = "youtubei:IOS",
            userAgent = "com.google.ios.youtube/19.45.4"
        )
        assertEquals("https://cdn.example/video_720_muxed.mp4", muxedPick?.videoUrl)
        assertNull(muxedPick?.audioUrl)
        assertEquals(212_000L, muxedPick?.durationMs)
        assertEquals("com.google.ios.youtube/19.45.4", muxedPick?.userAgent)

        val adaptivePick = YouTubeStreamResolver.selectBestStreams(
            videoId = "dQw4w9WgXcQ",
            videoCandidates = listOf(
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/video_720_only.mp4",
                    mimeType = "video/mp4",
                    bitrate = 1_500_000,
                    height = 720,
                    videoOnly = true,
                    quality = "720p"
                )
            ),
            audioCandidates = listOf(
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/audio_opus.webm",
                    mimeType = "audio/webm",
                    bitrate = 160_000,
                    height = 0,
                    videoOnly = true,
                    quality = "160k"
                ),
                YouTubeStreamResolver.Companion.StreamCandidate(
                    url = "https://cdn.example/audio_m4a.mp4",
                    mimeType = "audio/mp4",
                    bitrate = 128_000,
                    height = 0,
                    videoOnly = true,
                    quality = "128k"
                )
            ),
            durationMs = 180_000L,
            sourceMirror = "https://iv.ggtyler.dev"
        )
        assertEquals("https://cdn.example/video_720_only.mp4", adaptivePick?.videoUrl)
        assertEquals("https://cdn.example/audio_m4a.mp4", adaptivePick?.audioUrl)
    }
}
