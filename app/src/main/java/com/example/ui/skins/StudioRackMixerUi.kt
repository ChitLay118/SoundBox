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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.model.PadAction
import com.example.model.DeckMediaMode
import com.example.model.MediaPickerTab
import com.example.ui.components.DualLayerSpectrumWaveform
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.HorizontalCrossfader
import com.example.ui.components.LedStripFader
import com.example.ui.components.ProDualVuMeterBlock
import com.example.ui.components.RotaryKnob
import com.example.ui.components.SkinTransportRow
import com.example.ui.components.SwipeableSkinTrackHeader
import com.example.ui.components.TactilePerformancePad
import com.example.ui.components.VerticalChannelFader
import com.example.ui.components.VerticalPitchSlider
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
 * Skin 4: Studio Club Rack 6-Band
 * High-density pro studio layout featuring dual waveform + spectrum analyzer, 6 vertical LED
 * strip faders per deck (GAIN, HIGH, MID-HIGH, MID, LOW/BASS, FILTER), 4 dedicated FX strip
 * faders (DEPTH, RATE, BEAT, WET/DRY), 8 performance pads, XY pad, and center digital BPM +
 * rotary master/cue controls + dual stereo LED VU meters with dB scale (`CLIP` to `-inf`).
 */
@Composable
fun StudioRackMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 5.dp, end = 5.dp, top = 4.dp, bottom = 5.dp)
            .testTag("skin_studio_club_rack"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StudioRackDeckPanel(
            deck = uiState.deckA,
            libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            viewModel = viewModel,
            modifier = Modifier.weight(0.365f)
        )

        StudioRackCenterConsole(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(0.27f)
        )

        StudioRackDeckPanel(
            deck = uiState.deckB,
            libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            viewModel = viewModel,
            modifier = Modifier.weight(0.365f)
        )
    }
}

@Composable
private fun StudioRackDeckPanel(
    deck: DeckUiState,
    libraryCount: Int,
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
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(ConsoleElevatedCard, ConsoleDeckSurface)))
            .border(1.dp, if (deck.isPlaying) accent.copy(alpha = 0.58f) else ConsoleBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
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
                .height(40.dp)
        )

        // Upper Rack: Outer Pitch/Tempo + 6 vertical EQ strip faders (GAIN, HIGH, MID-HIGH, MID, LOW/BASS, FILTER)
        Row(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isDeckA) {
                PitchColWithBend(deck, accent, viewModel, Modifier.weight(0.95f).fillMaxHeight())
            }
            LedStripFader(deck.gain, 0.7f, { viewModel.setDeckGain(deck.deckId, it) }, accent, "GAIN", null, false, "Gain", Modifier.weight(1f).fillMaxHeight())
            LedStripFader(deck.eqHigh, 0.5f, { viewModel.setDeckEqHigh(deck.deckId, it) }, accent, "HIGH", null, true, "High", Modifier.weight(1f).fillMaxHeight())
            LedStripFader(deck.eqMidHigh, 0.5f, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, accent, "M-HI", null, true, "Mid High", Modifier.weight(1f).fillMaxHeight())
            LedStripFader(deck.eqMid, 0.5f, { viewModel.setDeckEqMid(deck.deckId, it) }, accent, "MID", null, true, "Mid", Modifier.weight(1f).fillMaxHeight())
            LedStripFader(deck.eqLow, 0.5f, { viewModel.setDeckEqLow(deck.deckId, it) }, accent, "BASS", null, true, "Bass", Modifier.weight(1f).fillMaxHeight())
            LedStripFader(deck.filter, 0.5f, { viewModel.setDeckFilter(deck.deckId, it) }, filterAccent, "FLT", null, true, "Filter", Modifier.weight(1f).fillMaxHeight())
            if (!isDeckA) {
                PitchColWithBend(deck, accent, viewModel, Modifier.weight(0.95f).fillMaxHeight())
            }
        }

        // Lower Rack: 4 FX Strip Faders + 8 Pads + XY Pad
        val pads = listOf(
            PadAction.HOT_CUE, PadAction.AUTO_LOOP, PadAction.ROLL, PadAction.SAMPLER,
            PadAction.BEAT_JUMP, PadAction.SLICER, PadAction.FX_SELECT, PadAction.KEY_SHIFT
        )
        Row(
            modifier = Modifier
                .weight(0.37f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(if (deck.showEmbeddedVideo) 0.58f else 0.68f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // 4 dedicated FX strip faders (DEPTH, RATE, BEAT, WET/DRY)
                Row(
                    modifier = Modifier.weight(0.54f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    LedStripFader(deck.fxDepth, 0.5f, { viewModel.setDeckFxDepth(deck.deckId, it) }, accent, "DEPTH", null, false, "FX Depth", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.fxRate, 0.5f, { viewModel.setDeckFxRate(deck.deckId, it) }, accent, "RATE", null, false, "FX Rate", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.fxBeat, 0.5f, { viewModel.setDeckFxBeat(deck.deckId, it) }, accent, "BEAT", null, false, "FX Beat", Modifier.weight(1f).fillMaxHeight())
                    LedStripFader(deck.fxWetDry, 0f, { viewModel.setDeckFxWetDry(deck.deckId, it) }, filterAccent, "WET", null, false, "FX Wet/Dry", Modifier.weight(1f).fillMaxHeight())
                }
                // 8 performance pads
                Column(
                    modifier = Modifier.weight(0.46f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (r in 0..1) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (c in 0..3) {
                                val idx = r * 4 + c
                                val act = pads[idx]
                                TactilePerformancePad(
                                    label = act.label,
                                    active = deck.activePadIndex == idx,
                                    accentColor = accent,
                                    tag = "${deckTag}_rack_pad_$idx",
                                    onClick = { viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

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
                    compactOverlay = true,
                    modifier = Modifier.weight(0.42f).fillMaxHeight()
                )
            } else {
                XyFxPad(
                    x = deck.xyX,
                    y = deck.xyY,
                    selectedFx = deck.selectedFx,
                    isShiftLocked = deck.isShiftLocked,
                    accentColor = accent,
                    deckLabel = deckLabel,
                    onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
                    onRelease = { viewModel.onXyPadRelease(deck.deckId) },
                    modifier = Modifier.weight(0.32f).fillMaxHeight()
                )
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
private fun PitchColWithBend(
    deck: DeckUiState,
    accent: Color,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        VerticalPitchSlider(
            pitchPercent = deck.pitchPercent,
            onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
            accentColor = accent,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(ConsoleControlSurface)
                    .clickable { viewModel.stepDeckPitchPercent(deck.deckId, -0.01f) },
                contentAlignment = Alignment.Center
            ) {
                Text("-", color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 9.sp)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(ConsoleControlSurface)
                    .clickable { viewModel.stepDeckPitchPercent(deck.deckId, 0.01f) },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun StudioRackCenterConsole(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(ConsoleCenterTop, ConsoleCenterBottom)))
            .border(1.dp, ConsoleBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Digital 140 BPM display + TAP + Key Lock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${uiState.masterBpm.roundToInt()} BPM",
                color = DeckACyan,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { viewModel.tapTempo() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleControlSurface)
                        .clickable { viewModel.tapTempo() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("TAP", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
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
        }

        // Master + Cue Mix rotary knobs strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob(uiState.masterVolume, { viewModel.setMasterVolume(it) }, DeckACyan, "MASTER", null, true, 28.dp, "Master Volume")
            RotaryKnob(uiState.cueMix, { viewModel.setCueMix(it) }, FilterAmber, "CUE MIX", null, true, 28.dp, "Cue Mix")
        }

        // Dual Channel Faders + Tall Stereo dB VU Meters (`CLIP` to `-inf`)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProDualVuMeterBlock(
                levelA = uiState.deckA.vuLevel,
                peakA = uiState.deckA.vuPeak,
                levelB = uiState.deckA.vuLevel * 0.96f,
                peakB = uiState.deckA.vuPeak,
                showDbScale = false,
                modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp)
            )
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
            ProDualVuMeterBlock(
                levelA = uiState.deckB.vuLevel * 0.96f,
                peakA = uiState.deckB.vuPeak,
                levelB = uiState.deckB.vuLevel,
                peakB = uiState.deckB.vuPeak,
                showDbScale = false,
                modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("A", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            HorizontalCrossfader(
                value = uiState.crossfader,
                onValueChange = { viewModel.setCrossfader(it) },
                accessibilityLabel = "Crossfader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Text("B", color = DeckBCrimson, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}
