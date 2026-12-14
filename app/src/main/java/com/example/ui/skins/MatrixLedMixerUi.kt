package com.example.ui.skins

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.MediaPickerTab
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.ui.components.CurvedArcCrossfader
import com.example.ui.components.DualLayerSpectrumWaveform
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.LedStripFader
import com.example.ui.components.LedVuMeter
import com.example.ui.components.SwipeableSkinTrackHeader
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
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.VuGreen
import com.example.ui.theme.VuOff
import com.example.ui.theme.VuRed
import com.example.ui.theme.VuYellow
import com.example.viewmodel.MixerViewModel
import kotlin.math.roundToInt

/**
 * Skin 8: Matrix LED Dual-Rack Mixer (Matches reference 661353.jpg).
 * Features 6 vertical LED-lit channel strip faders per deck (GAIN, HIGH, MID-HIGH, MID, BASS,
 * FILTER), dual horizontal stereo LED level bars beneath the faders, outer TEMPO/PITCH + XY pad,
 * and tall stereo CLIP/VU meters flanking volume faders, MASTER VOL / CUE MIX / BOOTH, and curved
 * crossfader.
 */
@Composable
fun MatrixLedMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
            .testTag("skin_matrix_led_dual"),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        MatrixLedDeckPanel(
            deck = uiState.deckA,
            libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            isLeft = true,
            viewModel = viewModel,
            modifier = Modifier.weight(0.37f)
        )

        MatrixLedCenterConsole(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(0.26f)
        )

        MatrixLedDeckPanel(
            deck = uiState.deckB,
            libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                uiState.remoteCatalogTracks.isNotEmpty()
            ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
            isLeft = false,
            viewModel = viewModel,
            modifier = Modifier.weight(0.37f)
        )
    }
}

@Composable
private fun MatrixLedDeckPanel(
    deck: DeckUiState,
    libraryCount: Int,
    isLeft: Boolean,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val accent = if (isLeft) DeckACyan else DeckBCrimson
    val filterAccent = if (isLeft) FilterAmber else FilterCoral
    val deckTag = if (isLeft) "deck_a" else "deck_b"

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
            deckLabel = "Deck ${deck.deckId.name}",
            onSeekFraction = { viewModel.seekDeckFraction(deck.deckId, it) },
            onEmptyTap = { viewModel.setTrackPickerDeck(deck.deckId) },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        )

        // Outer Tempo/Pitch + XY column and 6-Strip Vertical LED Faders + Dual Horizontal LED Bars + Optional Embedded Video Viewport
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLeft) {
                MatrixTempoAndXyColumn(
                    deck = deck,
                    accent = accent,
                    viewModel = viewModel,
                    modifier = Modifier.width(50.dp).fillMaxHeight()
                )
            }

            if (!isLeft && deck.showEmbeddedVideo) {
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
                    modifier = Modifier.weight(0.40f).fillMaxHeight()
                )
            }

            Column(
                modifier = Modifier
                    .weight(if (deck.showEmbeddedVideo) 0.60f else 1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 6 Vertical LED-Lit Channel Strip Faders
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MatrixFaderSlot("GAIN", "", deck.gain, 0.7f, false, accent, deckTag, { viewModel.setDeckGain(deck.deckId, it) }, Modifier.weight(1f))
                    MatrixFaderSlot("HIGH", stringResource(R.string.eq_high_mm), deck.eqHigh, 0.5f, true, accent, deckTag, { viewModel.setDeckEqHigh(deck.deckId, it) }, Modifier.weight(1f))
                    MatrixFaderSlot("MID-HIGH", "", deck.eqMidHigh, 0.5f, true, accent, deckTag, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, Modifier.weight(1f))
                    MatrixFaderSlot("MID", stringResource(R.string.eq_mid_mm), deck.eqMid, 0.5f, true, accent, deckTag, { viewModel.setDeckEqMid(deck.deckId, it) }, Modifier.weight(1f))
                    MatrixFaderSlot("BASS", stringResource(R.string.eq_low_mm), deck.eqLow, 0.5f, true, accent, deckTag, { viewModel.setDeckEqLow(deck.deckId, it) }, Modifier.weight(1f))
                    MatrixFaderSlot("FILTER", stringResource(R.string.eq_filter_mm), deck.filter, 0.5f, true, filterAccent, deckTag, { viewModel.setDeckFilter(deck.deckId, it) }, Modifier.weight(1f))
                }

                // Dual Horizontal Stereo LED Level Bars
                DualHorizontalLedBar(
                    level = deck.vuLevel,
                    peak = deck.vuPeak,
                    isPlaying = deck.isPlaying,
                    accentColor = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ConsoleBackgroundDeep)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(5.dp))
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                )
            }

            if (isLeft && deck.showEmbeddedVideo) {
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
                    modifier = Modifier.weight(0.40f).fillMaxHeight()
                )
            }

            if (!isLeft) {
                MatrixTempoAndXyColumn(
                    deck = deck,
                    accent = accent,
                    viewModel = viewModel,
                    modifier = Modifier.width(50.dp).fillMaxHeight()
                )
            }
        }

        // Bottom Transport Row: Lock | - 4 + | Play | CUE | SYNC | LOOP IN/OUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isShiftLocked) FilterAmber.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isShiftLocked) FilterAmber else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleShiftLock(deck.deckId) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.isShiftLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = stringResource(R.string.shift_lock_desc),
                    tint = if (deck.isShiftLocked) FilterAmber else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ConsoleControlSurface)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { viewModel.stepLoopBeats(deck.deckId, -1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.loop_decrease_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
                Text(
                    text = "${deck.loopBeats}",
                    color = TextPrimary,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { viewModel.stepLoopBeats(deck.deckId, 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.loop_increase_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isPlaying) accent else ConsoleControlSurface)
                    .border(1.dp, accent, RoundedCornerShape(7.dp))
                    .clickable { viewModel.togglePlayPause(deck.deckId) }
                    .testTag("${deckTag}_matrix_play"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (deck.isPlaying) R.string.pause_desc else R.string.play_desc),
                    tint = if (deck.isPlaying) ConsoleBackgroundDeep else accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(FilterAmber.copy(alpha = 0.16f))
                    .border(1.dp, FilterAmber, RoundedCornerShape(7.dp))
                    .clickable { viewModel.triggerCue(deck.deckId) },
                contentAlignment = Alignment.Center
            ) {
                Text("CUE", color = FilterAmber, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            }

            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isSynced) accent.copy(alpha = 0.25f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isSynced) accent else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleSync(deck.deckId) },
                contentAlignment = Alignment.Center
            ) {
                Text("SYNC", color = if (deck.isSynced) accent else TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
            }

            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isLoopActive) accent.copy(alpha = 0.24f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isLoopActive) accent else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleLoop(deck.deckId) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LOOP\nIN/OUT",
                    color = if (deck.isLoopActive) accent else TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MatrixTempoAndXyColumn(
    deck: DeckUiState,
    accent: Color,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TEMPO /\nPITCH",
            color = TextSecondary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            lineHeight = 7.5.sp,
            textAlign = TextAlign.Center
        )
        VerticalPitchSlider(
            pitchPercent = deck.pitchPercent,
            onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
            accentColor = accent,
            modifier = Modifier.weight(0.70f).fillMaxWidth()
        )
        Text("+/-16%", color = TextMuted, fontFamily = MonoFontFamily, fontSize = 6.5.sp)
        XyFxPad(
            x = deck.xyX,
            y = deck.xyY,
            selectedFx = deck.selectedFx,
            isShiftLocked = deck.isShiftLocked,
            accentColor = accent,
            deckLabel = "Deck ${deck.deckId.name}",
            onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
            onRelease = { viewModel.onXyPadRelease(deck.deckId) },
            modifier = Modifier.weight(0.30f).fillMaxWidth()
        )
    }
}

@Composable
private fun MatrixFaderSlot(
    titleEn: String,
    titleMm: String,
    value: Float,
    defaultValue: Float,
    isBipolar: Boolean,
    accent: Color,
    deckTag: String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(ConsoleBackgroundDeep.copy(alpha = 0.55f))
            .border(0.7.dp, ConsoleBorder, RoundedCornerShape(6.dp))
            .padding(vertical = 3.dp, horizontal = 1.dp)
    ) {
        LedStripFader(
            value = value,
            defaultValue = defaultValue,
            onValueChange = onChange,
            accentColor = accent,
            primaryLabel = titleEn,
            secondaryLabel = titleMm.ifEmpty { null },
            isBipolar = isBipolar,
            accessibilityLabel = "$deckTag $titleEn fader",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun DualHorizontalLedBar(
    level: Float,
    peak: Float,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cols = 30
        val gap = 2.2f
        val segW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(2f)
        val rowH = (size.height - 3f) * 0.5f
        val l1 = if (isPlaying) level.coerceIn(0f, 1f) else 0f
        val l2 = if (isPlaying) (level * 0.92f).coerceIn(0f, 1f) else 0f

        for (c in 0 until cols) {
            val frac = (c + 1f) / cols
            val baseColor = when {
                frac < 0.35f -> accentColor
                frac < 0.65f -> VuGreen
                frac < 0.85f -> VuYellow
                else -> VuRed
            }
            val x = c * (segW + gap)
            val litTop = l1 >= frac * 0.95f || (peak > 0.05f && kotlin.math.abs(peak - frac) < 0.035f)
            val litBot = l2 >= frac * 0.95f
            drawRoundRect(
                color = if (litTop) baseColor else VuOff,
                topLeft = Offset(x, 0f),
                size = Size(segW, rowH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
            drawRoundRect(
                color = if (litBot) baseColor else VuOff,
                topLeft = Offset(x, rowH + 3f),
                size = Size(segW, rowH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
        }
    }
}

@Composable
private fun MatrixLedCenterConsole(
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
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Top BPM, Beat dots, TAP/SYNC/KeyLock header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ConsoleBackgroundDeep)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (uiState.deckA.isSynced) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                        .border(1.dp, if (uiState.deckA.isSynced) DeckACyan else ConsoleBorder, RoundedCornerShape(5.dp))
                        .clickable { viewModel.toggleSync(DeckId.A) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.sync_deck_a_desc), tint = DeckACyan, modifier = Modifier.size(13.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("-", color = TextSecondary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.clickable { viewModel.nudgeBpm(-1f) }.padding(horizontal = 4.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { viewModel.tapTempo() }) {
                        Text("${uiState.masterBpm.roundToInt()}", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 16.sp)
                        Text("BPM", color = TextSecondary, fontFamily = DisplayFontFamily, fontSize = 7.sp)
                    }
                    Text("+", color = TextSecondary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.clickable { viewModel.nudgeBpm(1f) }.padding(horizontal = 4.dp))
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (uiState.deckB.isSynced) DeckBCrimson.copy(alpha = 0.22f) else ConsoleControlSurface)
                        .border(1.dp, if (uiState.deckB.isSynced) DeckBCrimson else ConsoleBorder, RoundedCornerShape(5.dp))
                        .clickable { viewModel.toggleSync(DeckId.B) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.sync_deck_b_desc), tint = DeckBCrimson, modifier = Modifier.size(13.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (i in 0 until 4) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (uiState.beatStep == i) DeckACyan else ConsoleBorder)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleControlSurface)
                        .border(0.8.dp, ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable { viewModel.tapTempo() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("TAP", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.deckA.isSynced || uiState.deckB.isSynced) DeckACyan.copy(alpha = 0.2f) else ConsoleControlSurface)
                        .border(0.8.dp, DeckACyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .clickable {
                            viewModel.toggleSync(DeckId.A)
                            viewModel.toggleSync(DeckId.B)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("SYNC", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.2f) else ConsoleControlSurface)
                        .border(0.8.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable { viewModel.toggleKeyLock() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.key_lock_label), color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary, fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp)
                }
            }
        }

        // Dual tall CLIP VU meters flanking Volume Faders + Lower Utility Faders (MASTER VOL, CUE MIX, BOOTH)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Left dual VU columns with CLIP
            Column(modifier = Modifier.width(22.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CLIP", color = if (uiState.deckA.vuPeak > 0.88f) VuRed else TextMuted, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp)
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    LedVuMeter(level = uiState.deckA.vuLevel, peak = uiState.deckA.vuPeak, segments = 20, modifier = Modifier.weight(1f).fillMaxHeight())
                    LedVuMeter(level = uiState.deckA.vuLevel * 0.94f, peak = uiState.deckA.vuPeak, segments = 20, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }

            // Center column: top horizontal meter + 2 channel faders + 3 lower utility faders
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DualHorizontalLedBar(
                    level = maxOf(uiState.deckA.vuLevel, uiState.deckB.vuLevel),
                    peak = maxOf(uiState.deckA.vuPeak, uiState.deckB.vuPeak),
                    isPlaying = uiState.deckA.isPlaying || uiState.deckB.isPlaying,
                    accentColor = DeckACyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleBackgroundDeep)
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                )

                Row(
                    modifier = Modifier.weight(0.58f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VerticalChannelFader(
                        value = uiState.deckA.volume,
                        onValueChange = { viewModel.setDeckVolume(DeckId.A, it) },
                        accentColor = DeckACyan,
                        isMuted = false,
                        accessibilityLabel = "Matrix Deck A volume fader",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    VerticalChannelFader(
                        value = uiState.deckB.volume,
                        onValueChange = { viewModel.setDeckVolume(DeckId.B, it) },
                        accentColor = DeckBCrimson,
                        isMuted = false,
                        accessibilityLabel = "Matrix Deck B volume fader",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }

                // 3 lower utility vertical faders: MASTER VOL | CUE MIX | BOOTH
                Row(
                    modifier = Modifier.weight(0.42f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MASTER", color = TextSecondary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 5.8.sp, maxLines = 1)
                        VerticalChannelFader(
                            value = uiState.masterVolume,
                            onValueChange = { viewModel.setMasterVolume(it) },
                            accentColor = DeckACyan,
                            isMuted = false,
                            accessibilityLabel = "Master volume fader",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CUE MIX", color = TextSecondary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 5.8.sp, maxLines = 1)
                        VerticalChannelFader(
                            value = uiState.cueMix,
                            onValueChange = { viewModel.setCueMix(it) },
                            accentColor = FilterAmber,
                            isMuted = false,
                            accessibilityLabel = "Cue mix fader",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BOOTH", color = TextSecondary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 5.8.sp, maxLines = 1)
                        VerticalChannelFader(
                            value = uiState.boothVolume,
                            onValueChange = { viewModel.setBoothVolume(it) },
                            accentColor = DeckBCrimson,
                            isMuted = false,
                            accessibilityLabel = "Booth volume fader",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }
            }

            // Right dual VU columns with CLIP
            Column(modifier = Modifier.width(22.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CLIP", color = if (uiState.deckB.vuPeak > 0.88f) VuRed else TextMuted, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp)
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    LedVuMeter(level = uiState.deckB.vuLevel * 0.94f, peak = uiState.deckB.vuPeak, segments = 20, modifier = Modifier.weight(1f).fillMaxHeight())
                    LedVuMeter(level = uiState.deckB.vuLevel, peak = uiState.deckB.vuPeak, segments = 20, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().height(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("CROSSFADER", color = TextSecondary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp)
            CurvedArcCrossfader(
                value = uiState.crossfader,
                onValueChange = { viewModel.setCrossfader(it) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("matrix_crossfader")
            )
        }
    }
}
