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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.MixerUiState
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.viewmodel.MixerViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Skin 11: Portrait Touring Flightcase Rack (ProTech EQ-215 / DBX 231, dbx 234XL / NA Crossovers,
 * OK AUDIO SOUND, MS Music Sound, AP-10000 / NPE 4000/E-5000, Comson DNA-20K, SOUNDSTANDARD CA20/CA50).
 *
 * - Locked to Portrait orientation automatically in MainActivity when active.
 * - Uses pinch-to-zoom & finger pan only (no floating zoom buttons covering the hardware units).
 * - Double-tapping any machine opens a full-width magnified Solo Unit Control view.
 * - Outside bottom "Music" button opens the shared Deck A / B & Master Volume sheet.
 */
@Composable
fun TourAmpRack11MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    var seqPowerA by remember { mutableStateOf(true) }
    var seqPowerB by remember { mutableStateOf(true) }
    val msPower = remember { mutableStateListOf(true, true) }
    val comsonPower = remember { mutableStateListOf(true, true) }

    var focusedUnit by remember { mutableStateOf<Rack11UnitId?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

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

    fun toggleStageList(list: MutableList<Boolean>, targetDeck: DeckUiState, colIdx: Int, affectAudio: Boolean) {
        list[colIdx] = !list[colIdx]
        if (affectAudio) {
            if (!list[colIdx]) {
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
            .testTag("skin_tour_amp_rack_11")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Pinch-to-Zoom & Finger Pan Rack Viewport (no floating zoom buttons obstructing units)
            RackPinchZoomViewport(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                TouringFlightcaseRack11(
                    uiState = uiState,
                    viewModel = viewModel,
                    leftTargetDeck = leftTargetDeck,
                    rightTargetDeck = rightTargetDeck,
                    seqPowerA = seqPowerA,
                    seqPowerB = seqPowerB,
                    msPower = msPower,
                    comsonPower = comsonPower,
                    onToggleDeckPower = ::toggleDeckPower,
                    onToggleMsPower = { deck, col -> toggleStageList(msPower, deck, col, false) },
                    onToggleComsonPower = { deck, col -> toggleStageList(comsonPower, deck, col, true) },
                    onDoubleTapUnit = { unitId -> focusedUnit = unitId },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Single bottom "Music" button outside the rack (shared with Player 10)
            RackMusicBottomBar(
                isDeckAPlaying = uiState.deckA.isPlaying,
                isDeckBPlaying = uiState.deckB.isPlaying,
                onClick = { showMusicSheet = true }
            )
        }

        // Magnified Solo Rack Unit Overlay
        AnimatedVisibility(
            visible = focusedUnit != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            focusedUnit?.let { unitId ->
                SoloRack11UnitOverlay(
                    unitId = unitId,
                    uiState = uiState,
                    viewModel = viewModel,
                    leftTargetDeck = leftTargetDeck,
                    rightTargetDeck = rightTargetDeck,
                    seqPowerA = seqPowerA,
                    seqPowerB = seqPowerB,
                    msPower = msPower,
                    comsonPower = comsonPower,
                    onToggleDeckPower = ::toggleDeckPower,
                    onToggleMsPower = { deck, col -> toggleStageList(msPower, deck, col, false) },
                    onToggleComsonPower = { deck, col -> toggleStageList(comsonPower, deck, col, true) },
                    onSelectUnit = { focusedUnit = it },
                    onDismiss = { focusedUnit = null }
                )
            }
        }

        // Shared Music & DJ Deck A/B Sheet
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
private fun TouringFlightcaseRack11(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    leftTargetDeck: DeckUiState,
    rightTargetDeck: DeckUiState,
    seqPowerA: Boolean,
    seqPowerB: Boolean,
    msPower: List<Boolean>,
    comsonPower: List<Boolean>,
    onToggleDeckPower: (DeckUiState, Boolean) -> Unit,
    onToggleMsPower: (DeckUiState, Int) -> Unit,
    onToggleComsonPower: (DeckUiState, Int) -> Unit,
    onDoubleTapUnit: (Rack11UnitId) -> Unit,
    modifier: Modifier = Modifier
) {
    // Silver aluminum outer flightcase trim + inner dark rack rails with center steel divider
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF9EA5AF), Color(0xFF707680), Color(0xFFA8AFB9))
                )
            )
            .padding(3.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(RackChassisBlack)
            .border(1.5.dp, Color(0xFF282D35), RoundedCornerShape(4.dp))
            .padding(2.dp)
            .testTag("tour_amp_flightcase_rack_11")
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Rack11BoltedRail(modifier = Modifier.width(6.dp).fillMaxHeight())

            TouringRack11Column(
                deck = leftTargetDeck,
                isLeftColumn = true,
                baseVoltage = 220,
                isPoweredOn = seqPowerA && leftTargetDeck.volume > 0.01f,
                msPowered = msPower[0],
                comsonPowered = comsonPower[0],
                isLinkedEq = uiState.linkEqChAB,
                beatStep = uiState.beatStep,
                accent = if (leftTargetDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson,
                deckTag = "rack11_left",
                onTogglePower = { onToggleDeckPower(leftTargetDeck, true) },
                onToggleMsPower = { onToggleMsPower(leftTargetDeck, 0) },
                onToggleComsonPower = { onToggleComsonPower(leftTargetDeck, 0) },
                onToggleLinkEq = { viewModel.toggleLinkEqChAB() },
                onDoubleTapUnit = onDoubleTapUnit,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )

            Rack11BoltedRail(modifier = Modifier.width(7.dp).fillMaxHeight())

            TouringRack11Column(
                deck = rightTargetDeck,
                isLeftColumn = false,
                baseVoltage = 221,
                isPoweredOn = seqPowerB && rightTargetDeck.volume > 0.01f,
                msPowered = msPower[1],
                comsonPowered = comsonPower[1],
                isLinkedEq = uiState.linkEqChAB,
                beatStep = uiState.beatStep,
                accent = if (rightTargetDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan,
                deckTag = "rack11_right",
                onTogglePower = { onToggleDeckPower(rightTargetDeck, false) },
                onToggleMsPower = { onToggleMsPower(rightTargetDeck, 1) },
                onToggleComsonPower = { onToggleComsonPower(rightTargetDeck, 1) },
                onToggleLinkEq = { viewModel.toggleLinkEqChAB() },
                onDoubleTapUnit = onDoubleTapUnit,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )

            Rack11BoltedRail(modifier = Modifier.width(6.dp).fillMaxHeight())
        }
    }
}

@Composable
private fun TouringRack11Column(
    deck: DeckUiState,
    isLeftColumn: Boolean,
    baseVoltage: Int,
    isPoweredOn: Boolean,
    msPowered: Boolean,
    comsonPowered: Boolean,
    isLinkedEq: Boolean,
    beatStep: Int,
    accent: Color,
    deckTag: String,
    onTogglePower: () -> Unit,
    onToggleMsPower: () -> Unit,
    onToggleComsonPower: () -> Unit,
    onToggleLinkEq: () -> Unit,
    onDoubleTapUnit: (Rack11UnitId) -> Unit,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val liveVolt = if (deck.isPlaying) {
        (baseVoltage - (deck.vuPeak * 2f).roundToInt()).coerceIn(217, 223)
    } else {
        baseVoltage
    }
    val seqUnit = if (isLeftColumn) Rack11UnitId.SEQ_A else Rack11UnitId.SEQ_B
    val eqUnit = if (isLeftColumn) Rack11UnitId.DUAL_EQ_A else Rack11UnitId.DUAL_EQ_B
    val xTopUnit = if (isLeftColumn) Rack11UnitId.XOVER_TOP_A else Rack11UnitId.XOVER_TOP_B
    val xBotUnit = if (isLeftColumn) Rack11UnitId.XOVER_BOT_A else Rack11UnitId.XOVER_BOT_B
    val okUnit = if (isLeftColumn) Rack11UnitId.OK_AUDIO_A else Rack11UnitId.OK_AUDIO_B
    val msUnit = if (isLeftColumn) Rack11UnitId.MS_MUSIC_A else Rack11UnitId.MS_MUSIC_B
    val npeApUnit = if (isLeftColumn) Rack11UnitId.NPE_AP_A else Rack11UnitId.NPE_AP_B
    val comsonUnit = if (isLeftColumn) Rack11UnitId.COMSON_A else Rack11UnitId.COMSON_B
    val caUnit = if (isLeftColumn) Rack11UnitId.CA_SUB_A else Rack11UnitId.CA_SUB_B

    Column(
        modifier = modifier.padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PowerSequencer11Unit(
            unitId = seqUnit,
            voltageText = "${liveVolt}v",
            isPoweredOn = isPoweredOn,
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            beatStep = beatStep,
            onTogglePower = onTogglePower,
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(seqUnit) }
        )

        DualRowGraphicEq11Unit(
            unitId = eqUnit,
            leftBrandTop = if (isLeftColumn) "ProTech" else "dbx",
            leftBrandSub = if (isLeftColumn) "EQ-215" else "231",
            rightBadgeTop = if (isLeftColumn) "EQ-2" else "DBX 231",
            rightBadgeSub = "14-BAND",
            isDbxRed = !isLeftColumn,
            bands = deck.graphicEq14,
            eqEnabled = deck.graphicEqEnabled && isPoweredOn,
            gainValue = deck.gain,
            filterValue = deck.filter,
            vuLevel = if (isPoweredOn) deck.vuLevel else 0f,
            accent = accent,
            deckTag = deckTag,
            onBandChange = { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) },
            onToggleEq = { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) },
            onGainChange = { viewModel.setDeckGain(deck.deckId, it) },
            onFilterChange = { viewModel.setDeckFilter(deck.deckId, it) },
            onDoubleTapUnit = { onDoubleTapUnit(eqUnit) }
        )

        Crossover234XlUnit(
            unitId = xTopUnit,
            leftBrand = if (isLeftColumn) "dbx" else "NA",
            isLeftBrandRed = isLeftColumn,
            rightModelLine1 = if (isLeftColumn) "234XL" else "X-L229",
            rightModelLine2 = if (isLeftColumn) null else "X-4229",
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
            xoverActive = deck.graphicEqEnabled,
            onToggleXover = { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) },
            accent = accent,
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(xTopUnit) }
        )

        Crossover234XlUnit(
            unitId = xBotUnit,
            leftBrand = if (isLeftColumn) "dbx" else "NA",
            isLeftBrandRed = isLeftColumn,
            rightModelLine1 = if (isLeftColumn) "234XL" else "X-1220",
            rightModelLine2 = if (isLeftColumn) null else "X-M229",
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
            xoverActive = isLinkedEq,
            onToggleXover = onToggleLinkEq,
            accent = accent,
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(xBotUnit) }
        )

        OkAudioSoundUnit(
            unitId = okUnit,
            isPoweredOn = isPoweredOn,
            chAValue = deck.eqHigh,
            chBValue = deck.eqMidHigh,
            vuLevel = (deck.vuLevel * (0.80f + deck.eqHigh * 0.30f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            onChAChange = { viewModel.setDeckEqHigh(deck.deckId, it) },
            onChBChange = { viewModel.setDeckEqMidHigh(deck.deckId, it) },
            onDoubleTapUnit = { onDoubleTapUnit(okUnit) }
        )

        MsMusicSoundUnit(
            unitId = msUnit,
            isPoweredOn = isPoweredOn && msPowered,
            chAValue = deck.eqMid,
            chBValue = deck.fxRate,
            vuLevel = (deck.vuLevel * (0.82f + deck.eqMid * 0.30f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            deckTag = deckTag,
            onChAChange = { viewModel.setDeckEqMid(deck.deckId, it) },
            onChBChange = { viewModel.setDeckFxRate(deck.deckId, it) },
            onTogglePower = onToggleMsPower,
            onDoubleTapUnit = { onDoubleTapUnit(msUnit) }
        )

        NpeApCenterMeterUnit(
            unitId = npeApUnit,
            title = if (isLeftColumn) "AP-10000" else "NPE 4000/E-5000",
            isPoweredOn = isPoweredOn,
            chAValue = deck.eqLow,
            chBValue = deck.subBassLevel,
            vuLevel = (deck.vuLevel * (0.85f + deck.eqLow * 0.28f)).coerceIn(0f, 1f),
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            onChAChange = { viewModel.setDeckEqLow(deck.deckId, it) },
            onChBChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
            onDoubleTapUnit = { onDoubleTapUnit(npeApUnit) }
        )

        ComsonDna20k11Unit(
            unitId = comsonUnit,
            isPoweredOn = isPoweredOn && comsonPowered,
            chAVolume = deck.volume,
            chBGain = deck.gain,
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            accent = accent,
            deckTag = deckTag,
            onChAVolumeChange = { viewModel.setDeckVolume(deck.deckId, it) },
            onChBGainChange = { viewModel.setDeckGain(deck.deckId, it) },
            onTogglePower = onToggleComsonPower,
            onDoubleTapUnit = { onDoubleTapUnit(comsonUnit) }
        )

        SoundstandardCa11Unit(
            unitId = caUnit,
            modelText = if (isLeftColumn) "CA20" else "CA50",
            isPoweredOn = isPoweredOn,
            knobLeftValue = deck.subBassLevel,
            knobRightValue = deck.eqLow,
            vuLevel = deck.vuLevel,
            vuPeak = deck.vuPeak,
            onLeftKnobChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
            onRightKnobChange = { viewModel.setDeckEqLow(deck.deckId, it) },
            deckTag = deckTag,
            onDoubleTapUnit = { onDoubleTapUnit(caUnit) }
        )
    }
}

@Composable
private fun SoloRack11UnitOverlay(
    unitId: Rack11UnitId,
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    leftTargetDeck: DeckUiState,
    rightTargetDeck: DeckUiState,
    seqPowerA: Boolean,
    seqPowerB: Boolean,
    msPower: List<Boolean>,
    comsonPower: List<Boolean>,
    onToggleDeckPower: (DeckUiState, Boolean) -> Unit,
    onToggleMsPower: (DeckUiState, Int) -> Unit,
    onToggleComsonPower: (DeckUiState, Int) -> Unit,
    onSelectUnit: (Rack11UnitId) -> Unit,
    onDismiss: () -> Unit
) {
    val isLeftColumn = unitId.deckId == DeckId.A
    val deck = if (isLeftColumn) leftTargetDeck else rightTargetDeck
    val accent = if (deck.deckId == DeckId.A) DeckACyan else DeckBCrimson
    val rackActive = (if (isLeftColumn) seqPowerA else seqPowerB) && deck.volume > 0.01f
    val colIdx = if (isLeftColumn) 0 else 1
    val deckTag = "solo11_${unitId.name.lowercase(Locale.US)}"
    val entries = Rack11UnitId.entries
    val idx = entries.indexOf(unitId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905070A))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 20.dp)
            .testTag("rack11_solo_unit_overlay"),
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
                .testTag("rack11_solo_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .testTag("rack11_solo_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous rack unit", tint = accent, modifier = Modifier.size(18.dp))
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
                            .testTag("rack11_solo_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next rack unit", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("rack11_solo_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_dialog_desc), tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            when (unitId) {
                Rack11UnitId.SEQ_A, Rack11UnitId.SEQ_B -> {
                    val baseVolt = if (isLeftColumn) 220 else 221
                    val liveVolt = if (deck.isPlaying) {
                        (baseVolt - (deck.vuPeak * 2f).roundToInt()).coerceIn(217, 223)
                    } else baseVolt
                    PowerSequencer11Unit(
                        unitId = unitId,
                        voltageText = "${liveVolt}v",
                        isPoweredOn = rackActive,
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        beatStep = uiState.beatStep,
                        onTogglePower = { onToggleDeckPower(deck, isLeftColumn) },
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                Rack11UnitId.DUAL_EQ_A, Rack11UnitId.DUAL_EQ_B -> {
                    DualRowGraphicEq11Unit(
                        unitId = unitId,
                        leftBrandTop = if (isLeftColumn) "ProTech" else "dbx",
                        leftBrandSub = if (isLeftColumn) "EQ-215" else "231",
                        rightBadgeTop = if (isLeftColumn) "EQ-2" else "DBX 231",
                        rightBadgeSub = "14-BAND",
                        isDbxRed = !isLeftColumn,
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
                Rack11UnitId.XOVER_TOP_A, Rack11UnitId.XOVER_TOP_B -> {
                    Crossover234XlUnit(
                        unitId = unitId,
                        leftBrand = if (isLeftColumn) "dbx" else "NA",
                        isLeftBrandRed = isLeftColumn,
                        rightModelLine1 = if (isLeftColumn) "234XL" else "X-L229",
                        rightModelLine2 = if (isLeftColumn) null else "X-4229",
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
                        xoverActive = deck.graphicEqEnabled,
                        onToggleXover = { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) },
                        accent = accent,
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                Rack11UnitId.XOVER_BOT_A, Rack11UnitId.XOVER_BOT_B -> {
                    Crossover234XlUnit(
                        unitId = unitId,
                        leftBrand = if (isLeftColumn) "dbx" else "NA",
                        isLeftBrandRed = isLeftColumn,
                        rightModelLine1 = if (isLeftColumn) "234XL" else "X-1220",
                        rightModelLine2 = if (isLeftColumn) null else "X-M229",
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
                        xoverActive = uiState.linkEqChAB,
                        onToggleXover = { viewModel.toggleLinkEqChAB() },
                        accent = accent,
                        deckTag = deckTag,
                        magnified = true
                    )
                }
                Rack11UnitId.OK_AUDIO_A, Rack11UnitId.OK_AUDIO_B -> {
                    OkAudioSoundUnit(
                        unitId = unitId,
                        isPoweredOn = rackActive,
                        chAValue = deck.eqHigh,
                        chBValue = deck.eqMidHigh,
                        vuLevel = (deck.vuLevel * (0.80f + deck.eqHigh * 0.30f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        onChAChange = { viewModel.setDeckEqHigh(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckEqMidHigh(deck.deckId, it) },
                        magnified = true
                    )
                }
                Rack11UnitId.MS_MUSIC_A, Rack11UnitId.MS_MUSIC_B -> {
                    MsMusicSoundUnit(
                        unitId = unitId,
                        isPoweredOn = rackActive && msPower[colIdx],
                        chAValue = deck.eqMid,
                        chBValue = deck.fxRate,
                        vuLevel = (deck.vuLevel * (0.82f + deck.eqMid * 0.30f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        deckTag = deckTag,
                        onChAChange = { viewModel.setDeckEqMid(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckFxRate(deck.deckId, it) },
                        onTogglePower = { onToggleMsPower(deck, colIdx) },
                        magnified = true
                    )
                }
                Rack11UnitId.NPE_AP_A, Rack11UnitId.NPE_AP_B -> {
                    NpeApCenterMeterUnit(
                        unitId = unitId,
                        title = if (isLeftColumn) "AP-10000" else "NPE 4000/E-5000",
                        isPoweredOn = rackActive,
                        chAValue = deck.eqLow,
                        chBValue = deck.subBassLevel,
                        vuLevel = (deck.vuLevel * (0.85f + deck.eqLow * 0.28f)).coerceIn(0f, 1f),
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        onChAChange = { viewModel.setDeckEqLow(deck.deckId, it) },
                        onChBChange = { viewModel.setDeckSubBassLevel(deck.deckId, it) },
                        magnified = true
                    )
                }
                Rack11UnitId.COMSON_A, Rack11UnitId.COMSON_B -> {
                    ComsonDna20k11Unit(
                        unitId = unitId,
                        isPoweredOn = rackActive && comsonPower[colIdx],
                        chAVolume = deck.volume,
                        chBGain = deck.gain,
                        vuLevel = deck.vuLevel,
                        vuPeak = deck.vuPeak,
                        accent = accent,
                        deckTag = deckTag,
                        onChAVolumeChange = { viewModel.setDeckVolume(deck.deckId, it) },
                        onChBGainChange = { viewModel.setDeckGain(deck.deckId, it) },
                        onTogglePower = { onToggleComsonPower(deck, colIdx) },
                        magnified = true
                    )
                }
                Rack11UnitId.CA_SUB_A, Rack11UnitId.CA_SUB_B -> {
                    SoundstandardCa11Unit(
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

@Composable
private fun Rack11BoltedRail(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color(0xFF14171C))) {
        val cx = size.width / 2f
        val step = 14.dp.toPx()
        var y = step * 0.5f
        while (y < size.height - 4f) {
            drawCircle(
                color = Color(0xFF8C94A0),
                radius = 1.5f,
                center = Offset(cx, y)
            )
            y += step
        }
    }
}
