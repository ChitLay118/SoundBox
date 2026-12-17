package com.example.ui.skins

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.MediaPickerTab
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.ui.components.DualLayerSpectrumWaveform
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.HorizontalCrossfader
import com.example.ui.components.SwipeableSkinTrackHeader
import com.example.ui.components.VerticalPitchSlider
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.ConsoleRecessedTrack
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.viewmodel.MixerViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Skin 10: Portrait Pro Power Amp Flightcase Stack (matches attached pro-audio rack photo 1:1).
 *
 * - Locked to Portrait orientation automatically in MainActivity when active.
 * - Main UI displays the full flightcase amp stack crystal-clear with pinch/button Zoom In & Out.
 * - All hardware controls, faders, switches, LEDs, and VU meters work directly on the full rack
 *   whether playing Deck A, Deck B, or both simultaneously.
 * - Double-tapping any individual rack unit opens a magnified Solo Unit Control view where every
 *   control stays live and larger to adjust.
 * - Outside the rack picture sits a single "Music" bottom button that opens the DJ Deck A/B
 *   playback, Crossfader, and Master Volume sheet.
 */
@Composable
fun ProAmpRack10MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    var seqPowerA by remember { mutableStateOf(true) }
    var seqPowerB by remember { mutableStateOf(true) }
    val ampPowerA = remember { mutableStateListOf(true, true, true, true, true) }
    val ampPowerB = remember { mutableStateListOf(true, true, true, true, true) }

    var focusedUnit by remember { mutableStateOf<RackUnitId?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

    // Smart deck binding: if only A or only B has a track/video, both rack columns control & meter
    // the active deck; once both A and B are loaded, Left = A and Right = B independently.
    val hasDeckA = uiState.deckA.track != null || uiState.deckA.hasVideoLoaded
    val hasDeckB = uiState.deckB.track != null || uiState.deckB.hasVideoLoaded
    val leftTargetDeck = when {
        hasDeckA -> uiState.deckA
        hasDeckB -> uiState.deckB
        else -> uiState.deckA
    }
    val rightTargetDeck = when {
        hasDeckB -> uiState.deckB
        hasDeckA -> uiState.deckA
        else -> uiState.deckB
    }

    fun toggleDeckPower(targetDeck: DeckUiState, isLeftColumn: Boolean) {
        val currentFlag = if (isLeftColumn) seqPowerA else seqPowerB
        val nextFlag = !currentFlag
        if (isLeftColumn) seqPowerA = nextFlag else seqPowerB = nextFlag
        if (!nextFlag) {
            if (targetDeck.volume > 0.02f) {
                if (targetDeck.deckId == DeckId.A) savedVolA = targetDeck.volume else savedVolB = targetDeck.volume
            }
            viewModel.setDeckVolume(targetDeck.deckId, 0f)
        } else {
            val restore = if (targetDeck.deckId == DeckId.A) savedVolA else savedVolB
            viewModel.setDeckVolume(targetDeck.deckId, restore.coerceAtLeast(0.7f))
        }
    }

    fun toggleAmpStage(targetDeck: DeckUiState, isLeftColumn: Boolean, stageIdx: Int) {
        val list = if (isLeftColumn) ampPowerA else ampPowerB
        list[stageIdx] = !list[stageIdx]
        if (stageIdx == 4) {
            if (!list[4]) {
                if (targetDeck.volume > 0.02f) {
                    if (targetDeck.deckId == DeckId.A) savedVolA = targetDeck.volume else savedVolB = targetDeck.volume
                }
                viewModel.setDeckVolume(targetDeck.deckId, 0f)
            } else {
                val restore = if (targetDeck.deckId == DeckId.A) savedVolA else savedVolB
                viewModel.setDeckVolume(targetDeck.deckId, restore.coerceAtLeast(0.7f))
            }
        }
    }

    BackHandler(enabled = focusedUnit != null || showMusicSheet) {
        when {
            focusedUnit != null -> focusedUnit = null
            showMusicSheet -> showMusicSheet = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0C10), ConsoleBackgroundDeep)))
            .testTag("skin_pro_power_amp_rack")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Main Portrait Rack Picture Viewport (Pinch-to-Zoom + Pan + Double-Tap any unit)
            RackPinchZoomViewport(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                PortraitFlightcaseAmpRack(
                    uiState = uiState,
                    viewModel = viewModel,
                    leftTargetDeck = leftTargetDeck,
                    rightTargetDeck = rightTargetDeck,
                    seqPowerA = seqPowerA,
                    seqPowerB = seqPowerB,
                    ampPowerA = ampPowerA,
                    ampPowerB = ampPowerB,
                    onToggleDeckPower = ::toggleDeckPower,
                    onToggleAmpStage = ::toggleAmpStage,
                    onDoubleTapUnit = { unitId -> focusedUnit = unitId },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ONLY ONE button outside the rack at the bottom: "Music"
            RackMusicBottomBar(
                isDeckAPlaying = uiState.deckA.isPlaying,
                isDeckBPlaying = uiState.deckB.isPlaying,
                onClick = { showMusicSheet = true }
            )
        }

        // Solo Unit Magnified Modal (opens on double-tap of any individual rack unit)
        AnimatedVisibility(
            visible = focusedUnit != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            focusedUnit?.let { unitId ->
                SoloRackUnitOverlay(
                    unitId = unitId,
                    uiState = uiState,
                    viewModel = viewModel,
                    leftTargetDeck = leftTargetDeck,
                    rightTargetDeck = rightTargetDeck,
                    seqPowerA = seqPowerA,
                    seqPowerB = seqPowerB,
                    ampPowerA = ampPowerA,
                    ampPowerB = ampPowerB,
                    onToggleDeckPower = ::toggleDeckPower,
                    onToggleAmpStage = ::toggleAmpStage,
                    onSelectUnit = { focusedUnit = it },
                    onDismiss = { focusedUnit = null }
                )
            }
        }

        // Music & DJ Deck A/B Control Sheet (opens when tapping bottom "Music" button)
        AnimatedVisibility(
            visible = showMusicSheet,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            MusicControlSheetOverlay(
                uiState = uiState,
                viewModel = viewModel,
                onDismiss = { showMusicSheet = false }
            )
        }
    }
}

@Composable
internal fun RackPinchZoomViewport(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clipToBounds()
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var isPanActive = false
                    var dragDist = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        if (pointerCount >= 2) {
                            isPanActive = true
                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 3.5f)
                            val snappedScale = if (newScale <= 1.04f) 1f else newScale
                            val maxPanX = (size.width * (snappedScale - 1f)) * 0.52f
                            val maxPanY = (size.height * (snappedScale - 1f)) * 0.52f
                            zoomScale = snappedScale
                            panOffset = if (snappedScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                )
                            }
                            event.changes.forEach { it.consume() }
                        } else if (zoomScale > 1.02f) {
                            val primary = event.changes.firstOrNull { it.id == firstDown.id }
                                ?: event.changes.firstOrNull()
                            if (primary != null && primary.pressed && !primary.isConsumed && primary.positionChanged()) {
                                val delta = primary.positionChange()
                                dragDist += delta.getDistance()
                                if (isPanActive || dragDist > slop) {
                                    isPanActive = true
                                    val maxPanX = (size.width * (zoomScale - 1f)) * 0.52f
                                    val maxPanY = (size.height * (zoomScale - 1f)) * 0.52f
                                    panOffset = Offset(
                                        x = (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                        y = (panOffset.y + delta.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                    primary.consume()
                                }
                            }
                        }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            }
    ) {
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (zoomScale <= 1.02f) Modifier.verticalScroll(scrollState) else Modifier
                )
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                },
            contentAlignment = Alignment.TopCenter
        ) {
            content()
        }
    }
}

@Composable
internal fun RackMusicBottomBar(
    isDeckAPlaying: Boolean,
    isDeckBPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val anyPlaying = isDeckAPlaying || isDeckBPlaying
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF16202E), Color(0xFF1D283A), Color(0xFF16202E))
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = if (anyPlaying) DeckACyan else ConsoleBorder,
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 28.dp)
                .testTag("rack10_music_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = stringResource(R.string.rack10_music_button),
                tint = if (anyPlaying) DeckACyan else TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.rack10_music_button),
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            )
            if (isDeckAPlaying || isDeckBPlaying) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (isDeckAPlaying) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(DeckACyan))
                    }
                    if (isDeckBPlaying) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(DeckBCrimson))
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitFlightcaseAmpRack(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    leftTargetDeck: DeckUiState,
    rightTargetDeck: DeckUiState,
    seqPowerA: Boolean,
    seqPowerB: Boolean,
    ampPowerA: List<Boolean>,
    ampPowerB: List<Boolean>,
    onToggleDeckPower: (DeckUiState, Boolean) -> Unit,
    onToggleAmpStage: (DeckUiState, Boolean, Int) -> Unit,
    onDoubleTapUnit: (RackUnitId) -> Unit,
    modifier: Modifier = Modifier
) {
    val rackActiveLeft = seqPowerA && leftTargetDeck.volume > 0.01f
    val rackActiveRight = seqPowerB && rightTargetDeck.volume > 0.01f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(RackChassisBlack)
            .border(2.5.dp, Color(0xFF282C33), RoundedCornerShape(6.dp))
            .padding(3.dp)
            .testTag("pro_amp_flightcase_rack")
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            RackSideSteelRail(modifier = Modifier.width(8.dp).fillMaxHeight())

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // BAY 1: Top Processing Units
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TopProcessingRackColumn(
                        deck = leftTargetDeck,
                        isLeftColumn = true,
                        baseVoltage = 220,
                        isPoweredOn = rackActiveLeft,
                        isLinkedEq = uiState.linkEqChAB,
                        beatStep = uiState.beatStep,
                        accent = if (leftTargetDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson,
                        deckTag = "rack_left",
                        rightProcessorBadge = "X-1250",
                        onTogglePower = { onToggleDeckPower(leftTargetDeck, true) },
                        onToggleLinkEq = { viewModel.toggleLinkEqChAB() },
                        onDoubleTapUnit = onDoubleTapUnit,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                    TopProcessingRackColumn(
                        deck = rightTargetDeck,
                        isLeftColumn = false,
                        baseVoltage = 222,
                        isPoweredOn = rackActiveRight,
                        isLinkedEq = uiState.linkEqChAB,
                        beatStep = uiState.beatStep,
                        accent = if (rightTargetDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan,
                        deckTag = "rack_right",
                        rightProcessorBadge = "X-1000",
                        onTogglePower = { onToggleDeckPower(rightTargetDeck, false) },
                        onToggleLinkEq = { viewModel.toggleLinkEqChAB() },
                        onDoubleTapUnit = onDoubleTapUnit,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }

                RackSteelCrossbar()

                // BAY 2: 5 Stacked NPE Power Amplifiers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    NpeAmpStackColumn(
                        deck = leftTargetDeck,
                        isLeftColumn = true,
                        fourthModel = "E-5000",
                        isBayPowered = rackActiveLeft,
                        ampPowerStates = ampPowerA,
                        accent = if (leftTargetDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson,
                        deckTag = "rack_left",
                        onToggleAmpStage = { onToggleAmpStage(leftTargetDeck, true, it) },
                        onDoubleTapUnit = onDoubleTapUnit,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                    NpeAmpStackColumn(
                        deck = rightTargetDeck,
                        isLeftColumn = false,
                        fourthModel = "AP-10000",
                        isBayPowered = rackActiveRight,
                        ampPowerStates = ampPowerB,
                        accent = if (rightTargetDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan,
                        deckTag = "rack_right",
                        onToggleAmpStage = { onToggleAmpStage(rightTargetDeck, false, it) },
                        onDoubleTapUnit = onDoubleTapUnit,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }

                RackSteelCrossbar()

                // BAY 3: CA20 / CA50 + COMSON DNA-20K / AT-10000 PRO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CaSubAmpUnit(
                            unitId = RackUnitId.CA20_A,
                            modelText = "CA20",
                            isPoweredOn = rackActiveLeft,
                            knobLeftValue = leftTargetDeck.subBassLevel,
                            knobRightValue = leftTargetDeck.eqLow,
                            vuLevel = leftTargetDeck.vuLevel,
                            vuPeak = leftTargetDeck.vuPeak,
                            onLeftKnobChange = { viewModel.setDeckSubBassLevel(leftTargetDeck.deckId, it) },
                            onRightKnobChange = { viewModel.setDeckEqLow(leftTargetDeck.deckId, it) },
                            deckTag = "rack_left",
                            onDoubleTapUnit = { onDoubleTapUnit(RackUnitId.CA20_A) }
                        )
                        ComsonAtBottomAmpUnit(
                            unitId = RackUnitId.COMSON_DNA20K_A,
                            brandTitle = "COMSON",
                            modelSubtitle = "DNA-20K",
                            isPoweredOn = rackActiveLeft,
                            chAVolume = leftTargetDeck.volume,
                            chBGain = leftTargetDeck.gain,
                            vuLevel = leftTargetDeck.vuLevel,
                            vuPeak = leftTargetDeck.vuPeak,
                            accent = if (leftTargetDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson,
                            deckTag = "rack_left",
                            onChAVolumeChange = { viewModel.setDeckVolume(leftTargetDeck.deckId, it) },
                            onChBGainChange = { viewModel.setDeckGain(leftTargetDeck.deckId, it) },
                            onTogglePower = { onToggleDeckPower(leftTargetDeck, true) },
                            onDoubleTapUnit = { onDoubleTapUnit(RackUnitId.COMSON_DNA20K_A) }
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CaSubAmpUnit(
                            unitId = RackUnitId.CA50_B,
                            modelText = "CA50",
                            isPoweredOn = rackActiveRight,
                            knobLeftValue = rightTargetDeck.subBassLevel,
                            knobRightValue = rightTargetDeck.eqLow,
                            vuLevel = rightTargetDeck.vuLevel,
                            vuPeak = rightTargetDeck.vuPeak,
                            onLeftKnobChange = { viewModel.setDeckSubBassLevel(rightTargetDeck.deckId, it) },
                            onRightKnobChange = { viewModel.setDeckEqLow(rightTargetDeck.deckId, it) },
                            deckTag = "rack_right",
                            onDoubleTapUnit = { onDoubleTapUnit(RackUnitId.CA50_B) }
                        )
                        ComsonAtBottomAmpUnit(
                            unitId = RackUnitId.AT10000_PRO_B,
                            brandTitle = "AT-10000 PRO",
                            modelSubtitle = null,
                            isPoweredOn = rackActiveRight,
                            chAVolume = rightTargetDeck.volume,
                            chBGain = rightTargetDeck.gain,
                            vuLevel = rightTargetDeck.vuLevel,
                            vuPeak = rightTargetDeck.vuPeak,
                            accent = if (rightTargetDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan,
                            deckTag = "rack_right",
                            onChAVolumeChange = { viewModel.setDeckVolume(rightTargetDeck.deckId, it) },
                            onChBGainChange = { viewModel.setDeckGain(rightTargetDeck.deckId, it) },
                            onTogglePower = { onToggleDeckPower(rightTargetDeck, false) },
                            onDoubleTapUnit = { onDoubleTapUnit(RackUnitId.AT10000_PRO_B) }
                        )
                    }
                }
            }

            RackSideSteelRail(modifier = Modifier.width(8.dp).fillMaxHeight())
        }
    }
}

@Composable
private fun TopProcessingRackColumn(
    deck: DeckUiState,
    isLeftColumn: Boolean,
    baseVoltage: Int,
    isPoweredOn: Boolean,
    isLinkedEq: Boolean,
    beatStep: Int,
    accent: Color,
    deckTag: String,
    rightProcessorBadge: String,
    onTogglePower: () -> Unit,
    onToggleLinkEq: () -> Unit,
    onDoubleTapUnit: (RackUnitId) -> Unit,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val liveVolt = if (deck.isPlaying) {
        (baseVoltage - (deck.vuPeak * 2f).roundToInt()).coerceIn(217, 224)
    } else {
        baseVoltage
    }
    val seqUnit = if (isLeftColumn) RackUnitId.SEQ_A else RackUnitId.SEQ_B
    val eqUnit = if (isLeftColumn) RackUnitId.GRAPHIC_EQ_A else RackUnitId.GRAPHIC_EQ_B
    val x442Unit = if (isLeftColumn) RackUnitId.X442_A else RackUnitId.X442_B
    val x1250Unit = if (isLeftColumn) RackUnitId.X1250_A else RackUnitId.X1000_B

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PowerSequencerUnit(
            unitId = seqUnit,
            voltageText = "${liveVolt}V",
            isPoweredOn = isPoweredOn,
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            beatStep = beatStep,
            onTogglePower = onTogglePower,
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(seqUnit) }
        )
        GraphicEqRackUnit(
            unitId = eqUnit,
            bands = deck.graphicEq14,
            eqEnabled = deck.graphicEqEnabled && isPoweredOn,
            gainValue = deck.gain,
            filterValue = deck.filter,
            vuLevel = if (isPoweredOn) deck.vuLevel else 0f,
            accent = accent,
            deckTag = deckTag,
            onBandChange = { idx, v -> viewModel.setGraphicEqBand(deck.deckId, idx, v) },
            onToggleEq = { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) },
            onGainChange = { viewModel.setDeckGain(deck.deckId, it) },
            onFilterChange = { viewModel.setDeckFilter(deck.deckId, it) },
            onDoubleTapUnit = { onDoubleTapUnit(eqUnit) }
        )
        CrossoverKnobUnit(
            unitId = x442Unit,
            leftBadge = "X-442",
            rightBadge = "X-442",
            knobValues = listOf(deck.lowCut, deck.eqLow, deck.eqMid, deck.eqHigh, deck.gain, deck.filter),
            knobDefaults = listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f),
            knobLabels = listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"),
            onKnobChange = { idx, v ->
                when (idx) {
                    0 -> viewModel.setDeckLowCut(deck.deckId, v)
                    1 -> viewModel.setDeckEqLow(deck.deckId, v)
                    2 -> viewModel.setDeckEqMid(deck.deckId, v)
                    3 -> viewModel.setDeckEqHigh(deck.deckId, v)
                    4 -> viewModel.setDeckGain(deck.deckId, v)
                    5 -> viewModel.setDeckFilter(deck.deckId, v)
                }
            },
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            isPoweredOn = isPoweredOn,
            accent = accent,
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(x442Unit) }
        )
        CrossoverKnobUnit(
            unitId = x1250Unit,
            leftBadge = "X-1250",
            rightBadge = rightProcessorBadge,
            knobValues = listOf(deck.subBassLevel, deck.eqSubBass, deck.eqMidHigh, deck.sweepKnob, deck.highCut, deck.fxWetDry),
            knobDefaults = listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f),
            knobLabels = listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"),
            onKnobChange = { idx, v ->
                when (idx) {
                    0 -> viewModel.setDeckSubBassLevel(deck.deckId, v)
                    1 -> viewModel.setDeckEqSubBass(deck.deckId, v)
                    2 -> viewModel.setDeckEqMidHigh(deck.deckId, v)
                    3 -> viewModel.setDeckSweepKnob(deck.deckId, v)
                    4 -> viewModel.setDeckHighCut(deck.deckId, v)
                    5 -> viewModel.setDeckFxWetDry(deck.deckId, v)
                }
            },
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            isPoweredOn = isPoweredOn,
            accent = accent,
            deckTag = deckTag,
            showRightRocker = true,
            rockerState = isLinkedEq,
            onToggleRocker = onToggleLinkEq,
            onDoubleTapUnit = { onDoubleTapUnit(x1250Unit) }
        )
    }
}

@Composable
private fun NpeAmpStackColumn(
    deck: DeckUiState,
    isLeftColumn: Boolean,
    fourthModel: String,
    isBayPowered: Boolean,
    ampPowerStates: List<Boolean>,
    accent: Color,
    deckTag: String,
    onToggleAmpStage: (Int) -> Unit,
    onDoubleTapUnit: (RackUnitId) -> Unit,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val units = if (isLeftColumn) {
        listOf(
            RackUnitId.NPE_XL1200_A,
            RackUnitId.NPE_2200_A,
            RackUnitId.NPE_4000_A,
            RackUnitId.NPE_E5000_A,
            RackUnitId.NPE_MESH_A
        )
    } else {
        listOf(
            RackUnitId.NPE_XL1200_B,
            RackUnitId.NPE_2200_B,
            RackUnitId.NPE_4000_B,
            RackUnitId.NPE_AP10000_B,
            RackUnitId.NPE_MESH_B
        )
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        NpePowerAmpUnit(
            unitId = units[0],
            modelName = "XL-1200",
            useHoneycombMesh = false,
            usePilotLampSwitch = false,
            isPoweredOn = isBayPowered && ampPowerStates[0],
            chAValue = deck.eqHigh,
            chBValue = deck.eqMidHigh,
            chADefault = 0.5f,
            chBDefault = 0.5f,
            chALabel = "HIGH",
            chBLabel = "MID-HI",
            vuLevel = (deck.vuLevel * (0.78f + deck.eqHigh * 0.35f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            unitTag = "xl1200",
            onChAChange = { viewModel.setDeckEqHigh(deck.deckId, it) },
            onChBChange = { viewModel.setDeckEqMidHigh(deck.deckId, it) },
            onTogglePower = { onToggleAmpStage(0) },
            onDoubleTapUnit = { onDoubleTapUnit(units[0]) }
        )
        NpePowerAmpUnit(
            unitId = units[1],
            modelName = "2200",
            useHoneycombMesh = false,
            usePilotLampSwitch = false,
            isPoweredOn = isBayPowered && ampPowerStates[1],
            chAValue = deck.eqMid,
            chBValue = deck.fxRate,
            chADefault = 0.5f,
            chBDefault = 0.5f,
            chALabel = "MID",
            chBLabel = "FX RATE",
            vuLevel = (deck.vuLevel * (0.82f + deck.eqMid * 0.30f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            unitTag = "2200",
            onChAChange = { viewModel.setDeckEqMid(deck.deckId, it) },
            onChBChange = { viewModel.setDeckFxRate(deck.deckId, it) },
            onTogglePower = { onToggleAmpStage(1) },
            onDoubleTapUnit = { onDoubleTapUnit(units[1]) }
        )
        NpePowerAmpUnit(
            unitId = units[2],
            modelName = "4000",
            useHoneycombMesh = false,
            usePilotLampSwitch = false,
            isPoweredOn = isBayPowered && ampPowerStates[2],
            chAValue = deck.eqLow,
            chBValue = deck.eqSubBass,
            chADefault = 0.5f,
            chBDefault = 0.5f,
            chALabel = "BASS",
            chBLabel = "SUB EQ",
            vuLevel = (deck.vuLevel * (0.85f + deck.eqLow * 0.30f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            unitTag = "4000",
            onChAChange = { viewModel.setDeckEqLow(deck.deckId, it) },
            onChBChange = { viewModel.setDeckEqSubBass(deck.deckId, it) },
            onTogglePower = { onToggleAmpStage(2) },
            onDoubleTapUnit = { onDoubleTapUnit(units[2]) }
        )
        NpePowerAmpUnit(
            unitId = units[3],
            modelName = fourthModel,
            useHoneycombMesh = false,
            usePilotLampSwitch = false,
            isPoweredOn = isBayPowered && ampPowerStates[3],
            chAValue = deck.subBassLevel,
            chBValue = deck.fxDepth,
            chADefault = 0.5f,
            chBDefault = 0.5f,
            chALabel = "SUB LVL",
            chBLabel = "FX DEPTH",
            vuLevel = (deck.vuLevel * (0.86f + deck.subBassLevel * 0.30f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            unitTag = fourthModel.lowercase(Locale.US),
            onChAChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
            onChBChange = { viewModel.setDeckFxDepth(deck.deckId, it) },
            onTogglePower = { onToggleAmpStage(3) },
            onDoubleTapUnit = { onDoubleTapUnit(units[3]) }
        )
        NpePowerAmpUnit(
            unitId = units[4],
            modelName = "CH A/B",
            useHoneycombMesh = true,
            usePilotLampSwitch = true,
            isPoweredOn = isBayPowered && ampPowerStates[4],
            chAValue = deck.volume,
            chBValue = deck.gain,
            chADefault = 0.85f,
            chBDefault = 0.7f,
            chALabel = "VOLUME",
            chBLabel = "GAIN",
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            unitTag = "mesh_stage",
            onChAChange = { viewModel.setDeckVolume(deck.deckId, it) },
            onChBChange = { viewModel.setDeckGain(deck.deckId, it) },
            onTogglePower = { onToggleAmpStage(4) },
            onDoubleTapUnit = { onDoubleTapUnit(units[4]) }
        )
    }
}

/**
 * Full-width Solo Magnified Unit Overlay opened when the user double-taps any single machine
 * in the rack. Every control on the magnified unit remains 100% interactive.
 */
@Composable
private fun SoloRackUnitOverlay(
    unitId: RackUnitId,
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    leftTargetDeck: DeckUiState,
    rightTargetDeck: DeckUiState,
    seqPowerA: Boolean,
    seqPowerB: Boolean,
    ampPowerA: List<Boolean>,
    ampPowerB: List<Boolean>,
    onToggleDeckPower: (DeckUiState, Boolean) -> Unit,
    onToggleAmpStage: (DeckUiState, Boolean, Int) -> Unit,
    onSelectUnit: (RackUnitId) -> Unit,
    onDismiss: () -> Unit
) {
    val isLeftColumn = unitId.deckId == DeckId.A
    val deck = if (isLeftColumn) leftTargetDeck else rightTargetDeck
    val accent = if (deck.deckId == DeckId.A) DeckACyan else DeckBCrimson
    val rackActive = (if (isLeftColumn) seqPowerA else seqPowerB) && deck.volume > 0.01f
    val ampPowers = if (isLeftColumn) ampPowerA else ampPowerB
    val deckTag = "solo_${unitId.name.lowercase(Locale.US)}"
    val entries = RackUnitId.entries
    val idx = entries.indexOf(unitId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905070A))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 20.dp)
            .testTag("rack10_solo_unit_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsoleElevatedCard)
                .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(10.dp)
                .testTag("rack10_solo_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header bar: Unit Title + Prev/Next + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = unitId.title,
                        color = accent,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "${unitId.subtitle} · Controlling Deck ${deck.deckId.name}",
                        color = TextSecondary,
                        fontFamily = MonoFontFamily,
                        fontSize = 9.5.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                            .clickable {
                                val prev = entries[(idx - 1 + entries.size) % entries.size]
                                onSelectUnit(prev)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("rack10_solo_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = "Previous rack unit",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                            .clickable {
                                val next = entries[(idx + 1) % entries.size]
                                onSelectUnit(next)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("rack10_solo_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Next rack unit",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("rack10_solo_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close_dialog_desc),
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Magnified Hardware Unit Faceplate (Full Portrait Width, 100% Live Controls)
            when (unitId) {
                RackUnitId.SEQ_A, RackUnitId.SEQ_B -> {
                    val baseVolt = if (isLeftColumn) 220 else 222
                    val liveVolt = if (deck.isPlaying) {
                        (baseVolt - (deck.vuPeak * 2f).roundToInt()).coerceIn(217, 224)
                    } else baseVolt
                    PowerSequencerUnit(
                        unitId = unitId,
                        voltageText = "${liveVolt}V",
                        isPoweredOn = rackActive,
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        beatStep = uiState.beatStep,
                        onTogglePower = { onToggleDeckPower(deck, isLeftColumn) },
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                RackUnitId.GRAPHIC_EQ_A, RackUnitId.GRAPHIC_EQ_B -> {
                    GraphicEqRackUnit(
                        unitId = unitId,
                        bands = deck.graphicEq14,
                        eqEnabled = deck.graphicEqEnabled && rackActive,
                        gainValue = deck.gain,
                        filterValue = deck.filter,
                        vuLevel = if (rackActive) deck.vuLevel else 0f,
                        accent = accent,
                        deckTag = deckTag,
                        onBandChange = { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) },
                        onToggleEq = { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) },
                        onGainChange = { viewModel.setDeckGain(deck.deckId, it) },
                        onFilterChange = { viewModel.setDeckFilter(deck.deckId, it) },
                        magnified = true
                    )
                }
                RackUnitId.X442_A, RackUnitId.X442_B -> {
                    CrossoverKnobUnit(
                        unitId = unitId,
                        leftBadge = "X-442",
                        rightBadge = "X-442",
                        knobValues = listOf(deck.lowCut, deck.eqLow, deck.eqMid, deck.eqHigh, deck.gain, deck.filter),
                        knobDefaults = listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f),
                        knobLabels = listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"),
                        onKnobChange = { k, v ->
                            when (k) {
                                0 -> viewModel.setDeckLowCut(deck.deckId, v)
                                1 -> viewModel.setDeckEqLow(deck.deckId, v)
                                2 -> viewModel.setDeckEqMid(deck.deckId, v)
                                3 -> viewModel.setDeckEqHigh(deck.deckId, v)
                                4 -> viewModel.setDeckGain(deck.deckId, v)
                                5 -> viewModel.setDeckFilter(deck.deckId, v)
                            }
                        },
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        isPoweredOn = rackActive,
                        accent = accent,
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                RackUnitId.X1250_A, RackUnitId.X1000_B -> {
                    CrossoverKnobUnit(
                        unitId = unitId,
                        leftBadge = "X-1250",
                        rightBadge = if (isLeftColumn) "X-1250" else "X-1000",
                        knobValues = listOf(deck.subBassLevel, deck.eqSubBass, deck.eqMidHigh, deck.sweepKnob, deck.highCut, deck.fxWetDry),
                        knobDefaults = listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f),
                        knobLabels = listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"),
                        onKnobChange = { k, v ->
                            when (k) {
                                0 -> viewModel.setDeckSubBassLevel(deck.deckId, v)
                                1 -> viewModel.setDeckEqSubBass(deck.deckId, v)
                                2 -> viewModel.setDeckEqMidHigh(deck.deckId, v)
                                3 -> viewModel.setDeckSweepKnob(deck.deckId, v)
                                4 -> viewModel.setDeckHighCut(deck.deckId, v)
                                5 -> viewModel.setDeckFxWetDry(deck.deckId, v)
                            }
                        },
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        isPoweredOn = rackActive,
                        accent = accent,
                        deckTag = deckTag,
                        showRightRocker = true,
                        rockerState = uiState.linkEqChAB,
                        onToggleRocker = { viewModel.toggleLinkEqChAB() },
                        magnified = true
                    )
                }
                RackUnitId.NPE_XL1200_A, RackUnitId.NPE_XL1200_B -> {
                    NpePowerAmpUnit(
                        unitId = unitId,
                        modelName = "XL-1200",
                        useHoneycombMesh = false,
                        usePilotLampSwitch = false,
                        isPoweredOn = rackActive && ampPowers[0],
                        chAValue = deck.eqHigh,
                        chBValue = deck.eqMidHigh,
                        chADefault = 0.5f,
                        chBDefault = 0.5f,
                        chALabel = "HIGH",
                        chBLabel = "MID-HI",
                        vuLevel = (deck.vuLevel * (0.78f + deck.eqHigh * 0.35f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        unitTag = "xl1200",
                        onChAChange = { viewModel.setDeckEqHigh(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckEqMidHigh(deck.deckId, it) },
                        onTogglePower = { onToggleAmpStage(deck, isLeftColumn, 0) },
                        magnified = true
                    )
                }
                RackUnitId.NPE_2200_A, RackUnitId.NPE_2200_B -> {
                    NpePowerAmpUnit(
                        unitId = unitId,
                        modelName = "2200",
                        useHoneycombMesh = false,
                        usePilotLampSwitch = false,
                        isPoweredOn = rackActive && ampPowers[1],
                        chAValue = deck.eqMid,
                        chBValue = deck.fxRate,
                        chADefault = 0.5f,
                        chBDefault = 0.5f,
                        chALabel = "MID",
                        chBLabel = "FX RATE",
                        vuLevel = (deck.vuLevel * (0.82f + deck.eqMid * 0.30f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        unitTag = "2200",
                        onChAChange = { viewModel.setDeckEqMid(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckFxRate(deck.deckId, it) },
                        onTogglePower = { onToggleAmpStage(deck, isLeftColumn, 1) },
                        magnified = true
                    )
                }
                RackUnitId.NPE_4000_A, RackUnitId.NPE_4000_B -> {
                    NpePowerAmpUnit(
                        unitId = unitId,
                        modelName = "4000",
                        useHoneycombMesh = false,
                        usePilotLampSwitch = false,
                        isPoweredOn = rackActive && ampPowers[2],
                        chAValue = deck.eqLow,
                        chBValue = deck.eqSubBass,
                        chADefault = 0.5f,
                        chBDefault = 0.5f,
                        chALabel = "BASS",
                        chBLabel = "SUB EQ",
                        vuLevel = (deck.vuLevel * (0.85f + deck.eqLow * 0.30f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        unitTag = "4000",
                        onChAChange = { viewModel.setDeckEqLow(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckEqSubBass(deck.deckId, it) },
                        onTogglePower = { onToggleAmpStage(deck, isLeftColumn, 2) },
                        magnified = true
                    )
                }
                RackUnitId.NPE_E5000_A, RackUnitId.NPE_AP10000_B -> {
                    NpePowerAmpUnit(
                        unitId = unitId,
                        modelName = if (isLeftColumn) "E-5000" else "AP-10000",
                        useHoneycombMesh = false,
                        usePilotLampSwitch = false,
                        isPoweredOn = rackActive && ampPowers[3],
                        chAValue = deck.subBassLevel,
                        chBValue = deck.fxDepth,
                        chADefault = 0.5f,
                        chBDefault = 0.5f,
                        chALabel = "SUB LVL",
                        chBLabel = "FX DEPTH",
                        vuLevel = (deck.vuLevel * (0.86f + deck.subBassLevel * 0.30f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        unitTag = if (isLeftColumn) "e5000" else "ap10000",
                        onChAChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckFxDepth(deck.deckId, it) },
                        onTogglePower = { onToggleAmpStage(deck, isLeftColumn, 3) },
                        magnified = true
                    )
                }
                RackUnitId.NPE_MESH_A, RackUnitId.NPE_MESH_B -> {
                    NpePowerAmpUnit(
                        unitId = unitId,
                        modelName = "CH A/B",
                        useHoneycombMesh = true,
                        usePilotLampSwitch = true,
                        isPoweredOn = rackActive && ampPowers[4],
                        chAValue = deck.volume,
                        chBValue = deck.gain,
                        chADefault = 0.85f,
                        chBDefault = 0.7f,
                        chALabel = "VOLUME",
                        chBLabel = "GAIN",
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        unitTag = "mesh_stage",
                        onChAChange = { viewModel.setDeckVolume(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckGain(deck.deckId, it) },
                        onTogglePower = { onToggleAmpStage(deck, isLeftColumn, 4) },
                        magnified = true
                    )
                }
                RackUnitId.CA20_A, RackUnitId.CA50_B -> {
                    CaSubAmpUnit(
                        unitId = unitId,
                        modelText = if (isLeftColumn) "CA20" else "CA50",
                        isPoweredOn = rackActive,
                        knobLeftValue = deck.subBassLevel,
                        knobRightValue = deck.eqLow,
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        onLeftKnobChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
                        onRightKnobChange = { viewModel.setDeckEqLow(deck.deckId, it) },
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                RackUnitId.COMSON_DNA20K_A, RackUnitId.AT10000_PRO_B -> {
                    ComsonAtBottomAmpUnit(
                        unitId = unitId,
                        brandTitle = if (isLeftColumn) "COMSON" else "AT-10000 PRO",
                        modelSubtitle = if (isLeftColumn) "DNA-20K" else null,
                        isPoweredOn = rackActive,
                        chAVolume = deck.volume,
                        chBGain = deck.gain,
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        onChAVolumeChange = { viewModel.setDeckVolume(deck.deckId, it) },
                        onChBGainChange = { viewModel.setDeckGain(deck.deckId, it) },
                        onTogglePower = { onToggleDeckPower(deck, isLeftColumn) },
                        magnified = true
                    )
                }
            }

            Text(
                text = stringResource(R.string.rack10_solo_hint),
                color = TextMuted,
                fontFamily = UiFontFamily,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Pop-up DJ Control Sheet triggered by the single bottom "Music" button.
 * Provides simultaneous Deck A & Deck B track loading, Video viewports, Play/Pause, Cue, Sync,
 * Pitch, A/B Crossfader, and Master Volume without cluttering the Rack image.
 */
@Composable
internal fun MusicControlSheetOverlay(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040609))
            .clickable(onClick = onDismiss)
            .testTag("rack10_music_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Brush.verticalGradient(listOf(ConsoleElevatedCard, ConsoleBackgroundDeep)))
                .border(
                    width = 1.dp,
                    color = ConsoleBorder,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState())
                .testTag("rack10_music_sheet_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = DeckACyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.rack10_music_sheet_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ConsoleControlSurface)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("rack10_music_sheet_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close_dialog_desc),
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Deck A Player Card
            SheetDeckPlayerCard(
                deck = uiState.deckA,
                libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
                accent = DeckACyan,
                deckTag = "sheet_deck_a",
                viewModel = viewModel
            )

            // Deck B Player Card
            SheetDeckPlayerCard(
                deck = uiState.deckB,
                libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
                accent = DeckBCrimson,
                deckTag = "sheet_deck_b",
                viewModel = viewModel
            )

            // A <-> B Crossfader + Master Volume + BPM/KeyLock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleDeckSurface)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "A",
                        color = DeckACyan,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                    HorizontalCrossfader(
                        value = uiState.crossfader,
                        onValueChange = { viewModel.setCrossfader(it) },
                        accessibilityLabel = "Deck A B Crossfader",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("rack10_external_crossfader")
                    )
                    Text(
                        text = "B",
                        color = DeckBCrimson,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Master Volume",
                        tint = FilterAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "MASTER",
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    HorizontalMasterVolumeSlider(
                        value = uiState.masterVolume,
                        onValueChange = { viewModel.setMasterVolume(it) },
                        accentColor = FilterAmber,
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .testTag("rack10_external_master_volume")
                    )
                    Text(
                        text = "${(uiState.masterVolume * 100f).roundToInt()}%",
                        color = FilterAmber,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(38.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ConsoleControlSurface)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                                .clickable { viewModel.nudgeBpm(-1f) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("-1", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                        Text(
                            text = "BPM ${uiState.masterBpm.roundToInt()}",
                            color = TextPrimary,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ConsoleControlSurface)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                                .clickable { viewModel.nudgeBpm(1f) }
                        ) {
                            Text(
                                "+1",
                                color = TextPrimary,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (uiState.keyLockEnabled) DeckACyan.copy(alpha = 0.2f) else ConsoleControlSurface)
                            .border(1.dp, if (uiState.keyLockEnabled) DeckACyan else ConsoleBorder, RoundedCornerShape(6.dp))
                            .clickable { viewModel.toggleKeyLock() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("rack10_key_lock"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                contentDescription = stringResource(R.string.key_lock_desc),
                                tint = if (uiState.keyLockEnabled) DeckACyan else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.key_lock_label),
                                color = if (uiState.keyLockEnabled) DeckACyan else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetDeckPlayerCard(
    deck: DeckUiState,
    libraryCount: Int,
    effectiveBpm: Float,
    accent: Color,
    deckTag: String,
    viewModel: MixerViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ConsoleDeckSurface)
            .border(
                width = 1.dp,
                color = if (deck.isPlaying) accent.copy(alpha = 0.7f) else ConsoleBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (deck.showEmbeddedVideo) 118.dp else 56.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    compactOverlay = true,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            } else {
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
                    deckLabel = "DECK ${deck.deckId.name}",
                    onSeekFraction = { viewModel.seekDeckFraction(deck.deckId, it) },
                    onEmptyTap = { viewModel.setTrackPickerDeck(deck.deckId) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            VerticalPitchSlider(
                pitchPercent = deck.pitchPercent,
                onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                accentColor = accent,
                maxPercentLabel = "16%",
                accessibilityLabel = "Deck ${deck.deckId.name} Pitch",
                modifier = Modifier.width(34.dp).fillMaxHeight()
            )
        }

        // Channel Volume + BPM + Play/Pause/Cue/Sync
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%.1f BPM", effectiveBpm),
                color = accent,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp
            )
            HorizontalMasterVolumeSlider(
                value = deck.volume,
                onValueChange = { viewModel.setDeckVolume(deck.deckId, it) },
                accentColor = accent,
                modifier = Modifier.weight(1f).height(22.dp)
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isPlaying) accent else ConsoleControlSurface)
                    .border(1.dp, if (deck.isPlaying) accent else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.togglePlayPause(deck.deckId) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("${deckTag}_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(if (deck.isPlaying) R.string.pause_desc else R.string.play_desc),
                        tint = if (deck.isPlaying) ConsoleBackgroundDeep else TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (deck.isPlaying) "PAUSE" else "PLAY",
                        color = if (deck.isPlaying) ConsoleBackgroundDeep else TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ConsoleControlSurface)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.triggerCue(deck.deckId) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("${deckTag}_cue"),
                contentAlignment = Alignment.Center
            ) {
                Text("CUE", color = FilterAmber, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isSynced) accent.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isSynced) accent else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleSync(deck.deckId) }
                    .padding(horizontal = 9.dp, vertical = 8.dp)
                    .testTag("${deckTag}_sync"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = "Sync Deck ${deck.deckId.name}",
                    tint = if (deck.isSynced) accent else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun RackSideSteelRail(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color(0xFF171A1F))) {
        val cx = size.width / 2f
        val step = 16.dp.toPx()
        var y = step * 0.5f
        while (y < size.height - 4f) {
            drawCircle(
                color = Color(0xFF8C94A0),
                radius = 1.6f,
                center = Offset(cx, y)
            )
            y += step
        }
    }
}

@Composable
private fun RackSteelCrossbar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2B2F37), Color(0xFF121418), Color(0xFF262A31))
                )
            )
            .border(0.5.dp, Color(0xFF393E47))
    )
}

@Composable
private fun HorizontalMasterVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .semantics { contentDescription = "Master Volume Slider" }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { latestOnChange(0.85f) })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pad = 10f
                    val usable = (size.width - pad * 2f).coerceAtLeast(10f)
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
        val cy = size.height / 2f
        val pad = 10f
        val usable = (size.width - pad * 2f).coerceAtLeast(10f)
        drawRoundRect(
            color = ConsoleRecessedTrack,
            topLeft = Offset(pad, cy - 3.5f),
            size = Size(usable, 7f),
            cornerRadius = CornerRadius(3.5f, 3.5f)
        )
        val thumbX = pad + clamped * usable
        drawLine(
            color = accentColor,
            start = Offset(pad, cy),
            end = Offset(thumbX, cy),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )
        val capW = 14f
        val capH = (size.height * 0.85f).coerceIn(14f, 22f)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(MetallicDark, MetallicLight, MetallicDark)),
            topLeft = Offset(thumbX - capW / 2f, cy - capH / 2f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(3.5f, 3.5f)
        )
        drawLine(
            color = accentColor,
            start = Offset(thumbX, cy - capH * 0.34f),
            end = Offset(thumbX, cy + capH * 0.34f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }
}
