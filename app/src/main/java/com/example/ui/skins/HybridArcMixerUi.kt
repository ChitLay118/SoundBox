package com.example.ui.skins

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.MediaPickerTab
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.model.PadAction
import com.example.model.formatTimeMs
import com.example.ui.components.CurvedArcCrossfader
import com.example.ui.components.DualLayerSpectrumWaveform
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.GlowingNeonJogWheel
import com.example.ui.components.LedStripFader
import com.example.ui.components.ProDualVuMeterBlock
import com.example.ui.components.RotaryKnob
import com.example.ui.components.SkinTransportRow
import com.example.ui.components.SwipeableSkinTrackHeader
import com.example.ui.components.TactilePerformancePad
import com.example.ui.components.VerticalChannelFader
import com.example.ui.components.XyFxPad
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCenterBottom
import com.example.ui.theme.ConsoleCenterTop
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.FilterCoral
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MixerViewModel
import kotlin.math.roundToInt

/**
 * Skin 6: Hybrid Pad & Arc Console
 * Asymmetric pro-performance layout combining large neon waveform + spectrum display, 6 vertical
 * LED faders on outer sides, compact glowing jog wheel + XY pad + 8 performance pads in the inner
 * zone, and wide center dual-channel LED faders with curved arc crossfader.
 */
@Composable
fun HybridArcMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 5.dp)
            .testTag("skin_hybrid_pad_arc"),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        HybridArcDeckPanel(
            deck = uiState.deckA,
            libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
            viewModel = viewModel,
            modifier = Modifier.weight(0.365f)
        )

        HybridArcCenterConsole(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(0.27f)
        )

        HybridArcDeckPanel(
            deck = uiState.deckB,
            libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
            viewModel = viewModel,
            modifier = Modifier.weight(0.365f)
        )
    }
}

@Composable
private fun HybridArcDeckPanel(
    deck: DeckUiState,
    libraryCount: Int,
    effectiveBpm: Float,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val isDeckA = deck.deckId == DeckId.A
    val accent = if (isDeckA) DeckACyan else DeckBCrimson
    val filterAccent = if (isDeckA) FilterAmber else FilterCoral
    val deckTag = if (isDeckA) "deck_a" else "deck_b"
    val deckLabel = if (isDeckA) "Deck A" else "Deck B"

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(ConsoleElevatedCard, ConsoleDeckSurface)))
            .border(1.dp, if (deck.isPlaying) accent.copy(alpha = 0.58f) else ConsoleBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SwipeableSkinTrackHeader(
            deckId = deck.deckId,
            title = deck.track?.title,
            isRemoteTrack = deck.track?.isRemote == true,
            isDownloadedOffline = deck.track?.isDownloadedOffline == true,
            trackIndex = deck.trackIndex,
            libraryCount = libraryCount,
            positionMs = deck.positionMs,
            durationMs = deck.durationMs,
            accent = accent,
            deckTag = deckTag,
            onTapHeader = { viewModel.setTrackPickerDeck(deck.deckId) },
            onSwipeTrack = { viewModel.switchTrack(deck.deckId, it) },
            hasVideoLoaded = deck.hasVideoLoaded,
            isVideoViewportVisible = deck.showEmbeddedVideo,
            onOpenVideoPicker = {
                viewModel.openDeckMediaPicker(
                    deck.deckId,
                    if (deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                    else MediaPickerTab.PHONE_VIDEOS
                )
            },
            onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(deck.deckId) }
        )

        val loopStart = if (deck.durationMs > 0L) (deck.loopStartMs.toFloat() / deck.durationMs).coerceIn(0f, 1f) else 0f
        val loopEnd = if (deck.durationMs > 0L) (deck.loopEndMs.toFloat() / deck.durationMs).coerceIn(0f, 1f) else 0f
        DualLayerSpectrumWaveform(
            waveform = deck.track?.waveform.orEmpty(),
            hasTrack = deck.track != null,
            progressFraction = deck.progressFraction,
            isPlaying = deck.isPlaying,
            vuLevel = deck.vuLevel,
            isLoopActive = deck.isLoopActive,
            loopStartFraction = loopStart,
            loopEndFraction = loopEnd,
            accentColor = accent,
            deckLabel = deckLabel,
            onSeekFraction = { viewModel.seekDeckFraction(deck.deckId, it) },
            onEmptyTap = { viewModel.setTrackPickerDeck(deck.deckId) },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        )

        val pads = listOf(
            PadAction.HOT_CUE, PadAction.LOOP, PadAction.ROLL, PadAction.SAMPLER,
            PadAction.SLICER, PadAction.BEAT_JUMP, PadAction.FX_1, PadAction.FX_2
        )

        // Outer 6 LED Strip Faders | Inner Compact Jog + XY Pad + 8 Performance Pads
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val faderStrip: @Composable (Modifier) -> Unit = { m ->
                Row(modifier = m, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    LedStripFader(deck.gain, 0.7f, { viewModel.setDeckGain(deck.deckId, it) }, accent, "GAIN", null, false, "Gain", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.eqHigh, 0.5f, { viewModel.setDeckEqHigh(deck.deckId, it) }, accent, "HIGH", null, true, "High", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.eqMid, 0.5f, { viewModel.setDeckEqMid(deck.deckId, it) }, accent, "MID", null, true, "Mid", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.eqLow, 0.5f, { viewModel.setDeckEqLow(deck.deckId, it) }, accent, "BASS", null, true, "Bass", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.eqSubBass, 0.5f, { viewModel.setDeckEqSubBass(deck.deckId, it) }, accent, "SUB", null, true, "Sub-Bass", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.filter, 0.5f, { viewModel.setDeckFilter(deck.deckId, it) }, filterAccent, "FLT", null, true, "Filter", Modifier.weight(1f).fillMaxHeight())
                }
            }

            val innerZone: @Composable (Modifier) -> Unit = { m ->
                Column(modifier = m, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (deck.showEmbeddedVideo) {
                        EmbeddedDeckVideoPlayer(
                            deck = deck,
                            exoPlayer = viewModel.exoPlayerFor(deck.deckId),
                            onOpenVideoPicker = {
                                viewModel.openDeckMediaPicker(
                                    deck.deckId,
                                    if (deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                    else MediaPickerTab.PHONE_VIDEOS
                                )
                            },
                            onSwitchToAudioMode = { viewModel.toggleDeckVideoViewport(deck.deckId) },
                            onTogglePlayPause = { viewModel.togglePlayPause(deck.deckId) },
                            modifier = Modifier.weight(0.56f).fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.weight(0.56f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GlowingNeonJogWheel(
                                deckId = deck.deckId,
                                isPlaying = deck.isPlaying,
                                isScratching = deck.isScratching,
                                progressFraction = deck.progressFraction,
                                effectiveBpm = effectiveBpm,
                                accentColor = accent,
                                centerPrimaryText = "${effectiveBpm.roundToInt()}",
                                centerSecondaryText = formatTimeMs(deck.positionMs),
                                onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                                onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                                onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                                modifier = Modifier.weight(0.56f).fillMaxHeight()
                            )
                            XyFxPad(
                                x = deck.xyX,
                                y = deck.xyY,
                                selectedFx = deck.selectedFx,
                                isShiftLocked = deck.isShiftLocked,
                                accentColor = accent,
                                deckLabel = deckLabel,
                                onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
                                onRelease = { viewModel.onXyPadRelease(deck.deckId) },
                                modifier = Modifier.weight(0.44f).fillMaxHeight()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.44f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (r in 0..1) {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (c in 0..3) {
                                    val idx = r * 4 + c
                                    val act = pads[idx]
                                    TactilePerformancePad(
                                        label = act.label,
                                        active = deck.activePadIndex == idx,
                                        accentColor = accent,
                                        tag = "${deckTag}_hybrid_pad_$idx",
                                        onClick = { viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isDeckA) {
                faderStrip(Modifier.weight(0.47f).fillMaxHeight())
                innerZone(Modifier.weight(0.53f).fillMaxHeight())
            } else {
                innerZone(Modifier.weight(0.53f).fillMaxHeight())
                faderStrip(Modifier.weight(0.47f).fillMaxHeight())
            }
        }

        SkinTransportRow(
            isPlaying = deck.isPlaying,
            isSynced = deck.isSynced,
            loopBeats = deck.loopBeats,
            isLoopActive = deck.isLoopActive,
            accentColor = accent,
            deckTag = deckTag,
            showLoopControls = true,
            onPlayPause = { viewModel.togglePlayPause(deck.deckId) },
            onCue = { viewModel.triggerCue(deck.deckId) },
            onSync = { viewModel.toggleSync(deck.deckId) },
            onStepLoop = { viewModel.stepLoopBeats(deck.deckId, it) },
            onToggleLoop = { viewModel.toggleLoop(deck.deckId) }
        )
    }
}

@Composable
private fun HybridArcCenterConsole(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(ConsoleCenterTop, ConsoleCenterBottom)))
            .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.clickable { viewModel.tapTempo() }) {
                Text("${uiState.masterBpm.roundToInt()} BPM", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("TAP TEMPO", color = TextMuted, fontFamily = MonoFontFamily, fontSize = 6.5.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(0.8.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                    .clickable { viewModel.toggleKeyLock() }
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen, null, tint = if (uiState.keyLockEnabled) DeckACyan else TextMuted, modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.key_lock_label), color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary, fontSize = 7.5.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(uiState.masterVolume, { viewModel.setMasterVolume(it) }, DeckACyan, "MASTER", null, true, 28.dp, "Master Volume")
            RotaryKnob(uiState.cueMix, { viewModel.setCueMix(it) }, FilterAmber, "CUE MIX", null, true, 28.dp, "Cue Mix")
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalChannelFader(
                value = uiState.deckA.volume,
                onValueChange = { viewModel.setDeckVolume(DeckId.A, it) },
                accentColor = DeckACyan,
                isMuted = uiState.deckA.volume <= 0.001f,
                accessibilityLabel = "Deck A volume",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ProDualVuMeterBlock(
                levelA = uiState.deckA.vuLevel,
                peakA = uiState.deckA.vuPeak,
                levelB = uiState.deckB.vuLevel,
                peakB = uiState.deckB.vuPeak,
                showDbScale = true,
                modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp)
            )
            VerticalChannelFader(
                value = uiState.deckB.volume,
                onValueChange = { viewModel.setDeckVolume(DeckId.B, it) },
                accentColor = DeckBCrimson,
                isMuted = uiState.deckB.volume <= 0.001f,
                accessibilityLabel = "Deck B volume",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        CurvedArcCrossfader(
            value = uiState.crossfader,
            onValueChange = { viewModel.setCrossfader(it) },
            modifier = Modifier
                .height(38.dp)
                .padding(horizontal = 2.dp)
        )
    }
}
