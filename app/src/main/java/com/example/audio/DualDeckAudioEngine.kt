package com.example.audio

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.LocalAudioTrack
import com.example.model.MasterDspState
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.cos
import kotlin.math.sin

data class DeckPlaybackSnapshot(
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val vuLevel: Float,
    val vuPeak: Float
)

/**
 * Dual independent Media3 ExoPlayer audio engine allowing simultaneous mixing of two audio
 * tracks (local storage or online stream URLs) with equal-power crossfading, pitch/key-lock
 * speed control, turntable scratching, beat loop wrap-around, in-process PCM DSP via
 * [DjDeckAudioProcessor] (zero AudioEffect/AudioFlinger HAL calls), sample-accurate live VU
 * metering, and clean suspension for HTML Screen WebView audio focus.
 */
@OptIn(UnstableApi::class)
class DualDeckAudioEngine(
    private val appContext: Context,
    private val onDeckEnded: (DeckId) -> Unit,
    private val onPlaybackError: (DeckId, String) -> Unit
) {
    private class DeckMeterState {
        var smoothedVu: Float = 0f
        var peakVu: Float = 0f
        var peakHoldTicks: Int = 0

        fun zero() {
            smoothedVu = 0f
            peakVu = 0f
            peakHoldTicks = 0
        }
    }

    private class DeckChannel(
        val deckId: DeckId,
        val processor: DjDeckAudioProcessor,
        val httpFactory: DefaultHttpDataSource.Factory,
        val mediaSourceFactory: DefaultMediaSourceFactory,
        val player: ExoPlayer
    ) {
        val meter = DeckMeterState()
        var resumeAfterScratch: Boolean = false
        var effectiveGain: Float = 0.7f
        var currentWaveform: List<Float> = emptyList()
        var hasLoadedMedia: Boolean = false
    }

    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var webViewFocusRequest: AudioFocusRequest? = null
    private val webViewFocusChangeListener = AudioManager.OnAudioFocusChangeListener { }
    private val dspVersion = AtomicLong(1L)

    @Volatile
    private var released = false

    @Volatile
    private var suspendedForHtmlScreen = false

    private val channelA: DeckChannel = createChannel(DeckId.A)
    private val channelB: DeckChannel = createChannel(DeckId.B)

    private fun channelFor(deckId: DeckId): DeckChannel =
        if (deckId == DeckId.A) channelA else channelB

    private fun createChannel(deckId: DeckId): DeckChannel {
        val processor = DjDeckAudioProcessor()
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(appContext, httpFactory)
        )
        val renderersFactory = object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(processor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }
        val player = ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(attrs, /* handleAudioFocus = */ false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            pause()
                            seekTo(0L)
                            onDeckEnded(deckId)
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        onPlaybackError(
                            deckId,
                            error.localizedMessage ?: "Unable to play selected audio file."
                        )
                    }
                })
            }
        return DeckChannel(
            deckId = deckId,
            processor = processor,
            httpFactory = httpFactory,
            mediaSourceFactory = mediaSourceFactory,
            player = player
        )
    }

    fun loadTrack(deckId: DeckId, track: LocalAudioTrack, autoPlay: Boolean) {
        if (released) return
        val channel = channelFor(deckId)
        channel.httpFactory.setUserAgent(DEFAULT_CHROME_UA)
        val uri = track.uriString.toUri()
        channel.currentWaveform = track.waveform
        channel.hasLoadedMedia = true
        channel.player.setMediaItem(MediaItem.fromUri(uri))
        channel.player.prepare()
        channel.player.seekTo(0L)
        channel.player.playWhenReady = autoPlay
    }

    fun loadVideoUri(deckId: DeckId, uriString: String, autoPlay: Boolean, waveform: List<Float> = emptyList()) {
        if (released) return
        val channel = channelFor(deckId)
        channel.httpFactory.setUserAgent(DEFAULT_CHROME_UA)
        channel.currentWaveform = waveform
        channel.hasLoadedMedia = true
        channel.player.setMediaItem(MediaItem.fromUri(uriString.toUri()))
        channel.player.prepare()
        channel.player.seekTo(0L)
        channel.player.playWhenReady = autoPlay
    }

    fun loadYouTubeResolvedStream(
        deckId: DeckId,
        videoUrl: String,
        audioUrl: String?,
        autoPlay: Boolean,
        waveform: List<Float> = emptyList(),
        userAgent: String = DEFAULT_CHROME_UA
    ) {
        if (released) return
        val channel = channelFor(deckId)
        channel.httpFactory.setUserAgent(userAgent.ifBlank { DEFAULT_CHROME_UA })
        channel.currentWaveform = waveform
        channel.hasLoadedMedia = true
        if (audioUrl.isNullOrBlank()) {
            channel.player.setMediaItem(MediaItem.fromUri(videoUrl.toUri()))
        } else {
            val videoSource = channel.mediaSourceFactory.createMediaSource(MediaItem.fromUri(videoUrl.toUri()))
            val audioSource = channel.mediaSourceFactory.createMediaSource(MediaItem.fromUri(audioUrl.toUri()))
            channel.player.setMediaSource(MergingMediaSource(videoSource, audioSource))
        }
        channel.player.prepare()
        channel.player.seekTo(0L)
        channel.player.playWhenReady = autoPlay
    }

    fun pauseDeck(deckId: DeckId) {
        if (released) return
        val channel = channelFor(deckId)
        channel.resumeAfterScratch = false
        runCatching {
            channel.player.playWhenReady = false
            channel.player.pause()
        }
        channel.meter.zero()
    }

    fun playerFor(deckId: DeckId): ExoPlayer = channelFor(deckId).player

    fun updateTrackWaveform(deckId: DeckId, waveform: List<Float>) {
        channelFor(deckId).currentWaveform = waveform
    }

    fun togglePlayPause(deckId: DeckId): Boolean {
        if (released || suspendedForHtmlScreen) return false
        val channel = channelFor(deckId)
        if (!channel.hasLoadedMedia) return false
        val player = channel.player
        return if (player.isPlaying || player.playWhenReady) {
            player.playWhenReady = false
            player.pause()
            false
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            } else if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.playWhenReady = true
            player.play()
            true
        }
    }

    /**
     * Immediately pauses both ExoPlayer decks and zeroes live meters (used by Maintenance Lock).
     */
    fun pauseAll() {
        if (released) return
        listOf(channelA, channelB).forEach { channel ->
            channel.resumeAfterScratch = false
            runCatching {
                channel.player.playWhenReady = false
                channel.player.pause()
            }
            channel.meter.zero()
        }
    }

    /**
     * Immediately halts both ExoPlayer decks, zeroes VU meters, and acquires Android audio focus
     * so the HTML Screen WebView can play WebAudio/media cleanly.
     */
    fun suspendForHtmlScreen() {
        if (released) return
        suspendedForHtmlScreen = true
        listOf(channelA, channelB).forEach { channel ->
            channel.resumeAfterScratch = false
            runCatching {
                channel.player.playWhenReady = false
                channel.player.pause()
            }
            channel.meter.zero()
        }
        requestWebViewAudioFocus()
    }

    /**
     * Releases WebView audio focus. Both decks remain paused until the user explicitly hits Play.
     */
    fun resumeFromHtmlScreen() {
        if (released) return
        suspendedForHtmlScreen = false
        abandonWebViewAudioFocus()
    }

    @Suppress("DEPRECATION")
    private fun requestWebViewAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = webViewFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        PlatformAudioAttributes.Builder()
                            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(webViewFocusChangeListener)
                    .build()
                    .also { webViewFocusRequest = it }
                am.requestAudioFocus(request)
            } else {
                am.requestAudioFocus(
                    webViewFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonWebViewAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                webViewFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                am.abandonAudioFocus(webViewFocusChangeListener)
            }
        }
    }

    fun seekTo(deckId: DeckId, positionMs: Long) {
        if (released) return
        val channel = channelFor(deckId)
        if (!channel.hasLoadedMedia) return
        val duration = channel.player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
        val clamped = if (duration != null) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        channel.player.seekTo(clamped)
    }

    fun scratchStart(deckId: DeckId) {
        if (released) return
        val channel = channelFor(deckId)
        if (!channel.hasLoadedMedia) return
        channel.resumeAfterScratch = channel.player.isPlaying || channel.player.playWhenReady
        if (channel.resumeAfterScratch) {
            channel.player.pause()
        }
    }

    fun scratchDelta(deckId: DeckId, deltaDegrees: Float): Long {
        if (released) return 0L
        val channel = channelFor(deckId)
        if (!channel.hasLoadedMedia) return 0L
        val player = channel.player
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val deltaMs = (deltaDegrees * 18f).toLong()
        val target = (player.currentPosition + deltaMs).coerceIn(0L, duration.coerceAtLeast(0L))
        player.seekTo(target)
        return target
    }

    fun scratchEnd(deckId: DeckId) {
        if (released) return
        val channel = channelFor(deckId)
        if (channel.resumeAfterScratch && channel.hasLoadedMedia) {
            channel.player.playWhenReady = true
            channel.player.play()
        }
        channel.resumeAfterScratch = false
    }

    fun enforceLoop(deckId: DeckId, isLoopActive: Boolean, loopStartMs: Long, loopEndMs: Long) {
        if (released || !isLoopActive || loopEndMs <= loopStartMs + 60L) return
        val channel = channelFor(deckId)
        val player = channel.player
        if (!channel.hasLoadedMedia || !player.isPlaying) return
        if (player.currentPosition >= loopEndMs) {
            player.seekTo(loopStartMs.coerceAtLeast(0L))
        }
    }

    fun applyMixGains(
        volumeA: Float,
        volumeB: Float,
        crossfader: Float,
        gainA: Float = 0.7f,
        gainB: Float = 0.7f,
        masterVolume: Float = 0.85f
    ) {
        if (released) return
        val (xfA, xfB) = computeEqualPowerGains(crossfader)
        val trimA = trimGainFactor(gainA)
        val trimB = trimGainFactor(gainB)
        val masterFactor = (masterVolume.coerceIn(0f, 1f) / 0.85f).coerceIn(0f, 1.18f)
        val outA = (perceptualFader(volumeA) * xfA * trimA * masterFactor).coerceIn(0f, 1f)
        val outB = (perceptualFader(volumeB) * xfB * trimB * masterFactor).coerceIn(0f, 1f)
        channelA.effectiveGain = outA
        channelB.effectiveGain = outB
        channelA.player.volume = outA
        channelB.player.volume = outB
    }

    fun applyPlaybackParameters(deckId: DeckId, speedRatio: Float, keyLockEnabled: Boolean) {
        if (released) return
        val speed = speedRatio.coerceIn(0.5f, 2.0f)
        val pitch = if (keyLockEnabled) 1.0f else speed
        channelFor(deckId).player.playbackParameters = PlaybackParameters(speed, pitch)
    }

    fun applyDeckDsp(deckState: DeckUiState, masterDsp: MasterDspState) {
        if (released) return
        val channel = channelFor(deckState.deckId)
        val params = DjDeckAudioProcessor.buildParams(
            version = dspVersion.incrementAndGet(),
            deckState = deckState,
            masterDsp = masterDsp
        )
        channel.processor.updateParams(params)
    }

    fun onRecordPermissionUpdated(granted: Boolean) {
        // Real-time VU metering runs directly in DjDeckAudioProcessor PCM samples; no HAL call needed.
    }

    fun readDeckSnapshot(deckId: DeckId): DeckPlaybackSnapshot {
        val channel = channelFor(deckId)
        val player = channel.player
        val playing = player.isPlaying
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val meter = channel.meter

        val rawLevel = if (!playing || channel.effectiveGain <= 0.005f) {
            0f
        } else {
            val now = System.currentTimeMillis()
            val hasFreshPcm = now - channel.processor.lastPcmUpdateMs < 450L &&
                channel.processor.currentPcmRms > 0.005f
            if (hasFreshPcm) {
                (channel.processor.currentPcmRms * channel.effectiveGain).coerceIn(0f, 1f)
            } else if (duration > 0L && channel.currentWaveform.isNotEmpty()) {
                val frac = (position.toFloat() / duration.toFloat()).coerceIn(0f, 0.999f)
                val idx = (frac * channel.currentWaveform.size).toInt()
                    .coerceIn(0, channel.currentWaveform.lastIndex)
                val sample = channel.currentWaveform[idx]
                (sample * channel.effectiveGain * 0.96f).coerceIn(0f, 1f)
            } else {
                0f
            }
        }

        meter.smoothedVu = if (rawLevel > meter.smoothedVu) {
            meter.smoothedVu * 0.35f + rawLevel * 0.65f
        } else {
            (meter.smoothedVu * 0.78f + rawLevel * 0.22f).let { if (it < 0.01f) 0f else it }
        }

        if (meter.smoothedVu >= meter.peakVu) {
            meter.peakVu = meter.smoothedVu
            meter.peakHoldTicks = 12
        } else if (meter.peakHoldTicks > 0) {
            meter.peakHoldTicks--
        } else {
            meter.peakVu = (meter.peakVu - 0.035f).coerceAtLeast(meter.smoothedVu)
        }

        return DeckPlaybackSnapshot(
            isPlaying = playing,
            positionMs = position,
            durationMs = duration,
            vuLevel = meter.smoothedVu,
            vuPeak = meter.peakVu
        )
    }

    fun release() {
        if (released) return
        released = true
        abandonWebViewAudioFocus()
        runCatching { channelA.player.release() }
        runCatching { channelB.player.release() }
        runCatching { channelA.processor.reset() }
        runCatching { channelB.processor.reset() }
    }

    companion object {
        fun computeEqualPowerGains(crossfader: Float): Pair<Float, Float> {
            val t = (crossfader.coerceIn(-1f, 1f) + 1f) * 0.5f
            val angle = t * (Math.PI / 2.0)
            val gainA = cos(angle).toFloat().coerceIn(0f, 1f)
            val gainB = sin(angle).toFloat().coerceIn(0f, 1f)
            return gainA to gainB
        }

        fun computeEffectiveDeckGain(
            volume: Float,
            crossfader: Float,
            gain: Float = 0.7f,
            masterVolume: Float = 0.85f,
            isDeckA: Boolean
        ): Float {
            val (xfA, xfB) = computeEqualPowerGains(crossfader)
            val xf = if (isDeckA) xfA else xfB
            val trim = trimGainFactor(gain)
            val masterFactor = (masterVolume.coerceIn(0f, 1f) / 0.85f).coerceIn(0f, 1.18f)
            return (perceptualFader(volume) * xf * trim * masterFactor).coerceIn(0f, 1f)
        }

        private fun perceptualFader(value: Float): Float {
            val v = value.coerceIn(0f, 1f)
            return 0.35f * v + 0.65f * v * v
        }

        private fun trimGainFactor(gain: Float): Float {
            val g = gain.coerceIn(0f, 1f)
            return if (g <= 0.7f) g / 0.7f else 1f + ((g - 0.7f) / 0.3f) * 0.42f
        }

        private const val DEFAULT_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
