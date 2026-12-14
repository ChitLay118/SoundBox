package com.example.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.GRAPHIC_EQ_14_LABELS
import com.example.model.MediaPickerTab
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.ui.components.CurvedArcCrossfader
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.LedVuMeter
import com.example.ui.components.RotaryKnob
import com.example.ui.components.SwipeableSkinTrackHeader
import com.example.ui.components.VerticalChannelFader
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.ConsoleRecessedTrack
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.FilterCoral
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MetallicMid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.VuGreen
import com.example.ui.theme.VuOff
import com.example.ui.theme.VuRed
import com.example.ui.theme.VuYellow
import com.example.viewmodel.MixerViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val PRESET_NAMES = listOf("FLAT", "BASS BOOST", "VOCAL", "CLUB", "LIVE")

/**
 * Skin 9: 14-Band Graphic EQ Console (Matches reference 661357.jpg).
 * Features compact top Deck A / Center BPM / Deck B strip, dual 14-column LED matrix spectrum
 * analyzers with peak hold, dual interactive 14-band Graphic EQ fader banks (25Hz..16kHz),
 * parametric EQ bypass/preset/CH A+B link/reset row, and bottom rotary/master/crossfader console.
 */
@Composable
fun GraphicEq14BandMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ConsoleDeckSurface, ConsoleBackgroundDeep)))
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("skin_graphic_eq_14band"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // 1. Top Strip: Deck A header+wave | Center BPM+SYNC+KeyLock | Deck B header+wave
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GraphicEqTopDeckBox(
                deck = uiState.deckA,
                libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                accent = DeckACyan,
                deckTag = "deck_a",
                onOpenPicker = { viewModel.setTrackPickerDeck(DeckId.A) },
                onOpenVideoPicker = {
                    viewModel.openDeckMediaPicker(
                        DeckId.A,
                        if (uiState.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                        else MediaPickerTab.PHONE_VIDEOS
                    )
                },
                onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.A) },
                onSwipeTrack = { viewModel.switchTrack(DeckId.A, it) },
                onSeekFraction = { viewModel.seekDeckFraction(DeckId.A, it) },
                modifier = Modifier.weight(0.39f).fillMaxHeight()
            )

            GraphicEqCenterBpmBox(
                uiState = uiState,
                viewModel = viewModel,
                modifier = Modifier.weight(0.22f).fillMaxHeight()
            )

            GraphicEqTopDeckBox(
                deck = uiState.deckB,
                libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                accent = DeckBCrimson,
                deckTag = "deck_b",
                onOpenPicker = { viewModel.setTrackPickerDeck(DeckId.B) },
                onOpenVideoPicker = {
                    viewModel.openDeckMediaPicker(
                        DeckId.B,
                        if (uiState.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                        else MediaPickerTab.PHONE_VIDEOS
                    )
                },
                onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.B) },
                onSwipeTrack = { viewModel.switchTrack(DeckId.B, it) },
                onSeekFraction = { viewModel.seekDeckFraction(DeckId.B, it) },
                modifier = Modifier.weight(0.39f).fillMaxHeight()
            )
        }

        // 2. Dual 14-Column LED Matrix Spectrum Analyzers (paired with Embedded Video Viewports when active)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.25f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (uiState.deckA.showEmbeddedVideo) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Matrix14BandSpectrumAnalyzer(
                        deck = uiState.deckA,
                        isLeft = true,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .testTag("graphic_eq_spectrum_a")
                    )
                    EmbeddedDeckVideoPlayer(
                        deck = uiState.deckA,
                        exoPlayer = viewModel.exoPlayerFor(DeckId.A),
                        onOpenVideoPicker = {
                            viewModel.openDeckMediaPicker(
                                DeckId.A,
                                if (uiState.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                else MediaPickerTab.PHONE_VIDEOS
                            )
                        },
                        onSwitchToAudioMode = { viewModel.toggleDeckVideoViewport(DeckId.A) },
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.A) },
                        compactOverlay = true,
                        modifier = Modifier.weight(0.42f).fillMaxHeight()
                    )
                }
            } else {
                Matrix14BandSpectrumAnalyzer(
                    deck = uiState.deckA,
                    isLeft = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("graphic_eq_spectrum_a")
                )
            }

            if (uiState.deckB.showEmbeddedVideo) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EmbeddedDeckVideoPlayer(
                        deck = uiState.deckB,
                        exoPlayer = viewModel.exoPlayerFor(DeckId.B),
                        onOpenVideoPicker = {
                            viewModel.openDeckMediaPicker(
                                DeckId.B,
                                if (uiState.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                else MediaPickerTab.PHONE_VIDEOS
                            )
                        },
                        onSwitchToAudioMode = { viewModel.toggleDeckVideoViewport(DeckId.B) },
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.B) },
                        compactOverlay = true,
                        modifier = Modifier.weight(0.42f).fillMaxHeight()
                    )
                    Matrix14BandSpectrumAnalyzer(
                        deck = uiState.deckB,
                        isLeft = false,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .testTag("graphic_eq_spectrum_b")
                    )
                }
            } else {
                Matrix14BandSpectrumAnalyzer(
                    deck = uiState.deckB,
                    isLeft = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("graphic_eq_spectrum_b")
                )
            }
        }

        // 3. Dual 14-Band Graphic EQ Fader Banks (25Hz..16kHz)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.39f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GraphicEq14Bank(
                deck = uiState.deckA,
                accent = DeckACyan,
                deckTag = "deck_a",
                onBandChange = { idx, value -> viewModel.setGraphicEqBand(DeckId.A, idx, value) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            GraphicEq14Bank(
                deck = uiState.deckB,
                accent = DeckBCrimson,
                deckTag = "deck_b",
                onBandChange = { idx, value -> viewModel.setGraphicEqBand(DeckId.B, idx, value) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // 4. Parametric EQ & Preset Control Bar (EQ ON/BYPASS, FLAT, BASS BOOST, VOCAL, CLUB, LIVE, LINK CH A+B, RESET EQ)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GraphicEqPresetDeckBar(
                deck = uiState.deckA,
                accent = DeckACyan,
                isLinked = uiState.linkEqChAB,
                deckTag = "deck_a",
                onToggleEnabled = { viewModel.setGraphicEqEnabled(DeckId.A, !uiState.deckA.graphicEqEnabled) },
                onApplyPreset = { viewModel.applyGraphicEqPreset(DeckId.A, it) },
                onToggleLink = { viewModel.toggleLinkEqChAB() },
                onResetEq = { viewModel.resetGraphicEq(DeckId.A) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            GraphicEqPresetDeckBar(
                deck = uiState.deckB,
                accent = DeckBCrimson,
                isLinked = uiState.linkEqChAB,
                deckTag = "deck_b",
                onToggleEnabled = { viewModel.setGraphicEqEnabled(DeckId.B, !uiState.deckB.graphicEqEnabled) },
                onApplyPreset = { viewModel.applyGraphicEqPreset(DeckId.B, it) },
                onToggleLink = { viewModel.toggleLinkEqChAB() },
                onResetEq = { viewModel.resetGraphicEq(DeckId.B) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // 5. Bottom Master, Filter Knobs, Dual Stereo VU, Crossfader & Transport Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.31f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Deck A Low Cut / Sweep / High Cut + Transport + Channel Volume + VU
            Row(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleElevatedCard.copy(alpha = 0.72f))
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RotaryKnob(
                            value = uiState.deckA.lowCut,
                            onValueChange = { viewModel.setDeckLowCut(DeckId.A, it) },
                            accentColor = DeckACyan,
                            primaryLabel = "LOW CUT",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Deck A Low Cut Filter"
                        )
                        RotaryKnob(
                            value = uiState.deckA.sweepKnob,
                            onValueChange = { viewModel.setDeckSweepKnob(DeckId.A, it) },
                            accentColor = DeckACyan,
                            primaryLabel = "SWEEP",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Deck A Sweep Filter"
                        )
                        RotaryKnob(
                            value = uiState.deckA.highCut,
                            onValueChange = { viewModel.setDeckHighCut(DeckId.A, it) },
                            accentColor = DeckACyan,
                            primaryLabel = "HIGH CUT",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Deck A High Cut Filter"
                        )
                    }
                    CompactEqTransportRow(
                        deck = uiState.deckA,
                        accent = DeckACyan,
                        deckTag = "deck_a_eq",
                        onPlayPause = { viewModel.togglePlayPause(DeckId.A) },
                        onCue = { viewModel.triggerCue(DeckId.A) },
                        onSync = { viewModel.toggleSync(DeckId.A) }
                    )
                }

                Column(
                    modifier = Modifier.width(34.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CH A", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        VerticalChannelFader(
                            value = uiState.deckA.volume,
                            onValueChange = { viewModel.setDeckVolume(DeckId.A, it) },
                            accentColor = DeckACyan,
                            isMuted = false,
                            accessibilityLabel = "Deck A Volume Fader",
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        LedVuMeter(
                            level = uiState.deckA.vuLevel,
                            peak = uiState.deckA.vuPeak,
                            segments = 14,
                            modifier = Modifier.width(6.dp).fillMaxHeight()
                        )
                    }
                }
            }

            // Center: Wide Dual-Row Horizontal Stereo LED VU Meter (-36..+30 dB) + Cue Mix + Crossfader + Booth
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleElevatedCard.copy(alpha = 0.72f))
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                WideStereoDbMeterBar(
                    levelA = uiState.deckA.vuLevel,
                    levelB = uiState.deckB.vuLevel,
                    peakA = uiState.deckA.vuPeak,
                    peakB = uiState.deckB.vuPeak,
                    isPlaying = uiState.deckA.isPlaying || uiState.deckB.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.46f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.54f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(44.dp).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("CUE MIX", color = TextMuted, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp)
                        HorizontalMiniSlider(
                            value = uiState.cueMix,
                            onValueChange = { viewModel.setCueMix(it) },
                            accentColor = DeckACyan,
                            modifier = Modifier.fillMaxWidth().height(18.dp)
                        )
                    }

                    CurvedArcCrossfader(
                        value = uiState.crossfader,
                        onValueChange = { viewModel.setCrossfader(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("graphic_eq_crossfader")
                    )

                    Column(
                        modifier = Modifier.width(44.dp).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("BOOTH", color = TextMuted, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp)
                        HorizontalMiniSlider(
                            value = uiState.boothVolume,
                            onValueChange = { viewModel.setBoothVolume(it) },
                            accentColor = DeckBCrimson,
                            modifier = Modifier.fillMaxWidth().height(18.dp)
                        )
                    }
                }
            }

            // Right: Channel Volume + VU + Master Out / Monitor / Sub-Bass + Transport
            Row(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleElevatedCard.copy(alpha = 0.72f))
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.width(34.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CH B", color = DeckBCrimson, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        LedVuMeter(
                            level = uiState.deckB.vuLevel,
                            peak = uiState.deckB.vuPeak,
                            segments = 14,
                            modifier = Modifier.width(6.dp).fillMaxHeight()
                        )
                        VerticalChannelFader(
                            value = uiState.deckB.volume,
                            onValueChange = { viewModel.setDeckVolume(DeckId.B, it) },
                            accentColor = DeckBCrimson,
                            isMuted = false,
                            accessibilityLabel = "Deck B Volume Fader",
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RotaryKnob(
                            value = uiState.masterVolume,
                            onValueChange = { viewModel.setMasterVolume(it) },
                            accentColor = FilterCoral,
                            primaryLabel = "MASTER",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Master Output Level"
                        )
                        RotaryKnob(
                            value = uiState.boothVolume,
                            onValueChange = { viewModel.setBoothVolume(it) },
                            accentColor = FilterAmber,
                            primaryLabel = "MONITOR",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Monitor Booth Level"
                        )
                        RotaryKnob(
                            value = uiState.deckB.subBassLevel,
                            onValueChange = { viewModel.setDeckSubBassLevel(DeckId.B, it) },
                            accentColor = DeckBCrimson,
                            primaryLabel = "SUB-BASS",
                            secondaryLabel = null,
                            compactSingleLine = true,
                            knobDiameter = 28.dp,
                            accessibilityLabel = "Deck B Sub-Bass Level"
                        )
                    }
                    CompactEqTransportRow(
                        deck = uiState.deckB,
                        accent = DeckBCrimson,
                        deckTag = "deck_b_eq",
                        onPlayPause = { viewModel.togglePlayPause(DeckId.B) },
                        onCue = { viewModel.triggerCue(DeckId.B) },
                        onSync = { viewModel.toggleSync(DeckId.B) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphicEqTopDeckBox(
    deck: DeckUiState,
    libraryCount: Int,
    accent: Color,
    deckTag: String,
    onOpenPicker: () -> Unit,
    onOpenVideoPicker: () -> Unit,
    onToggleVideoViewport: () -> Unit,
    onSwipeTrack: (Int) -> Unit,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleElevatedCard.copy(alpha = 0.7f))
            .border(1.dp, if (deck.isPlaying) accent.copy(alpha = 0.55f) else ConsoleBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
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
            deckTag = "${deckTag}_eq14",
            onTapHeader = onOpenPicker,
            onSwipeTrack = onSwipeTrack,
            hasVideoLoaded = deck.hasVideoLoaded,
            isVideoViewportVisible = deck.showEmbeddedVideo,
            onOpenVideoPicker = onOpenVideoPicker,
            onToggleVideoViewport = onToggleVideoViewport,
            modifier = Modifier.height(25.dp)
        )

        val waveform = deck.track?.waveform.orEmpty()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(ConsoleBackgroundDeep)
                .pointerInput(deck.track?.stableKey) {
                    detectTapGestures { offset ->
                        if (deck.track == null) {
                            onOpenPicker()
                        } else if (size.width > 0) {
                            onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
        ) {
            val midY = size.height * 0.5f
            val bars = 64
            val slot = size.width / bars
            val bw = (slot * 0.62f).coerceAtLeast(1.3f)
            val playX = deck.progressFraction * size.width
            for (i in 0 until bars) {
                val amp = if (waveform.isEmpty()) 0.18f else waveform[(i * waveform.size / bars).coerceIn(0, waveform.lastIndex)]
                val hh = (amp * size.height * 0.44f).coerceAtLeast(1.5f)
                val x = i * slot
                drawRoundRect(
                    color = if (x <= playX) accent else ConsoleBorder,
                    topLeft = Offset(x, midY - hh),
                    size = Size(bw, hh * 2f),
                    cornerRadius = CornerRadius(bw * 0.5f, bw * 0.5f)
                )
            }
            drawLine(Color.White, Offset(playX, 0f), Offset(playX, size.height), strokeWidth = 1.4f)
        }
    }
}

@Composable
private fun GraphicEqCenterBpmBox(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleBackgroundDeep)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (uiState.deckA.isSynced) DeckACyan.copy(alpha = 0.25f) else ConsoleControlSurface)
                    .border(1.dp, if (uiState.deckA.isSynced) DeckACyan else ConsoleBorder, CircleShape)
                    .clickable { viewModel.toggleSync(DeckId.A) },
                contentAlignment = Alignment.Center
            ) {
                Text("A", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("-", color = TextSecondary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { viewModel.nudgeBpm(-1f) }.padding(horizontal = 3.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { viewModel.tapTempo() }) {
                    Text("${uiState.masterBpm.roundToInt()}", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 14.sp)
                    Text("BPM", color = TextMuted, fontFamily = DisplayFontFamily, fontSize = 6.5.sp)
                }
                Text("+", color = TextSecondary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { viewModel.nudgeBpm(1f) }.padding(horizontal = 3.dp))
            }

            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (uiState.deckB.isSynced) DeckBCrimson.copy(alpha = 0.25f) else ConsoleControlSurface)
                    .border(1.dp, if (uiState.deckB.isSynced) DeckBCrimson else ConsoleBorder, CircleShape)
                    .clickable { viewModel.toggleSync(DeckId.B) },
                contentAlignment = Alignment.Center
            ) {
                Text("B", color = DeckBCrimson, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 0 until 4) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (uiState.beatStep == i) DeckACyan else ConsoleBorder)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .height(17.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleControlSurface)
                    .border(0.8.dp, ConsoleBorder, RoundedCornerShape(4.dp))
                    .clickable { viewModel.tapTempo() },
                contentAlignment = Alignment.Center
            ) {
                Text("TAP", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp)
            }
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .height(17.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (uiState.deckA.isSynced && uiState.deckB.isSynced) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(0.8.dp, DeckACyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .clickable {
                        val both = uiState.deckA.isSynced && uiState.deckB.isSynced
                        if (both) {
                            viewModel.toggleSync(DeckId.A)
                            viewModel.toggleSync(DeckId.B)
                        } else {
                            if (!uiState.deckA.isSynced) viewModel.toggleSync(DeckId.A)
                            if (!uiState.deckB.isSynced) viewModel.toggleSync(DeckId.B)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("SYNC", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp)
            }
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .height(17.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(0.8.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                    .clickable { viewModel.toggleKeyLock() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                        contentDescription = stringResource(R.string.key_lock_desc),
                        tint = if (uiState.keyLockEnabled) DeckACyan else TextSecondary,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = stringResource(R.string.key_lock_label),
                        color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary,
                        fontFamily = UiFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun Matrix14BandSpectrumAnalyzer(
    deck: DeckUiState,
    isLeft: Boolean,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }
    val peaks = remember { mutableStateListOf<Float>().apply { repeat(14) { add(0f) } } }

    LaunchedEffect(deck.isPlaying) {
        if (!deck.isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    phase = (phase + dt * 5.6f) % (2f * PI.toFloat())
                }
                lastNs = ns
            }
        }
    }

    val bands = deck.graphicEq14
    val wf = deck.track?.waveform.orEmpty()
    val eqMultEnabled = deck.graphicEqEnabled

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ConsoleBackgroundDeep)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 14
            val rows = 10
            val colGap = 4f
            val rowGap = 2.5f
            val cellW = ((size.width - colGap * (cols - 1)) / cols).coerceAtLeast(2f)
            val cellH = ((size.height - rowGap * (rows - 1)) / rows).coerceAtLeast(2f)

            val baseEnergy = if (deck.isPlaying) (0.34f + deck.vuLevel * 0.72f).coerceIn(0.22f, 1.1f) else 0.08f
            for (c in 0 until cols) {
                val eqGain = if (eqMultEnabled) (0.55f + bands.getOrElse(c) { 0.5f } * 0.90f) else 1f
                val wfSample = if (wf.isNotEmpty()) {
                    wf[(c * wf.size / cols).coerceIn(0, wf.lastIndex)]
                } else {
                    0.55f
                }
                val waveRipple = 0.62f + 0.38f * abs(sin(phase + c * 0.52f))
                val targetLevel = (baseEnergy * wfSample * waveRipple * eqGain).coerceIn(0.05f, 1f)

                val prevPeak = peaks[c]
                val nextPeak = if (targetLevel >= prevPeak) targetLevel else (prevPeak - 0.015f).coerceAtLeast(targetLevel)
                peaks[c] = nextPeak

                val litRows = (targetLevel * rows).roundToInt().coerceIn(0, rows)
                val peakRow = ((nextPeak * rows).roundToInt() - 1).coerceIn(0, rows - 1)
                val x = c * (cellW + colGap)

                for (r in 0 until rows) {
                    val y = size.height - (r + 1) * cellH - r * rowGap
                    val isLit = r < litRows
                    val isPeakCell = deck.isPlaying && r == peakRow && nextPeak > 0.12f
                    val color = when {
                        !isLit && !isPeakCell -> VuOff
                        isLeft -> when {
                            isPeakCell -> VuYellow
                            r <= 2 -> VuGreen
                            r <= 6 -> DeckACyan
                            else -> VuYellow
                        }
                        else -> when {
                            isPeakCell -> VuYellow
                            r <= 2 -> VuYellow
                            r <= 6 -> FilterAmber
                            else -> VuRed
                        }
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphicEq14Bank(
    deck: DeckUiState,
    accent: Color,
    deckTag: String,
    onBandChange: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bands = deck.graphicEq14
    val latestOnChange by rememberUpdatedState(onBandChange)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ConsoleElevatedCard.copy(alpha = 0.55f))
            .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .alpha(if (deck.graphicEqEnabled) 1f else 0.52f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EqDbScaleColumn(modifier = Modifier.width(16.dp).fillMaxHeight().padding(top = 11.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            for (i in 0 until 14) {
                val freqLabel = GRAPHIC_EQ_14_LABELS[i]
                val bandValue = bands.getOrElse(i) { 0.5f }.coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = freqLabel,
                        color = if (abs(bandValue - 0.5f) > 0.04f && deck.graphicEqEnabled) accent else TextMuted,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 5.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics { contentDescription = "$deckTag EQ $freqLabel" }
                            .testTag("${deckTag}_eq14_band_$i")
                            .pointerInput(i) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestOnChange(i, 0.5f)
                                    }
                                )
                            }
                            .pointerInput(i) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val pad = 7f
                                    val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                                    fun push(y: Float) {
                                        val norm = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
                                        latestOnChange(i, norm)
                                    }
                                    down.consume()
                                    push(down.position.y)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        change.consume()
                                        push(change.position.y)
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val pad = 7f
                        val top = pad
                        val bot = h - pad
                        val trackH = (bot - top).coerceAtLeast(4f)
                        val midY = top + trackH * 0.5f
                        val cx = w * 0.36f
                        val ladderX = w * 0.66f
                        val ladderW = (w * 0.24f).coerceIn(2.5f, 5f)

                        // Center 0 dB line
                        drawLine(
                            color = ConsoleBorder,
                            start = Offset(0f, midY),
                            end = Offset(w, midY),
                            strokeWidth = 0.8f
                        )

                        // Recessed track
                        drawLine(
                            color = ConsoleRecessedTrack,
                            start = Offset(cx, top),
                            end = Offset(cx, bot),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )

                        val thumbY = bot - bandValue * trackH
                        drawLine(
                            color = accent,
                            start = Offset(cx, midY),
                            end = Offset(cx, thumbY),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )

                        // Mini LED ladder next to slider
                        val segs = 8
                        val segGap = 1.6f
                        val segH = ((trackH - segGap * (segs - 1)) / segs).coerceAtLeast(1.5f)
                        val midIdx = segs / 2
                        val targetIdx = (bandValue * (segs - 1)).roundToInt()
                        for (s in 0 until segs) {
                            val sy = bot - (s + 1) * segH - s * segGap
                            val lit = if (targetIdx >= midIdx) s in midIdx..targetIdx else s in targetIdx..midIdx
                            drawRoundRect(
                                color = if (lit) accent else VuOff,
                                topLeft = Offset(ladderX, sy),
                                size = Size(ladderW, segH),
                                cornerRadius = CornerRadius(1f, 1f)
                            )
                        }

                        // Compact metallic thumb cap
                        val capW = (w * 0.72f).coerceIn(10f, 18f)
                        val capH = 7f
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(MetallicLight, MetallicDark, MetallicMid)),
                            topLeft = Offset(cx - capW * 0.42f, thumbY - capH * 0.5f),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                        drawLine(
                            color = accent,
                            start = Offset(cx - capW * 0.30f, thumbY),
                            end = Offset(cx + capW * 0.45f, thumbY),
                            strokeWidth = 1.2f
                        )
                    }
                }
            }
        }

        EqDbScaleColumn(modifier = Modifier.width(16.dp).fillMaxHeight().padding(top = 11.dp))
    }
}

@Composable
private fun EqDbScaleColumn(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        listOf("+12", "+6", "0", "-6", "-12").forEach { db ->
            Text(
                text = db,
                color = if (db == "0") TextSecondary else TextMuted,
                fontFamily = MonoFontFamily,
                fontSize = 5.2.sp,
                lineHeight = 6.sp
            )
        }
    }
}

@Composable
private fun GraphicEqPresetDeckBar(
    deck: DeckUiState,
    accent: Color,
    isLinked: Boolean,
    deckTag: String,
    onToggleEnabled: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onToggleLink: () -> Unit,
    onResetEq: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ConsoleBackgroundDeep)
            .border(0.8.dp, ConsoleBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // EQ Curve Glyph + EQ ON / BYPASS
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(if (deck.graphicEqEnabled) accent.copy(alpha = 0.22f) else ConsoleControlSurface)
                .border(0.8.dp, if (deck.graphicEqEnabled) accent else ConsoleBorder, RoundedCornerShape(4.dp))
                .clickable(onClick = onToggleEnabled)
                .padding(horizontal = 5.dp)
                .testTag("${deckTag}_eq_bypass_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 10.dp)) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.7f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.1f,
                        size.width * 0.65f, size.height * 0.9f,
                        size.width, size.height * 0.3f
                    )
                }
                drawPath(
                    path = path,
                    color = if (deck.graphicEqEnabled) accent else TextMuted,
                    style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                )
            }
            Text(
                text = if (deck.graphicEqEnabled) "EQ ON" else "BYPASS",
                color = if (deck.graphicEqEnabled) accent else TextMuted,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 6.2.sp,
                maxLines = 1
            )
        }

        PRESET_NAMES.forEach { preset ->
            val selected = deck.activeEqPreset == preset && deck.graphicEqEnabled
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) accent.copy(alpha = 0.24f) else ConsoleControlSurface)
                    .border(0.8.dp, if (selected) accent else ConsoleBorderSubtle, RoundedCornerShape(4.dp))
                    .clickable { onApplyPreset(preset) }
                    .testTag("${deckTag}_preset_${preset.lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (preset == "BASS BOOST") "BASS" else preset,
                    color = if (selected) accent else TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(if (isLinked) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                .border(0.8.dp, if (isLinked) DeckACyan else ConsoleBorderSubtle, RoundedCornerShape(4.dp))
                .clickable(onClick = onToggleLink)
                .padding(horizontal = 4.dp)
                .testTag("${deckTag}_link_ab"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "LINK A+B",
                color = if (isLinked) DeckACyan else TextSecondary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 5.8.sp,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(ConsoleControlSurface)
                .border(0.8.dp, ConsoleBorderSubtle, RoundedCornerShape(4.dp))
                .clickable(onClick = onResetEq)
                .padding(horizontal = 4.dp)
                .testTag("${deckTag}_reset_eq"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "RESET",
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 5.8.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactEqTransportRow(
    deck: DeckUiState,
    accent: Color,
    deckTag: String,
    onPlayPause: () -> Unit,
    onCue: () -> Unit,
    onSync: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(5.dp))
                .background(if (deck.isPlaying) accent else ConsoleControlSurface)
                .border(1.dp, accent, RoundedCornerShape(5.dp))
                .clickable(onClick = onPlayPause)
                .testTag("${deckTag}_play"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (deck.isPlaying) R.string.pause_desc else R.string.play_desc),
                tint = if (deck.isPlaying) ConsoleBackgroundDeep else accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(5.dp))
                .background(FilterAmber.copy(alpha = 0.16f))
                .border(1.dp, FilterAmber, RoundedCornerShape(5.dp))
                .clickable(onClick = onCue)
                .testTag("${deckTag}_cue"),
            contentAlignment = Alignment.Center
        ) {
            Text("CUE", color = FilterAmber, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp)
        }
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(5.dp))
                .background(if (deck.isSynced) accent.copy(alpha = 0.24f) else ConsoleControlSurface)
                .border(1.dp, if (deck.isSynced) accent else ConsoleBorder, RoundedCornerShape(5.dp))
                .clickable(onClick = onSync)
                .testTag("${deckTag}_sync"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Filled.Sync, contentDescription = null, tint = if (deck.isSynced) accent else TextSecondary, modifier = Modifier.size(9.dp))
                Text("SYNC", color = if (deck.isSynced) accent else TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp)
            }
        }
    }
}

@Composable
private fun WideStereoDbMeterBar(
    levelA: Float,
    levelB: Float,
    peakA: Float,
    peakB: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(ConsoleBackgroundDeep)
            .border(0.8.dp, ConsoleBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val cols = 40
            val gap = 2f
            val segW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(1.8f)
            val rowH = ((size.height - 2.5f) * 0.5f).coerceAtLeast(2f)
            val lA = if (isPlaying) levelA.coerceIn(0f, 1f) else 0f
            val lB = if (isPlaying) levelB.coerceIn(0f, 1f) else 0f

            for (c in 0 until cols) {
                val frac = (c + 1f) / cols
                val color = when {
                    frac < 0.62f -> VuGreen
                    frac < 0.84f -> VuYellow
                    else -> VuRed
                }
                val x = c * (segW + gap)
                val litA = lA >= frac * 0.94f || (peakA > 0.05f && abs(peakA - frac) < 0.025f)
                val litB = lB >= frac * 0.94f || (peakB > 0.05f && abs(peakB - frac) < 0.025f)
                drawRoundRect(
                    color = if (litA) color else VuOff,
                    topLeft = Offset(x, 0f),
                    size = Size(segW, rowH),
                    cornerRadius = CornerRadius(1f, 1f)
                )
                drawRoundRect(
                    color = if (litB) color else VuOff,
                    topLeft = Offset(x, rowH + 2.5f),
                    size = Size(segW, rowH),
                    cornerRadius = CornerRadius(1f, 1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("-36", "-22", "-15", "-10", "-5", "0", "+6", "+15", "+24", "+30").forEach { db ->
                Text(
                    text = db,
                    color = if (db == "+30") VuRed else if (db == "0") TextSecondary else TextMuted,
                    fontFamily = MonoFontFamily,
                    fontSize = 5.5.sp
                )
            }
        }
    }
}

@Composable
private fun HorizontalMiniSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pad = 6f
                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                fun push(x: Float) {
                    latestOnChange(((x - pad) / usable).coerceIn(0f, 1f))
                }
                down.consume()
                push(down.position.x)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    change.consume()
                    push(change.position.x)
                }
            }
        }
    ) {
        val cy = size.height * 0.5f
        val pad = 6f
        val trackW = (size.width - pad * 2f).coerceAtLeast(4f)
        drawLine(color = ConsoleRecessedTrack, start = Offset(pad, cy), end = Offset(pad + trackW, cy), strokeWidth = 4f, cap = StrokeCap.Round)
        val thumbX = pad + clamped * trackW
        drawLine(color = accentColor, start = Offset(pad, cy), end = Offset(thumbX, cy), strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(MetallicLight, MetallicDark, MetallicMid)),
            topLeft = Offset(thumbX - 4f, cy - 6f),
            size = Size(8f, 12f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}
