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
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.GlowingNeonJogWheel
import com.example.ui.components.GlowingSineWaveBanner
import com.example.ui.components.LedStripFader
import com.example.ui.components.LedVuMeter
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
 * Skin 5: Cyber Wave Dual-Deck
 * Top full-width flowing neon sine wave + parallel dual waveforms (`A` cyan left, `B` orange right),
 * compact circular digital jog rings paired with 6 vertical LED strip faders (`GAIN`, `HIGH`,
 * `MID`, `BASS`, `SUB-BASS`, `FILTER`), XY pad, 8 pads, and a curved arc crossfader at bottom center.
 */
@Composable
fun CyberWaveMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val countA = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
        uiState.remoteCatalogTracks.isNotEmpty()
    ) uiState.remoteCatalogTracks.size else uiState.localTracks.size
    val countB = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
        uiState.remoteCatalogTracks.isNotEmpty()
    ) uiState.remoteCatalogTracks.size else uiState.localTracks.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 5.dp)
            .testTag("skin_cyber_wave_dual"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Top Dual Headers + Full-width Flowing Neon Sine Wave & Parallel Waveforms
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwipeableSkinTrackHeader(
                    deckId = DeckId.A,
                    title = uiState.deckA.track?.title,
                    isRemoteTrack = uiState.deckA.track?.isRemote == true,
                    isDownloadedOffline = uiState.deckA.track?.isDownloadedOffline == true,
                    trackIndex = uiState.deckA.trackIndex,
                    libraryCount = countA,
                    positionMs = uiState.deckA.positionMs,
                    durationMs = uiState.deckA.durationMs,
                    accent = DeckACyan,
                    deckTag = "deck_a",
                    onTapHeader = { viewModel.setTrackPickerDeck(DeckId.A) },
                    onSwipeTrack = { viewModel.switchTrack(DeckId.A, it) },
                    hasVideoLoaded = uiState.deckA.hasVideoLoaded,
                    isVideoViewportVisible = uiState.deckA.showEmbeddedVideo,
                    onOpenVideoPicker = {
                        viewModel.openDeckMediaPicker(
                            DeckId.A,
                            if (uiState.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                            else MediaPickerTab.PHONE_VIDEOS
                        )
                    },
                    onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.A) },
                    modifier = Modifier.weight(1f)
                )
                SwipeableSkinTrackHeader(
                    deckId = DeckId.B,
                    title = uiState.deckB.track?.title,
                    isRemoteTrack = uiState.deckB.track?.isRemote == true,
                    isDownloadedOffline = uiState.deckB.track?.isDownloadedOffline == true,
                    trackIndex = uiState.deckB.trackIndex,
                    libraryCount = countB,
                    positionMs = uiState.deckB.positionMs,
                    durationMs = uiState.deckB.durationMs,
                    accent = DeckBCrimson,
                    deckTag = "deck_b",
                    onTapHeader = { viewModel.setTrackPickerDeck(DeckId.B) },
                    onSwipeTrack = { viewModel.switchTrack(DeckId.B, it) },
                    hasVideoLoaded = uiState.deckB.hasVideoLoaded,
                    isVideoViewportVisible = uiState.deckB.showEmbeddedVideo,
                    onOpenVideoPicker = {
                        viewModel.openDeckMediaPicker(
                            DeckId.B,
                            if (uiState.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                            else MediaPickerTab.PHONE_VIDEOS
                        )
                    },
                    onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.B) },
                    modifier = Modifier.weight(1f)
                )
            }

            GlowingSineWaveBanner(
                isPlayingA = uiState.deckA.isPlaying,
                isPlayingB = uiState.deckB.isPlaying,
                vuA = uiState.deckA.vuLevel,
                vuB = uiState.deckB.vuLevel,
                waveformA = uiState.deckA.track?.waveform.orEmpty(),
                waveformB = uiState.deckB.track?.waveform.orEmpty(),
                progressA = uiState.deckA.progressFraction,
                progressB = uiState.deckB.progressFraction,
                modifier = Modifier.height(52.dp)
            )
        }

        // Main 3-column lower console
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CyberWaveDeckColumn(
                deck = uiState.deckA,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
                viewModel = viewModel,
                modifier = Modifier.weight(0.37f)
            )

            CyberWaveCenterConsole(
                uiState = uiState,
                viewModel = viewModel,
                modifier = Modifier.weight(0.26f)
            )

            CyberWaveDeckColumn(
                deck = uiState.deckB,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
                viewModel = viewModel,
                modifier = Modifier.weight(0.37f)
            )
        }
    }
}

@Composable
private fun CyberWaveDeckColumn(
    deck: DeckUiState,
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
        // Upper section: 6 Vertical LED Strip Faders + Circular Digital Jog Ring
        Row(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val faderWeight = if (deck.showEmbeddedVideo) 0.62f else 0.64f
            val mediaWeight = if (deck.showEmbeddedVideo) 0.38f else 0.36f
            if (!isDeckA) {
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
                        modifier = Modifier.weight(mediaWeight).fillMaxHeight()
                    )
                } else {
                    GlowingNeonJogWheel(
                        deckId = deck.deckId,
                        isPlaying = deck.isPlaying,
                        isScratching = deck.isScratching,
                        progressFraction = deck.progressFraction,
                        effectiveBpm = effectiveBpm,
                        accentColor = accent,
                        centerPrimaryText = formatTimeMs(deck.positionMs),
                        centerSecondaryText = if (deck.isLoopActive) "LOOP ${deck.loopBeats}" else "${effectiveBpm.roundToInt()}",
                        onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                        onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                        onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                        modifier = Modifier.weight(mediaWeight).fillMaxHeight()
                    )
                }
            }

            Row(
                modifier = Modifier.weight(faderWeight).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                LedStripFader(deck.gain, 0.7f, { viewModel.setDeckGain(deck.deckId, it) }, accent, "GAIN", null, false, "Gain", Modifier.weight(1f).fillMaxHeight())
                LedStripFader(deck.eqHigh, 0.5f, { viewModel.setDeckEqHigh(deck.deckId, it) }, accent, "HIGH", null, true, "High", Modifier.weight(1f).fillMaxHeight())
                LedStripFader(deck.eqMid, 0.5f, { viewModel.setDeckEqMid(deck.deckId, it) }, accent, "MID", null, true, "Mid", Modifier.weight(1f).fillMaxHeight())
                LedStripFader(deck.eqLow, 0.5f, { viewModel.setDeckEqLow(deck.deckId, it) }, accent, "BASS", null, true, "Bass", Modifier.weight(1f).fillMaxHeight())
                LedStripFader(deck.eqSubBass, 0.5f, { viewModel.setDeckEqSubBass(deck.deckId, it) }, accent, "SUB", null, true, "Sub-Bass", Modifier.weight(1f).fillMaxHeight())
                LedStripFader(deck.filter, 0.5f, { viewModel.setDeckFilter(deck.deckId, it) }, filterAccent, "FLT", null, true, "Filter", Modifier.weight(1f).fillMaxHeight())
            }

            if (isDeckA) {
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
                        modifier = Modifier.weight(mediaWeight).fillMaxHeight()
                    )
                } else {
                    GlowingNeonJogWheel(
                        deckId = deck.deckId,
                        isPlaying = deck.isPlaying,
                        isScratching = deck.isScratching,
                        progressFraction = deck.progressFraction,
                        effectiveBpm = effectiveBpm,
                        accentColor = accent,
                        centerPrimaryText = formatTimeMs(deck.positionMs),
                        centerSecondaryText = if (deck.isLoopActive) "LOOP ${deck.loopBeats}" else "${effectiveBpm.roundToInt()}",
                        onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                        onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                        onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                        modifier = Modifier.weight(mediaWeight).fillMaxHeight()
                    )
                }
            }
        }

        // Middle section: Pitch Slider + 8 Performance Pads + XY Pad
        val pads = listOf(
            PadAction.HOT_CUE, PadAction.LOOP, PadAction.ROLL, PadAction.SAMPLER,
            PadAction.FX_1, PadAction.FX_2, PadAction.FX_3, PadAction.FX_4
        )
        Row(
            modifier = Modifier
                .weight(0.28f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isDeckA) {
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    modifier = Modifier.width(34.dp).fillMaxHeight()
                )
            }
            Column(
                modifier = Modifier.weight(0.66f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (r in 0..1) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (c in 0..3) {
                            val idx = r * 4 + c
                            val act = pads[idx]
                            TactilePerformancePad(
                                label = act.label,
                                active = deck.activePadIndex == idx,
                                accentColor = accent,
                                tag = "${deckTag}_cyber_pad_$idx",
                                onClick = { viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
            XyFxPad(
                x = deck.xyX,
                y = deck.xyY,
                selectedFx = deck.selectedFx,
                isShiftLocked = deck.isShiftLocked,
                accentColor = accent,
                deckLabel = deckLabel,
                onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
                onRelease = { viewModel.onXyPadRelease(deck.deckId) },
                modifier = Modifier.weight(0.34f).fillMaxHeight()
            )
            if (!isDeckA) {
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    modifier = Modifier.width(34.dp).fillMaxHeight()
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
private fun CyberWaveCenterConsole(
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
        // Digital BPM Module
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, DeckACyan.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${uiState.masterBpm.roundToInt()}",
                color = DeckACyan,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.clickable { viewModel.tapTempo() }
            )
            Text("BPM · TAP", color = TextMuted, fontFamily = MonoFontFamily, fontSize = 7.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleControlSurface)
                        .clickable { viewModel.tapTempo() }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("TAP", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                        .border(0.8.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable { viewModel.toggleKeyLock() }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen, null, tint = if (uiState.keyLockEnabled) DeckACyan else TextMuted, modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.key_lock_label), color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary, fontSize = 7.5.sp)
                    }
                }
            }
        }

        // Tall Stereo VU Meters + Channel Faders
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LedVuMeter(uiState.deckA.vuLevel, uiState.deckA.vuPeak, segments = 18, modifier = Modifier.padding(vertical = 4.dp))
            Spacer(modifier = Modifier.width(3.dp))
            VerticalChannelFader(uiState.deckA.volume, { viewModel.setDeckVolume(DeckId.A, it) }, DeckACyan, uiState.deckA.volume <= 0.001f, "Deck A volume", Modifier.weight(1f).fillMaxHeight())
            VerticalChannelFader(uiState.deckB.volume, { viewModel.setDeckVolume(DeckId.B, it) }, DeckBCrimson, uiState.deckB.volume <= 0.001f, "Deck B volume", Modifier.weight(1f).fillMaxHeight())
            Spacer(modifier = Modifier.width(3.dp))
            LedVuMeter(uiState.deckB.vuLevel, uiState.deckB.vuPeak, segments = 18, modifier = Modifier.padding(vertical = 4.dp))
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
