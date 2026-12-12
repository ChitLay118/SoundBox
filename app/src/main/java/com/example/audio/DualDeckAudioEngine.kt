package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.FxType
import com.example.model.LocalAudioTrack
import com.example.model.MasterDspState
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class DeckPlaybackSnapshot(
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val vuLevel: Float,
    val vuPeak: Float
)

/**
 * Dual independent Media3 ExoPlayer audio engine allowing simultaneous mixing of two local
 * storage audio tracks with equal-power crossfading, pitch/key-lock speed control, turntable
 * scratching, beat loop wrap-around, and real-time Android AudioEffect + Visualizer metering.
 *
 * All AudioEffect and Visualizer binder calls execute on a dedicated daemon thread so they
 * never stall Android frame rendering or SurfaceSyncGroup transactions.
 */
@OptIn(UnstableApi::class)
class DualDeckAudioEngine(
    private val appContext: Context,
    private val onDeckEnded: (DeckId) -> Unit,
    private val onPlaybackError: (DeckId, String) -> Unit
) {
    private class DeckDspRack {
        var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
        var equalizer: Equalizer? = null
        var bassBoost: BassBoost? = null
        var virtualizer: Virtualizer? = null
        var reverb: PresetReverb? = null
        var dynamics: DynamicsProcessing? = null
        var visualizer: Visualizer? = null

        @Volatile
        var lastVisualizerUpdateMs: Long = 0L

        @Volatile
        var visualizerLevel: Float = 0f

        var smoothedVu: Float = 0f
        var peakVu: Float = 0f
        var peakHoldTicks: Int = 0

        fun releaseVisualizer() {
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
            visualizer = null
            lastVisualizerUpdateMs = 0L
            visualizerLevel = 0f
        }

        fun releaseAll() {
            releaseVisualizer()
            runCatching { equalizer?.release() }
            runCatching { bassBoost?.release() }
            runCatching { virtualizer?.release() }
            runCatching { reverb?.release() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { dynamics?.release() }
            }
            equalizer = null
            bassBoost = null
            virtualizer = null
            reverb = null
            dynamics = null
            attachedSessionId = C.AUDIO_SESSION_ID_UNSET
        }
    }

    private class DeckChannel(
        val deckId: DeckId,
        val player: ExoPlayer
    ) {
        val dsp = DeckDspRack()
        var resumeAfterScratch: Boolean = false
        var effectiveGain: Float = 0.7f
        var currentWaveform: List<Float> = emptyList()
        var hasLoadedMedia: Boolean = false
    }

    private val dspExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "soundbox-dsp").apply { isDaemon = true }
    }

    @Volatile
    private var released = false

    @Volatile
    private var recordPermissionGranted = checkRecordPermission()

    private val channelA: DeckChannel = DeckChannel(DeckId.A, createPlayer(DeckId.A))
    private val channelB: DeckChannel = DeckChannel(DeckId.B, createPlayer(DeckId.B))

    private fun channelFor(deckId: DeckId): DeckChannel =
        if (deckId == DeckId.A) channelA else channelB

    private fun createPlayer(deckId: DeckId): ExoPlayer {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        return ExoPlayer.Builder(appContext)
            .setAudioAttributes(attrs, /* handleAudioFocus = */ false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            scheduleAttachEffects(channelFor(deckId), audioSessionId)
                        } else if (playbackState == Player.STATE_ENDED) {
                            pause()
                            seekTo(0L)
                            onDeckEnded(deckId)
                        }
                    }

                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        scheduleAttachEffects(channelFor(deckId), audioSessionId)
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        onPlaybackError(
                            deckId,
                            error.localizedMessage ?: "Unable to play selected audio file."
                        )
                    }
                })
            }
    }

    fun loadTrack(deckId: DeckId, track: LocalAudioTrack, autoPlay: Boolean) {
        if (released) return
        val channel = channelFor(deckId)
        val uri = track.uriString.toUri()
        channel.currentWaveform = track.waveform
        channel.hasLoadedMedia = true
        channel.player.setMediaItem(MediaItem.fromUri(uri))
        channel.player.prepare()
        channel.player.seekTo(0L)
        channel.player.playWhenReady = autoPlay
        scheduleAttachEffects(channel, channel.player.audioSessionId)
    }

    fun updateTrackWaveform(deckId: DeckId, waveform: List<Float>) {
        channelFor(deckId).currentWaveform = waveform
    }

    fun togglePlayPause(deckId: DeckId): Boolean {
        if (released) return false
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
            scheduleAttachEffects(channel, player.audioSessionId)
            true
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

    fun applyMixGains(volumeA: Float, volumeB: Float, crossfader: Float) {
        if (released) return
        val (xfA, xfB) = computeEqualPowerGains(crossfader)
        val gainA = (perceptualFader(volumeA) * xfA).coerceIn(0f, 1f)
        val gainB = (perceptualFader(volumeB) * xfB).coerceIn(0f, 1f)
        channelA.effectiveGain = gainA
        channelB.effectiveGain = gainB
        channelA.player.volume = gainA
        channelB.player.volume = gainB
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
        val sessionId = channel.player.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        val eqLow = (deckState.eqLow - 0.5f) * 2f
        val eqMid = (deckState.eqMid - 0.5f) * 2f
        val eqHigh = (deckState.eqHigh - 0.5f) * 2f
        val filter = (deckState.filter - 0.5f) * 2f
        val xyX = deckState.xyX.coerceIn(0f, 1f)
        val xyY = deckState.xyY.coerceIn(0f, 1f)
        val fxEngaged = deckState.isShiftLocked || abs(xyX - 0.5f) > 0.03f || abs(xyY - 0.5f) > 0.03f
        val selectedFx = deckState.selectedFx
        val masterBands = masterDsp.eqBands.toList()
        val masterBass = masterDsp.bassBoost.coerceIn(0f, 1f)
        val masterVirt = masterDsp.virtualizer.coerceIn(0f, 1f)
        val masterReverb = masterDsp.reverbLevel.coerceIn(0f, 1f)
        val limiterEnabled = masterDsp.limiterEnabled

        executeDsp {
            attachEffectsLocked(channel, sessionId)
            val rack = channel.dsp
            rack.equalizer?.let { eq ->
                runCatching {
                    val range = eq.bandLevelRange
                    val minLevel = range[0].toFloat()
                    val maxLevel = range[1].toFloat()
                    val bandCount = eq.numberOfBands.toInt().coerceAtLeast(1)

                    for (band in 0 until bandCount) {
                        val pos = if (bandCount == 1) 0.5f else band.toFloat() / (bandCount - 1f)
                        val masterIdx = (pos * (masterBands.size - 1)).toInt().coerceIn(0, masterBands.lastIndex)
                        val masterGain = masterBands[masterIdx] * 0.55f

                        val deckEqGain = when {
                            pos < 0.34f -> eqLow
                            pos < 0.68f -> eqMid
                            else -> eqHigh
                        } * 0.65f

                        // Bipolar DJ filter: negative sweeps low-pass (cuts highs), positive sweeps high-pass (cuts lows)
                        val filterGain = when {
                            filter < -0.02f -> {
                                val cutoff = 1f - abs(filter) * 0.85f
                                if (pos > cutoff) -((pos - cutoff) / (1f - cutoff + 0.05f)) * abs(filter) * 1.15f else 0f
                            }
                            filter > 0.02f -> {
                                val cutoff = filter * 0.85f
                                if (pos < cutoff) -((cutoff - pos) / (cutoff + 0.05f)) * filter * 1.15f else 0f
                            }
                            else -> 0f
                        }

                        var fxGain = 0f
                        if (fxEngaged) {
                            when (selectedFx) {
                                FxType.LOW_PASS -> {
                                    val cutoff = 0.12f + xyX * 0.88f
                                    if (pos > cutoff) {
                                        fxGain -= ((pos - cutoff) / (1f - cutoff + 0.08f)) * (0.65f + xyY * 0.55f)
                                    } else if (abs(pos - cutoff) < 0.22f) {
                                        fxGain += xyY * 0.42f
                                    }
                                }
                                FxType.FLANGER -> {
                                    val notch = xyX
                                    val dist = abs(pos - notch)
                                    fxGain += if (dist < 0.18f) -xyY * 0.58f else if (dist < 0.36f) xyY * 0.32f else 0f
                                }
                                FxType.ECHO -> {
                                    if (pos in 0.28f..0.78f) fxGain += (xyY * 0.28f) * (0.5f + xyX * 0.5f)
                                }
                                FxType.REVERB -> {
                                    if (pos > 0.45f) fxGain += (xyX - 0.3f) * xyY * 0.35f
                                }
                            }
                        }

                        val combined = (masterGain + deckEqGain + filterGain + fxGain).coerceIn(-1f, 1f)
                        val levelMb = if (combined >= 0f) {
                            (combined * maxLevel).toInt()
                        } else {
                            (-combined * minLevel).toInt()
                        }.coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                        eq.setBandLevel(band.toShort(), levelMb)
                    }
                    if (!eq.enabled) eq.enabled = true
                }
            }

            rack.bassBoost?.let { bb ->
                runCatching {
                    val lowLift = eqLow.coerceAtLeast(0f) * 0.25f
                    val strength = ((masterBass + lowLift).coerceIn(0f, 1f) * 1000f).toInt().toShort()
                    bb.setStrength(strength)
                    bb.enabled = strength > 10
                }
            }

            rack.virtualizer?.let { virt ->
                runCatching {
                    val fxWidth = if (fxEngaged && (selectedFx == FxType.FLANGER || selectedFx == FxType.ECHO)) {
                        xyY * 0.45f
                    } else 0f
                    val strength = ((masterVirt + fxWidth).coerceIn(0f, 1f) * 1000f).toInt().toShort()
                    virt.setStrength(strength)
                    virt.enabled = strength > 10
                }
            }

            rack.reverb?.let { rev ->
                runCatching {
                    val fxReverb = when {
                        !fxEngaged -> 0f
                        selectedFx == FxType.REVERB -> xyY
                        selectedFx == FxType.ECHO -> xyY * 0.65f
                        else -> 0f
                    }
                    val total = maxOf(masterReverb, fxReverb).coerceIn(0f, 1f)
                    val preset = when {
                        total < 0.12f -> PresetReverb.PRESET_NONE
                        total < 0.32f -> PresetReverb.PRESET_SMALLROOM
                        total < 0.55f -> PresetReverb.PRESET_MEDIUMROOM
                        total < 0.78f -> PresetReverb.PRESET_LARGEHALL
                        else -> PresetReverb.PRESET_PLATE
                    }
                    rev.preset = preset
                    rev.enabled = preset != PresetReverb.PRESET_NONE
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                rack.dynamics?.let { dp ->
                    runCatching { dp.enabled = limiterEnabled }
                }
            }
        }
    }

    fun onRecordPermissionUpdated(granted: Boolean) {
        recordPermissionGranted = granted
        if (released) return
        val sessionA = channelA.player.audioSessionId
        val sessionB = channelB.player.audioSessionId
        executeDsp {
            if (granted) {
                attachVisualizerLocked(channelA, sessionA)
                attachVisualizerLocked(channelB, sessionB)
            } else {
                channelA.dsp.releaseVisualizer()
                channelB.dsp.releaseVisualizer()
            }
        }
    }

    fun readDeckSnapshot(deckId: DeckId): DeckPlaybackSnapshot {
        val channel = channelFor(deckId)
        val player = channel.player
        val playing = player.isPlaying
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val rack = channel.dsp

        val rawLevel = if (!playing || channel.effectiveGain <= 0.005f) {
            0f
        } else {
            val now = System.currentTimeMillis()
            val hasFreshVisualizer = now - rack.lastVisualizerUpdateMs < 450L && rack.visualizerLevel > 0.005f
            if (hasFreshVisualizer) {
                (rack.visualizerLevel * channel.effectiveGain).coerceIn(0f, 1f)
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

        rack.smoothedVu = if (rawLevel > rack.smoothedVu) {
            rack.smoothedVu * 0.35f + rawLevel * 0.65f
        } else {
            (rack.smoothedVu * 0.78f + rawLevel * 0.22f).let { if (it < 0.01f) 0f else it }
        }

        if (rack.smoothedVu >= rack.peakVu) {
            rack.peakVu = rack.smoothedVu
            rack.peakHoldTicks = 12
        } else if (rack.peakHoldTicks > 0) {
            rack.peakHoldTicks--
        } else {
            rack.peakVu = (rack.peakVu - 0.035f).coerceAtLeast(rack.smoothedVu)
        }

        return DeckPlaybackSnapshot(
            isPlaying = playing,
            positionMs = position,
            durationMs = duration,
            vuLevel = rack.smoothedVu,
            vuPeak = rack.peakVu
        )
    }

    fun release() {
        if (released) return
        released = true
        runCatching { channelA.player.release() }
        runCatching { channelB.player.release() }
        runCatching {
            dspExecutor.execute {
                channelA.dsp.releaseAll()
                channelB.dsp.releaseAll()
            }
            dspExecutor.shutdown()
        }
    }

    private fun scheduleAttachEffects(channel: DeckChannel, sessionId: Int) {
        if (released || sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        executeDsp { attachEffectsLocked(channel, sessionId) }
    }

    private fun attachEffectsLocked(channel: DeckChannel, sessionId: Int) {
        if (released || sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        val rack = channel.dsp
        if (rack.attachedSessionId == sessionId) {
            if (recordPermissionGranted && rack.visualizer == null) {
                attachVisualizerLocked(channel, sessionId)
            }
            return
        }
        rack.releaseAll()
        rack.attachedSessionId = sessionId
        rack.equalizer = runCatching { Equalizer(0, sessionId).apply { enabled = true } }.getOrNull()
        rack.bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        rack.virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        rack.reverb = runCatching { PresetReverb(0, sessionId) }.getOrNull()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            rack.dynamics = runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    false,
                    0,
                    false,
                    0,
                    false,
                    0,
                    true
                ).build()
                DynamicsProcessing(0, sessionId, config).apply {
                    val limiter = DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        4f,
                        60f,
                        6f,
                        -1.5f,
                        0f
                    )
                    setLimiterAllChannelsTo(limiter)
                    enabled = true
                }
            }.getOrNull()
        }
        if (recordPermissionGranted) {
            attachVisualizerLocked(channel, sessionId)
        }
    }

    private fun attachVisualizerLocked(channel: DeckChannel, sessionId: Int) {
        if (released || !recordPermissionGranted || sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        val rack = channel.dsp
        if (rack.visualizer != null) return
        rack.visualizer = runCatching {
            val captureSize = Visualizer.getCaptureSizeRange().firstOrNull()?.coerceIn(128, 512) ?: 256
            val captureRate = (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(1000)
            Visualizer(sessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            var sumSq = 0.0
                            for (b in waveform) {
                                val centered = ((b.toInt() and 0xFF) - 128) / 128.0
                                sumSq += centered * centered
                            }
                            val rms = sqrt(sumSq / waveform.size).toFloat()
                            rack.visualizerLevel = (rms * 2.4f).coerceIn(0f, 1f)
                            rack.lastVisualizerUpdateMs = System.currentTimeMillis()
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) = Unit
                    },
                    captureRate,
                    true,
                    false
                )
                enabled = true
            }
        }.getOrNull()
    }

    private fun executeDsp(block: () -> Unit) {
        if (released || dspExecutor.isShutdown) return
        runCatching { dspExecutor.execute(block) }
    }

    private fun checkRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        fun computeEqualPowerGains(crossfader: Float): Pair<Float, Float> {
            val t = (crossfader.coerceIn(-1f, 1f) + 1f) * 0.5f
            val angle = t * (Math.PI / 2.0)
            val gainA = cos(angle).toFloat().coerceIn(0f, 1f)
            val gainB = sin(angle).toFloat().coerceIn(0f, 1f)
            return gainA to gainB
        }

        private fun perceptualFader(value: Float): Float {
            val v = value.coerceIn(0f, 1f)
            return 0.35f * v + 0.65f * v * v
        }
    }
}
