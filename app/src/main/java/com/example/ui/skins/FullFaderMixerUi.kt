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
 * Skin 3: Full Fader Strip Console
 * Pure all-vertical fader architecture (no jog wheels): tall Pitch/Tempo slider + 5 vertical
 * LED-lit strip faders (GAIN, HIGH, MID, BASS, FILTER), 2x4 performance pads, mini XY FX pad,
 * and center dual LED VU meters + channel faders + MASTER VOL & CUE MIX faders.
 */
@Composable
fun FullFaderMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
            .testTag("skin_full_fader_strip"),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        FullFaderDeckPanel(
            deck = uiState.deckA,
            libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            viewModel = viewModel,
            modifier = Modifier.weight(0.365f)
        )

        FullFaderCenterConsole(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(0.27f)
        )

        FullFaderDeckPanel(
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
private fun FullFaderDeckPanel(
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
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(ConsoleElevatedCard, ConsoleDeckSurface)))
            .border(1.dp, if (deck.isPlaying) accent.copy(alpha = 0.58f) else ConsoleBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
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
                .height(46.dp)
        )

        // Vertical Pitch Slider + 5 LED Strip Faders (GAIN, HIGH, MID, BASS, FILTER)
        Row(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDeckA) {
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            LedStripFader(
                value = deck.gain,
                defaultValue = 0.7f,
                onValueChange = { viewModel.setDeckGain(deck.deckId, it) },
                accentColor = accent,
                primaryLabel = "GAIN",
                isBipolar = false,
                accessibilityLabel = "$deckLabel Gain fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            LedStripFader(
                value = deck.eqHigh,
                defaultValue = 0.5f,
                onValueChange = { viewModel.setDeckEqHigh(deck.deckId, it) },
                accentColor = accent,
                primaryLabel = stringResource(R.string.eq_high_compact),
                secondaryLabel = stringResource(R.string.eq_high_mm),
                isBipolar = true,
                accessibilityLabel = "$deckLabel High EQ fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            LedStripFader(
                value = deck.eqMid,
                defaultValue = 0.5f,
                onValueChange = { viewModel.setDeckEqMid(deck.deckId, it) },
                accentColor = accent,
                primaryLabel = stringResource(R.string.eq_mid_compact),
                secondaryLabel = stringResource(R.string.eq_mid_mm),
                isBipolar = true,
                accessibilityLabel = "$deckLabel Mid EQ fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            LedStripFader(
                value = deck.eqLow,
                defaultValue = 0.5f,
                onValueChange = { viewModel.setDeckEqLow(deck.deckId, it) },
                accentColor = accent,
                primaryLabel = stringResource(R.string.eq_low_compact),
                secondaryLabel = stringResource(R.string.eq_low_mm),
                isBipolar = true,
                accessibilityLabel = "$deckLabel Bass EQ fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            LedStripFader(
                value = deck.filter,
                defaultValue = 0.5f,
                onValueChange = { viewModel.setDeckFilter(deck.deckId, it) },
                accentColor = filterAccent,
                primaryLabel = stringResource(R.string.eq_filter_compact),
                secondaryLabel = stringResource(R.string.eq_filter_mm),
                isBipolar = true,
                accessibilityLabel = "$deckLabel Filter fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            if (!isDeckA) {
                VerticalPitchSlider(
                    pitchPercent = deck.pitchPercent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    accentColor = accent,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // 2x4 Pad Grid + Mini XY Pad
        val pads = listOf(
            PadAction.HOT_CUE, PadAction.LOOP, PadAction.ROLL, PadAction.SAMPLER,
            PadAction.FX_1, PadAction.FX_2, PadAction.FX_3, PadAction.FX_4
        )
        Row(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(if (deck.showEmbeddedVideo) 0.56f else 0.68f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (r in 0 until 2) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val act = pads[idx]
                            TactilePerformancePad(
                                label = act.label,
                                active = deck.activePadIndex == idx,
                                accentColor = accent,
                                tag = "${deckTag}_fader_pad_${idx}",
                                onClick = { viewModel.triggerPerformancePad(deck.deckId, act, idx) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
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
                    modifier = Modifier.weight(0.44f).fillMaxHeight()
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
private fun FullFaderCenterConsole(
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
        // BPM Header with TAP, SYNC, Key Lock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable { viewModel.tapTempo() }
            ) {
                Text(
                    text = "${uiState.masterBpm.roundToInt()}",
                    color = DeckACyan,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
                Text("BPM", color = TextMuted, fontFamily = MonoFontFamily, fontSize = 8.sp)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleControlSurface)
                        .border(0.8.dp, ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable { viewModel.tapTempo() }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("TAP", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.deckA.isSynced || uiState.deckB.isSynced) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                        .border(0.8.dp, if (uiState.deckA.isSynced || uiState.deckB.isSynced) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable {
                            viewModel.toggleSync(DeckId.A)
                            viewModel.toggleSync(DeckId.B)
                        }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SYNC", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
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
                        Icon(
                            if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = if (uiState.keyLockEnabled) DeckACyan else TextMuted,
                            modifier = Modifier.size(8.dp)
                        )
                        Text(stringResource(R.string.key_lock_label), color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary, fontSize = 7.5.sp)
                    }
                }
            }
        }

        // Tall Stereo LED VU Meters + Channel Faders + MASTER VOL & CUE MIX Faders
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.width(18.dp).fillMaxHeight().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                LedVuMeter(uiState.deckA.vuLevel, uiState.deckA.vuPeak, segments = 18, modifier = Modifier.weight(1f))
                LedVuMeter(uiState.deckB.vuLevel, uiState.deckB.vuPeak, segments = 18, modifier = Modifier.weight(1f))
            }

            VerticalChannelFader(
                value = uiState.deckA.volume,
                onValueChange = { viewModel.setDeckVolume(DeckId.A, it) },
                accentColor = DeckACyan,
                isMuted = uiState.deckA.volume <= 0.001f,
                accessibilityLabel = "Deck A fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            VerticalChannelFader(
                value = uiState.deckB.volume,
                onValueChange = { viewModel.setDeckVolume(DeckId.B, it) },
                accentColor = DeckBCrimson,
                isMuted = uiState.deckB.volume <= 0.001f,
                accessibilityLabel = "Deck B fader",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            Column(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LedStripFader(
                    value = uiState.masterVolume,
                    defaultValue = 0.85f,
                    onValueChange = { viewModel.setMasterVolume(it) },
                    accentColor = DeckACyan,
                    primaryLabel = "MASTER",
                    accessibilityLabel = "Master Volume fader",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                LedStripFader(
                    value = uiState.cueMix,
                    defaultValue = 0.5f,
                    onValueChange = { viewModel.setCueMix(it) },
                    accentColor = FilterAmber,
                    primaryLabel = "CUE MIX",
                    isBipolar = true,
                    accessibilityLabel = "Cue Mix fader",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 3.dp),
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
