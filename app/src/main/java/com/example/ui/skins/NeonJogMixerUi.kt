package com.example.ui.skins

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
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
import com.example.model.formatTimeMs
import com.example.model.DeckMediaMode
import com.example.model.MediaPickerTab
import com.example.ui.components.DualLayerSpectrumWaveform
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.GlowingNeonJogWheel
import com.example.ui.components.HorizontalCrossfader
import com.example.ui.components.LedVuMeter
import com.example.ui.components.RotaryKnob
import com.example.ui.components.SkinTransportRow
import com.example.ui.components.SwipeableSkinTrackHeader
import com.example.ui.components.TactilePerformancePad
import com.example.ui.components.VerticalChannelFader
import com.example.ui.components.VerticalPitchSlider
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
import com.example.ui.theme.VuOff
import com.example.viewmodel.MixerViewModel
import kotlin.math.roundToInt

/**
 * Skin 2: Neon Jog & Spectrum Pro
 * Dual glowing neon jog wheels with center BPM/time rings, dual-layer waveform + live FFT
 * spectrum bars, outer vertical Pitch/Tempo sliders, 8 performance pads, and center rotary EQ
 * flanking tall LED VU meters and vertical volume faders.
 */
@Composable
fun NeonJogMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
            .testTag("skin_neon_jog_spectrum"),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        NeonJogDeckPanel(
            deck = uiState.deckA,
            libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
            viewModel = viewModel,
            modifier = Modifier.weight(0.355f)
        )

        NeonJogCenterConsole(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(0.29f)
        )

        NeonJogDeckPanel(
            deck = uiState.deckB,
            libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
            viewModel = viewModel,
            modifier = Modifier.weight(0.355f)
        )
    }
}

@Composable
private fun NeonJogDeckPanel(
    deck: DeckUiState,
    libraryCount: Int,
    effectiveBpm: Float,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val isDeckA = deck.deckId == DeckId.A
    val accent = if (isDeckA) DeckACyan else DeckBCrimson
    val deckTag = if (isDeckA) "deck_a" else "deck_b"
    val deckLabel = if (isDeckA) "Deck A" else "Deck B"
    val panelShape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(panelShape)
            .background(Brush.verticalGradient(listOf(ConsoleElevatedCard, ConsoleDeckSurface)))
            .border(1.dp, if (deck.isPlaying) accent.copy(alpha = 0.6f) else ConsoleBorder, panelShape)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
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
            onSwipeTrack = { delta -> viewModel.switchTrack(deck.deckId, delta) },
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
                .height(48.dp)
                .testTag("${deckTag}_spectrum_waveform")
        )

        val pads = listOf(
            PadAction.HOT_CUE, PadAction.LOOP,
            PadAction.ROLL, PadAction.SAMPLER,
            PadAction.SLICER, PadAction.BEAT_JUMP,
            PadAction.FX_1, PadAction.FX_2
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDeckA) {
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    maxPercentLabel = "16%",
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                )
                NeonPadGrid2x4(
                    pads = pads,
                    activePadIndex = deck.activePadIndex,
                    accent = accent,
                    deckTag = deckTag,
                    onPadClick = { idx, act -> viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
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
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GlowingNeonJogWheel(
                            deckId = deck.deckId,
                            isPlaying = deck.isPlaying,
                            isScratching = deck.isScratching,
                            progressFraction = deck.progressFraction,
                            effectiveBpm = effectiveBpm,
                            accentColor = accent,
                            centerPrimaryText = "${effectiveBpm.roundToInt()} BPM",
                            centerSecondaryText = formatTimeMs(deck.positionMs),
                            onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                            onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                            onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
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
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GlowingNeonJogWheel(
                            deckId = deck.deckId,
                            isPlaying = deck.isPlaying,
                            isScratching = deck.isScratching,
                            progressFraction = deck.progressFraction,
                            effectiveBpm = effectiveBpm,
                            accentColor = accent,
                            centerPrimaryText = "${effectiveBpm.roundToInt()} BPM",
                            centerSecondaryText = formatTimeMs(deck.positionMs),
                            onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                            onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                            onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                NeonPadGrid2x4(
                    pads = pads,
                    activePadIndex = deck.activePadIndex,
                    accent = accent,
                    deckTag = deckTag,
                    onPadClick = { idx, act -> viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    maxPercentLabel = "16%",
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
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
private fun NeonPadGrid2x4(
    pads: List<PadAction>,
    activePadIndex: Int,
    accent: Color,
    deckTag: String,
    onPadClick: (Int, PadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (row in 0 until 4) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 2) {
                    val idx = row * 2 + col
                    val act = pads[idx]
                    TactilePerformancePad(
                        label = act.label,
                        active = activePadIndex == idx,
                        accentColor = accent,
                        tag = "${deckTag}_pad_${idx}",
                        onClick = { onPadClick(idx, act) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonJogCenterConsole(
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
            .padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Digital BPM + Sync + Key Lock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconChipToggle("A", uiState.deckA.isSynced, DeckACyan) { viewModel.toggleSync(DeckId.A) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.bpm_decrease_desc),
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { viewModel.nudgeBpm(-1f) }
                    )
                    Text(
                        text = "${uiState.masterBpm.roundToInt()}",
                        color = DeckACyan,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.clickable { viewModel.tapTempo() }
                    )
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.bpm_increase_desc),
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { viewModel.nudgeBpm(1f) }
                    )
                }
                IconChipToggle("B", uiState.deckB.isSynced, DeckBCrimson) { viewModel.toggleSync(DeckId.B) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (s in 0..3) {
                        Box(
                            modifier = Modifier
                                .size(width = if (s == 0) 10.dp else 7.dp, height = 3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (uiState.beatStep == s) (if (s == 0) DeckBCrimson else DeckACyan) else VuOff)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.2f) else ConsoleControlSurface)
                        .border(0.8.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable { viewModel.toggleKeyLock() }
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(R.string.key_lock_desc),
                            tint = if (uiState.keyLockEnabled) DeckACyan else TextMuted,
                            modifier = Modifier.size(9.dp)
                        )
                        Text(
                            text = stringResource(R.string.key_lock_label),
                            color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // Middle EQ rotary rails + Dual Channel Faders + Tall VU meters
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val slotH = maxHeight / 4f
            val compact = slotH < 54.dp
            val knobSize = (slotH - if (compact) 12.dp else 18.dp).coerceIn(24.dp, 38.dp)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(0.30f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob(uiState.deckA.eqHigh, { viewModel.setDeckEqHigh(DeckId.A, it) }, DeckACyan, "HIGH", null, true, knobSize, "Deck A High")
                    RotaryKnob(uiState.deckA.eqMid, { viewModel.setDeckEqMid(DeckId.A, it) }, DeckACyan, "MID", null, true, knobSize, "Deck A Mid")
                    RotaryKnob(uiState.deckA.eqLow, { viewModel.setDeckEqLow(DeckId.A, it) }, DeckACyan, "BASS", null, true, knobSize, "Deck A Bass")
                    RotaryKnob(uiState.deckA.filter, { viewModel.setDeckFilter(DeckId.A, it) }, FilterAmber, "FILTER", null, true, knobSize, "Deck A Filter")
                }

                Row(
                    modifier = Modifier.weight(0.40f).fillMaxHeight().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LedVuMeter(uiState.deckA.vuLevel, uiState.deckA.vuPeak, segments = 16, modifier = Modifier.padding(vertical = 6.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    VerticalChannelFader(uiState.deckA.volume, { viewModel.setDeckVolume(DeckId.A, it) }, DeckACyan, uiState.deckA.volume <= 0.001f, "Deck A volume", Modifier.weight(1f).fillMaxHeight())
                    VerticalChannelFader(uiState.deckB.volume, { viewModel.setDeckVolume(DeckId.B, it) }, DeckBCrimson, uiState.deckB.volume <= 0.001f, "Deck B volume", Modifier.weight(1f).fillMaxHeight())
                    Spacer(modifier = Modifier.width(2.dp))
                    LedVuMeter(uiState.deckB.vuLevel, uiState.deckB.vuPeak, segments = 16, modifier = Modifier.padding(vertical = 6.dp))
                }

                Column(
                    modifier = Modifier.weight(0.30f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob(uiState.deckB.eqHigh, { viewModel.setDeckEqHigh(DeckId.B, it) }, DeckBCrimson, "HIGH", null, true, knobSize, "Deck B High")
                    RotaryKnob(uiState.deckB.eqMid, { viewModel.setDeckEqMid(DeckId.B, it) }, DeckBCrimson, "MID", null, true, knobSize, "Deck B Mid")
                    RotaryKnob(uiState.deckB.eqLow, { viewModel.setDeckEqLow(DeckId.B, it) }, DeckBCrimson, "BASS", null, true, knobSize, "Deck B Bass")
                    RotaryKnob(uiState.deckB.filter, { viewModel.setDeckFilter(DeckId.B, it) }, FilterCoral, "FILTER", null, true, knobSize, "Deck B Filter")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 4.dp),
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

@Composable
private fun IconChipToggle(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else ConsoleControlSurface)
            .border(0.8.dp, if (active) accent else ConsoleBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(Icons.Filled.Sync, contentDescription = null, tint = if (active) accent else TextSecondary, modifier = Modifier.size(10.dp))
        Text(label, color = if (active) accent else TextMuted, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
    }
}
