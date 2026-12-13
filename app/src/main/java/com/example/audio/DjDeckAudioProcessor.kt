package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.DeckUiState
import com.example.model.FxType
import com.example.model.GRAPHIC_EQ_14_FREQS_HZ
import com.example.model.MasterDspState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin real-time Media3 [AudioProcessor] performing 5/6-band EQ, 14-band graphic EQ
 * (`25Hz`–`16kHz`), Low-Cut/High-Cut filters, resonant DJ low/high-pass filtering, stereo
 * Mid-Side virtualizer, Echo/Flanger/Reverb delay tails, soft limiting, and sample-accurate
 * RMS VU metering directly in decoded PCM audio — zero AudioEffect/AudioFlinger HAL calls.
 */
@UnstableApi
class DjDeckAudioProcessor : BaseAudioProcessor() {

    data class DspParams(
        val version: Long = 0L,
        val subBassDb: Float = 0f,
        val bassDb: Float = 0f,
        val midDb: Float = 0f,
        val midHighDb: Float = 0f,
        val highDb: Float = 0f,
        val graphicEq14Db: List<Float> = List(14) { 0f },
        val lowCutHz: Float = 0f,
        val highCutHz: Float = 20_000f,
        val djFilter: Float = 0f, // -1f = LPF, 0f = bypass, +1f = HPF
        val stereoWidth: Float = 0f,
        val echoWet: Float = 0f,
        val echoDelayRatio: Float = 0.5f,
        val reverbWet: Float = 0f,
        val flangerWet: Float = 0f,
        val flangerRate: Float = 0.5f,
        val lpFxCutoffRatio: Float = 1f, // < 1f engages XY LPF sweep
        val lpFxResonance: Float = 0f,
        val limiterEnabled: Boolean = true
    )

    private class Biquad {
        var b0 = 1f
        var b1 = 0f
        var b2 = 0f
        var a1 = 0f
        var a2 = 0f
        var active = false

        private var z1L = 0f
        private var z2L = 0f
        private var z1R = 0f
        private var z2R = 0f

        fun resetState() {
            z1L = 0f
            z2L = 0f
            z1R = 0f
            z2R = 0f
        }

        fun setBypass() {
            active = false
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
        }

        fun setLowShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
            if (abs(gainDb) < 0.15f) {
                setBypass()
                return
            }
            val a = 10f.pow(gainDb / 40f)
            val w0 = (2.0 * PI * freqHz.coerceIn(20f, sampleRate * 0.42f) / sampleRate).toFloat()
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2f * sqrt(2f)
            val twoSqrtAAlpha = 2f * sqrt(a) * alpha

            val a0 = (a + 1f) + (a - 1f) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1f) - (a - 1f) * cosW + twoSqrtAAlpha)) / a0
            b1 = (2f * a * ((a - 1f) - (a + 1f) * cosW)) / a0
            b2 = (a * ((a + 1f) - (a - 1f) * cosW - twoSqrtAAlpha)) / a0
            a1 = (-2f * ((a - 1f) + (a + 1f) * cosW)) / a0
            a2 = ((a + 1f) + (a - 1f) * cosW - twoSqrtAAlpha) / a0
            active = true
        }

        fun setHighShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
            if (abs(gainDb) < 0.15f) {
                setBypass()
                return
            }
            val a = 10f.pow(gainDb / 40f)
            val w0 = (2.0 * PI * freqHz.coerceIn(100f, sampleRate * 0.44f) / sampleRate).toFloat()
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2f * sqrt(2f)
            val twoSqrtAAlpha = 2f * sqrt(a) * alpha

            val a0 = (a + 1f) - (a - 1f) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1f) + (a - 1f) * cosW + twoSqrtAAlpha)) / a0
            b1 = (-2f * a * ((a - 1f) + (a + 1f) * cosW)) / a0
            b2 = (a * ((a + 1f) + (a - 1f) * cosW - twoSqrtAAlpha)) / a0
            a1 = (2f * ((a - 1f) - (a + 1f) * cosW)) / a0
            a2 = ((a + 1f) - (a - 1f) * cosW - twoSqrtAAlpha) / a0
            active = true
        }

        fun setPeaking(sampleRate: Float, freqHz: Float, q: Float, gainDb: Float) {
            if (abs(gainDb) < 0.15f) {
                setBypass()
                return
            }
            val a = 10f.pow(gainDb / 40f)
            val w0 = (2.0 * PI * freqHz.coerceIn(30f, sampleRate * 0.44f) / sampleRate).toFloat()
            val cosW = cos(w0)
            val alpha = sin(w0) / (2f * q.coerceAtLeast(0.4f))

            val a0 = 1f + alpha / a
            b0 = (1f + alpha * a) / a0
            b1 = (-2f * cosW) / a0
            b2 = (1f - alpha * a) / a0
            a1 = (-2f * cosW) / a0
            a2 = (1f - alpha / a) / a0
            active = true
        }

        fun setLowPass(sampleRate: Float, freqHz: Float, q: Float) {
            val w0 = (2.0 * PI * freqHz.coerceIn(120f, sampleRate * 0.44f) / sampleRate).toFloat()
            val cosW = cos(w0)
            val alpha = sin(w0) / (2f * q.coerceIn(0.5f, 4.5f))
            val a0 = 1f + alpha
            b0 = ((1f - cosW) * 0.5f) / a0
            b1 = (1f - cosW) / a0
            b2 = b0
            a1 = (-2f * cosW) / a0
            a2 = (1f - alpha) / a0
            active = true
        }

        fun setHighPass(sampleRate: Float, freqHz: Float, q: Float) {
            val w0 = (2.0 * PI * freqHz.coerceIn(30f, sampleRate * 0.42f) / sampleRate).toFloat()
            val cosW = cos(w0)
            val alpha = sin(w0) / (2f * q.coerceIn(0.5f, 4.5f))
            val a0 = 1f + alpha
            b0 = ((1f + cosW) * 0.5f) / a0
            b1 = -(1f + cosW) / a0
            b2 = b0
            a1 = (-2f * cosW) / a0
            a2 = (1f - alpha) / a0
            active = true
        }

        fun processLeft(x: Float): Float {
            if (!active) return x
            val y = b0 * x + z1L
            z1L = (b1 * x - a1 * y + z2L).let { if (abs(it) < 1e-18f) 0f else it }
            z2L = (b2 * x - a2 * y).let { if (abs(it) < 1e-18f) 0f else it }
            return y
        }

        fun processRight(x: Float): Float {
            if (!active) return x
            val y = b0 * x + z1R
            z1R = (b1 * x - a1 * y + z2R).let { if (abs(it) < 1e-18f) 0f else it }
            z2R = (b2 * x - a2 * y).let { if (abs(it) < 1e-18f) 0f else it }
            return y
        }
    }

    @Volatile
    private var params = DspParams()
    private var appliedVersion = -1L

    @Volatile
    var currentPcmRms: Float = 0f
        private set

    @Volatile
    var lastPcmUpdateMs: Long = 0L
        private set

    private var sampleRateHz = 44_100f
    private var channelCount = 2

    private val subFilter = Biquad()
    private val bassFilter = Biquad()
    private val midFilter = Biquad()
    private val midHighFilter = Biquad()
    private val highFilter = Biquad()
    private val sweepFilter = Biquad()
    private val lowCutFilter = Biquad()
    private val highCutFilter = Biquad()
    private val graphicEqFilters = Array(14) { Biquad() }

    private var delayBufferL = FloatArray(0)
    private var delayBufferR = FloatArray(0)
    private var delayWriteIdx = 0
    private var reverbDampL = 0f
    private var reverbDampR = 0f
    private var flangerPhase = 0f

    fun updateParams(newParams: DspParams) {
        params = newParams
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT ||
            inputAudioFormat.channelCount !in 1..2 ||
            inputAudioFormat.sampleRate <= 0
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate.toFloat()
        channelCount = inputAudioFormat.channelCount
        val bufferSize = inputAudioFormat.sampleRate.coerceIn(8_000, 96_000)
        if (delayBufferL.size != bufferSize) {
            delayBufferL = FloatArray(bufferSize)
            delayBufferR = FloatArray(bufferSize)
        } else {
            delayBufferL.fill(0f)
            delayBufferR.fill(0f)
        }
        delayWriteIdx = 0
        appliedVersion = -1L
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val p = params
        if (p.version != appliedVersion) {
            recomputeBiquads(p)
            appliedVersion = p.version
        }

        val out = replaceOutputBuffer(remaining)
        inputBuffer.order(ByteOrder.nativeOrder())
        out.order(ByteOrder.nativeOrder())

        val bytesPerFrame = channelCount * 2
        val frameCount = remaining / bytesPerFrame
        if (frameCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            out.flip()
            return
        }

        val delayLen = delayBufferL.size
        val echoDelaySamples = if (delayLen > 128) {
            ((0.09f + p.echoDelayRatio * 0.42f) * sampleRateHz).toInt().coerceIn(64, delayLen - 2)
        } else 0
        val revTap1L = if (delayLen > 4096) (0.037f * sampleRateHz).toInt().coerceIn(64, delayLen - 2) else 0
        val revTap1R = if (delayLen > 4096) (0.053f * sampleRateHz).toInt().coerceIn(64, delayLen - 2) else 0
        val revTap2L = if (delayLen > 8192) (0.089f * sampleRateHz).toInt().coerceIn(64, delayLen - 2) else 0
        val revTap2R = if (delayLen > 8192) (0.113f * sampleRateHz).toInt().coerceIn(64, delayLen - 2) else 0
        val flangerInc = (0.35f + p.flangerRate * 2.4f) / sampleRateHz

        var sumSq = 0.0
        for (i in 0 until frameCount) {
            var l = inputBuffer.getShort() / 32768f
            var r = if (channelCount == 2) inputBuffer.getShort() / 32768f else l

            l = lowCutFilter.processLeft(l)
            l = subFilter.processLeft(l)
            l = bassFilter.processLeft(l)
            l = midFilter.processLeft(l)
            l = midHighFilter.processLeft(l)
            l = highFilter.processLeft(l)
            for (b in graphicEqFilters.indices) {
                val f = graphicEqFilters[b]
                if (f.active) l = f.processLeft(l)
            }
            l = highCutFilter.processLeft(l)
            l = sweepFilter.processLeft(l)

            if (channelCount == 2) {
                r = lowCutFilter.processRight(r)
                r = subFilter.processRight(r)
                r = bassFilter.processRight(r)
                r = midFilter.processRight(r)
                r = midHighFilter.processRight(r)
                r = highFilter.processRight(r)
                for (b in graphicEqFilters.indices) {
                    val f = graphicEqFilters[b]
                    if (f.active) r = f.processRight(r)
                }
                r = highCutFilter.processRight(r)
                r = sweepFilter.processRight(r)
            } else {
                r = l
            }

            if (channelCount == 2 && p.stereoWidth > 0.01f) {
                val mid = 0.5f * (l + r)
                val side = 0.5f * (l - r) * (1f + p.stereoWidth * 0.85f)
                l = mid + side
                r = mid - side
            }

            if (delayLen > 128 && (p.echoWet > 0.01f || p.reverbWet > 0.01f || p.flangerWet > 0.01f)) {
                var wetL = 0f
                var wetR = 0f
                var fbL = 0f
                var fbR = 0f

                if (p.echoWet > 0.01f && echoDelaySamples > 0) {
                    val idx = (delayWriteIdx - echoDelaySamples + delayLen) % delayLen
                    val dL = delayBufferL[idx]
                    val dR = delayBufferR[idx]
                    wetL += dL * p.echoWet * 0.72f
                    wetR += dR * p.echoWet * 0.72f
                    fbL += dL * 0.42f
                    fbR += dR * 0.42f
                }

                if (p.reverbWet > 0.01f && revTap1L > 0) {
                    val t1L = delayBufferL[(delayWriteIdx - revTap1L + delayLen) % delayLen]
                    val t1R = delayBufferR[(delayWriteIdx - revTap1R + delayLen) % delayLen]
                    val t2L = if (revTap2L > 0) delayBufferL[(delayWriteIdx - revTap2L + delayLen) % delayLen] else 0f
                    val t2R = if (revTap2R > 0) delayBufferR[(delayWriteIdx - revTap2R + delayLen) % delayLen] else 0f
                    reverbDampL = reverbDampL * 0.55f + (t1L * 0.55f + t2R * 0.45f) * 0.45f
                    reverbDampR = reverbDampR * 0.55f + (t1R * 0.55f + t2L * 0.45f) * 0.45f
                    wetL += reverbDampL * p.reverbWet * 0.82f
                    wetR += reverbDampR * p.reverbWet * 0.82f
                    fbL += reverbDampR * 0.36f
                    fbR += reverbDampL * 0.36f
                }

                if (p.flangerWet > 0.01f) {
                    flangerPhase += flangerInc
                    if (flangerPhase >= 1f) flangerPhase -= 1f
                    val lfo = 0.5f + 0.5f * sin(2f * PI.toFloat() * flangerPhase)
                    val flDelay = ((0.0015f + lfo * 0.006f) * sampleRateHz).toInt().coerceIn(4, delayLen - 2)
                    val fIdx = (delayWriteIdx - flDelay + delayLen) % delayLen
                    val fL = delayBufferL[fIdx]
                    val fR = delayBufferR[fIdx]
                    wetL += fL * p.flangerWet * 0.65f
                    wetR += fR * p.flangerWet * 0.65f
                    fbL += fL * 0.28f
                    fbR += fR * 0.28f
                }

                delayBufferL[delayWriteIdx] = (l + fbL).coerceIn(-1.2f, 1.2f)
                delayBufferR[delayWriteIdx] = (r + fbR).coerceIn(-1.2f, 1.2f)
                delayWriteIdx = (delayWriteIdx + 1) % delayLen

                l += wetL
                r += wetR
            }

            if (p.limiterEnabled) {
                l = softLimit(l)
                r = softLimit(r)
            } else {
                l = l.coerceIn(-1f, 1f)
                r = r.coerceIn(-1f, 1f)
            }

            sumSq += 0.5 * (l * l + r * r)

            out.putShort((l * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
            if (channelCount == 2) {
                out.putShort((r * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
            }
        }

        val rms = sqrt(sumSq / frameCount).toFloat().coerceIn(0f, 1f)
        currentPcmRms = (rms * 1.45f).coerceIn(0f, 1f)
        lastPcmUpdateMs = System.currentTimeMillis()

        out.flip()
    }

    override fun onFlush() {
        subFilter.resetState()
        bassFilter.resetState()
        midFilter.resetState()
        midHighFilter.resetState()
        highFilter.resetState()
        sweepFilter.resetState()
        lowCutFilter.resetState()
        highCutFilter.resetState()
        for (f in graphicEqFilters) f.resetState()
        if (delayBufferL.isNotEmpty()) {
            delayBufferL.fill(0f)
            delayBufferR.fill(0f)
        }
        delayWriteIdx = 0
        reverbDampL = 0f
        reverbDampR = 0f
        currentPcmRms = 0f
    }

    override fun onReset() {
        onFlush()
        delayBufferL = FloatArray(0)
        delayBufferR = FloatArray(0)
    }

    private fun recomputeBiquads(p: DspParams) {
        subFilter.setLowShelf(sampleRateHz, 68f, p.subBassDb)
        bassFilter.setPeaking(sampleRateHz, 150f, 0.9f, p.bassDb)
        midFilter.setPeaking(sampleRateHz, 900f, 0.9f, p.midDb)
        midHighFilter.setPeaking(sampleRateHz, 3200f, 0.9f, p.midHighDb)
        highFilter.setHighShelf(sampleRateHz, 8500f, p.highDb)

        for (i in graphicEqFilters.indices) {
            val db = p.graphicEq14Db.getOrElse(i) { 0f }
            val freq = GRAPHIC_EQ_14_FREQS_HZ[i]
            when (i) {
                0 -> graphicEqFilters[i].setLowShelf(sampleRateHz, freq.coerceAtLeast(28f), db)
                graphicEqFilters.lastIndex -> graphicEqFilters[i].setHighShelf(sampleRateHz, freq.coerceAtMost(sampleRateHz * 0.40f), db)
                else -> graphicEqFilters[i].setPeaking(sampleRateHz, freq, 2.2f, db)
            }
        }

        if (p.lowCutHz > 25f) {
            lowCutFilter.setHighPass(sampleRateHz, p.lowCutHz, 0.75f)
        } else {
            lowCutFilter.setBypass()
        }

        if (p.highCutHz < 17_500f) {
            highCutFilter.setLowPass(sampleRateHz, p.highCutHz, 0.75f)
        } else {
            highCutFilter.setBypass()
        }

        when {
            p.lpFxCutoffRatio < 0.96f -> {
                val freq = 180f * exp(p.lpFxCutoffRatio * 4.5f)
                sweepFilter.setLowPass(sampleRateHz, freq, 0.75f + p.lpFxResonance * 2.2f)
            }
            p.djFilter < -0.02f -> {
                val t = (1f - abs(p.djFilter)).coerceIn(0.05f, 1f)
                val freq = 180f * exp(t * 4.55f)
                sweepFilter.setLowPass(sampleRateHz, freq, 0.85f + abs(p.djFilter) * 1.1f)
            }
            p.djFilter > 0.02f -> {
                val t = p.djFilter.coerceIn(0f, 1f)
                val freq = 35f * exp(t * 4.85f)
                sweepFilter.setHighPass(sampleRateHz, freq, 0.85f + t * 1.1f)
            }
            else -> sweepFilter.setBypass()
        }
    }

    companion object {
        fun softLimit(sample: Float): Float {
            val a = abs(sample)
            if (a <= 0.78f) return sample
            val excess = a - 0.78f
            val shaped = 0.78f + (excess / (1f + excess * 4.5f)) * 0.22f
            return if (sample >= 0f) shaped.coerceAtMost(0.995f) else (-shaped).coerceAtLeast(-0.995f)
        }

        fun buildParams(
            version: Long,
            deckState: DeckUiState,
            masterDsp: MasterDspState
        ): DspParams {
            val eqSub = (deckState.eqSubBass - 0.5f) * 2f
            val subLevelExtra = (deckState.subBassLevel - 0.5f) * 2f
            val eqLow = (deckState.eqLow - 0.5f) * 2f
            val eqMid = (deckState.eqMid - 0.5f) * 2f
            val eqMidHigh = (deckState.eqMidHigh - 0.5f) * 2f
            val eqHigh = (deckState.eqHigh - 0.5f) * 2f
            val filter = (deckState.filter - 0.5f) * 2f
            val sweepDelta = (deckState.sweepKnob - 0.5f) * 2f
            val combinedFilter = (filter + sweepDelta).coerceIn(-1f, 1f)

            val masterBands = masterDsp.eqBands
            fun masterBand(idx: Int): Float = masterBands.getOrElse(idx) { 0f } * 7.5f

            val subBassDb = (eqSub * 8f + subLevelExtra * 6f + masterBand(0) * 0.85f + masterDsp.bassBoost.coerceIn(0f, 1f) * 6.5f)
                .coerceIn(-14f, 14f)
            val bassDb = (eqLow * 9f + masterBand(1) * 0.85f + masterDsp.bassBoost.coerceIn(0f, 1f) * 3.5f)
                .coerceIn(-14f, 14f)
            val midDb = (eqMid * 9f + masterBand(2)).coerceIn(-14f, 14f)
            val midHighDb = (eqMidHigh * 9f + masterBand(3)).coerceIn(-14f, 14f)
            val highDb = (eqHigh * 9f + masterBand(4)).coerceIn(-14f, 14f)

            val graphicEq14Db = if (deckState.graphicEqEnabled) {
                List(14) { i ->
                    ((deckState.graphicEq14.getOrElse(i) { 0.5f } - 0.5f) * 24f).coerceIn(-12f, 12f)
                }
            } else {
                List(14) { 0f }
            }
            val lowCutHz = if (deckState.lowCut > 0.03f) {
                25f * exp(deckState.lowCut.coerceIn(0f, 1f) * 3.0f)
            } else 0f
            val highCutHz = if (deckState.highCut < 0.97f) {
                18_000f * exp(-(1f - deckState.highCut.coerceIn(0f, 1f)) * 2.4f)
            } else 20_000f

            val fxWet = deckState.fxWetDry.coerceIn(0f, 1f)
            val fxDepth = deckState.fxDepth.coerceIn(0f, 1f)
            val fxRate = deckState.fxRate.coerceIn(0f, 1f)
            val xyX = if (abs(deckState.xyX - 0.5f) > 0.03f) deckState.xyX.coerceIn(0f, 1f) else fxRate
            val xyY = maxOf(
                if (abs(deckState.xyY - 0.5f) > 0.03f) deckState.xyY.coerceIn(0f, 1f) else 0f,
                fxWet * (0.4f + fxDepth * 0.6f)
            ).coerceIn(0f, 1f)
            val fxEngaged = deckState.isShiftLocked ||
                abs(deckState.xyX - 0.5f) > 0.03f ||
                abs(deckState.xyY - 0.5f) > 0.03f ||
                fxWet > 0.03f

            val echoWet = if (fxEngaged && deckState.selectedFx == FxType.ECHO) xyY else 0f
            val flangerWet = if (fxEngaged && deckState.selectedFx == FxType.FLANGER) xyY else 0f
            val fxReverb = if (fxEngaged && deckState.selectedFx == FxType.REVERB) xyY else 0f
            val reverbWet = maxOf(masterDsp.reverbLevel.coerceIn(0f, 1f), fxReverb).coerceIn(0f, 1f)
            val lpCutoff = if (fxEngaged && deckState.selectedFx == FxType.LOW_PASS) {
                (0.10f + xyX * 0.85f).coerceIn(0.08f, 1f)
            } else 1f
            val lpResonance = if (fxEngaged && deckState.selectedFx == FxType.LOW_PASS) xyY else 0f

            return DspParams(
                version = version,
                subBassDb = subBassDb,
                bassDb = bassDb,
                midDb = midDb,
                midHighDb = midHighDb,
                highDb = highDb,
                graphicEq14Db = graphicEq14Db,
                lowCutHz = lowCutHz,
                highCutHz = highCutHz,
                djFilter = combinedFilter,
                stereoWidth = masterDsp.virtualizer.coerceIn(0f, 1f),
                echoWet = echoWet,
                echoDelayRatio = xyX,
                reverbWet = reverbWet,
                flangerWet = flangerWet,
                flangerRate = xyX,
                lpFxCutoffRatio = lpCutoff,
                lpFxResonance = lpResonance,
                limiterEnabled = masterDsp.limiterEnabled
            )
        }
    }
}
