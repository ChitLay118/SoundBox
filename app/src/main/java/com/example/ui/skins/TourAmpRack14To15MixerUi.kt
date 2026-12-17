package com.example.ui.skins

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.MixerUiState
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.viewmodel.MixerViewModel
import kotlin.math.roundToInt

/**
 * PLAYER 14: Dual-Column Digital Blue LCD & MS Red-Mesh Tour Rack
 * PRO AUDIO DISTRIBUTOR · MS X-229 · PROTECH EQ-3
 * Matched Left & Right Digital LCD Amps (CA20 / CxD-12000 / T-12000) + MS Music Sound + HA-6600 / AT-10000 PRO.
 */
@Composable
fun DigitalLcdRack14MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    var seqPowerA by remember { mutableStateOf(true) }
    var seqPowerB by remember { mutableStateOf(true) }
    val msStages = remember { mutableStateListOf(true, true) }
    var soloIndex by remember { mutableIntStateOf(-1) }
    var showMusicSheet by remember { mutableStateOf(false) }

    val (leftDeck, rightDeck) = resolveSmartRackDecks(uiState)

    fun togglePower(target: DeckUiState, isLeft: Boolean) {
        val next = !(if (isLeft) seqPowerA else seqPowerB)
        if (isLeft) seqPowerA = next else seqPowerB = next
        if (!next) {
            if (target.volume > 0.02f) {
                if (target.deckId == DeckId.A) savedVolA = target.volume else savedVolB = target.volume
            }
            viewModel.setDeckVolume(target.deckId, 0f)
        } else {
            viewModel.setDeckVolume(target.deckId, (if (target.deckId == DeckId.A) savedVolA else savedVolB).coerceAtLeast(0.7f))
        }
    }

    val soloTitles = listOf(
        "PRO AUDIO DISTRIBUTOR 220V" to "Channel A Power Distribution",
        "PRO AUDIO DISTRIBUTOR 224V" to "Channel B Power Distribution",
        "MS X-229 CROSSOVER (L)" to "Channel A 6-Knob Crossover",
        "MS X-229 CROSSOVER (R)" to "Channel B 6-Knob Crossover",
        "MS PROTECH EQ-3 (L)" to "Channel A 14-Band Graphic EQ",
        "MS PROTECH EQ-3 (R)" to "Channel B 14-Band Graphic EQ",
        "CA20 Digital LCD (L)" to "Channel A High-Frequency LCD Stage",
        "CA20 Digital LCD (R)" to "Channel B High-Frequency LCD Stage",
        "Comson CxD-12000 (L)" to "Channel A Mid-Range LCD Stage",
        "Comson CxD-12000 (R)" to "Channel B Mid-Range LCD Stage",
        "MS Music Sound (L)" to "Channel A Red Mesh Blue-Meter Stage",
        "MS Music Sound (R)" to "Channel B Red Mesh Blue-Meter Stage",
        "T-12000 Digital LCD (L)" to "Channel A Sub-Drive LCD Stage",
        "T-12000 Digital LCD (R)" to "Channel B Sub-Drive LCD Stage",
        "HA-6600 SUBWOOFER DRIVE" to "Channel A Master Sub Stage",
        "AT-10000 PRO" to "Channel B Master Tour Stage"
    )

    BackHandler(enabled = soloIndex >= 0 || showMusicSheet) {
        if (soloIndex >= 0) soloIndex = -1 else showMusicSheet = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0C10), ConsoleBackgroundDeep)))
            .testTag("skin_digital_lcd_rack_14")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RackPinchZoomViewport(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SilverFlightcaseFrame(testTag = "digital_lcd_rack_14_chassis", modifier = Modifier.fillMaxWidth()) { rail ->
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        rail()
                        Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val activeL = seqPowerA && leftDeck.volume > 0.01f
                            val accentL = if (leftDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson
                            val liveVL = if (leftDeck.isPlaying) (220 - (leftDeck.vuPeak * 2f).roundToInt()).coerceIn(217, 223) else 220

                            ProAudioDistributorUnit("rack14_dist_l", "${liveVL}v", activeL, leftDeck.vuLevel, leftDeck.vuPeak, uiState.beatStep, { togglePower(leftDeck, true) }, onDoubleTapUnit = { soloIndex = 0 })
                            MsX229CrossoverUnit("rack14_x229_l", listOf(leftDeck.lowCut, leftDeck.eqLow, leftDeck.eqMid, leftDeck.eqHigh, leftDeck.gain, leftDeck.filter), listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f), listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"), { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(leftDeck.deckId, v); 1 -> viewModel.setDeckEqLow(leftDeck.deckId, v); 2 -> viewModel.setDeckEqMid(leftDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(leftDeck.deckId, v); 4 -> viewModel.setDeckGain(leftDeck.deckId, v); 5 -> viewModel.setDeckFilter(leftDeck.deckId, v) } }, leftDeck.vuLevel, leftDeck.vuPeak, activeL, leftDeck.graphicEqEnabled, { viewModel.setGraphicEqEnabled(leftDeck.deckId, !leftDeck.graphicEqEnabled) }, accentL, onDoubleTapUnit = { soloIndex = 2 })
                            MsProtechEq3Unit("rack14_eq3_l", leftDeck.graphicEq14, leftDeck.graphicEqEnabled && activeL, leftDeck.gain, leftDeck.filter, leftDeck.vuLevel, accentL, { b, v -> viewModel.setGraphicEqBand(leftDeck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(leftDeck.deckId, !leftDeck.graphicEqEnabled) }, { viewModel.setDeckGain(leftDeck.deckId, it) }, { viewModel.setDeckFilter(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 4 })
                            DigitalBlueLcdAmpUnit("rack14_ca20_l", "CA20", null, 820, 880, false, activeL, leftDeck.eqHigh, leftDeck.eqMidHigh, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckEqHigh(leftDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 6 })
                            DigitalBlueLcdAmpUnit("rack14_cxd_l", "Comson", "CxD-12000", 800, 298, false, activeL, leftDeck.eqMid, leftDeck.fxRate, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckEqMid(leftDeck.deckId, it) }, { viewModel.setDeckFxRate(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 8 })
                            MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_A, activeL && msStages[0], leftDeck.eqLow, leftDeck.fxWetDry, leftDeck.vuLevel, leftDeck.vuPeak, "rack14_ms_l", { viewModel.setDeckEqLow(leftDeck.deckId, it) }, { viewModel.setDeckFxWetDry(leftDeck.deckId, it) }, { msStages[0] = !msStages[0] }, onDoubleTapUnit = { soloIndex = 10 })
                            DigitalBlueLcdAmpUnit("rack14_t12k_l", "T-12000", null, 2280, 218, true, activeL, leftDeck.subBassLevel, leftDeck.fxDepth, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckSubBassLevel(leftDeck.deckId, it) }, { viewModel.setDeckFxDepth(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 12 })
                            SubwooferDriveMeterAmpUnit("rack14_ha6600_l", "HA-6600", "SUBWOOFER DRIVE", activeL, leftDeck.volume, leftDeck.gain, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckVolume(leftDeck.deckId, it) }, { viewModel.setDeckGain(leftDeck.deckId, it) }, { togglePower(leftDeck, true) }, onDoubleTapUnit = { soloIndex = 14 })
                        }
                        rail()
                        Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val activeR = seqPowerB && rightDeck.volume > 0.01f
                            val accentR = if (rightDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan
                            val liveVR = if (rightDeck.isPlaying) (224 - (rightDeck.vuPeak * 2f).roundToInt()).coerceIn(220, 226) else 224

                            ProAudioDistributorUnit("rack14_dist_r", "${liveVR}v", activeR, rightDeck.vuLevel, rightDeck.vuPeak, uiState.beatStep, { togglePower(rightDeck, false) }, onDoubleTapUnit = { soloIndex = 1 })
                            MsX229CrossoverUnit("rack14_x229_r", listOf(rightDeck.subBassLevel, rightDeck.eqSubBass, rightDeck.eqMidHigh, rightDeck.sweepKnob, rightDeck.highCut, rightDeck.fxWetDry), listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f), listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"), { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(rightDeck.deckId, v); 1 -> viewModel.setDeckEqSubBass(rightDeck.deckId, v); 2 -> viewModel.setDeckEqMidHigh(rightDeck.deckId, v); 3 -> viewModel.setDeckSweepKnob(rightDeck.deckId, v); 4 -> viewModel.setDeckHighCut(rightDeck.deckId, v); 5 -> viewModel.setDeckFxWetDry(rightDeck.deckId, v) } }, rightDeck.vuLevel, rightDeck.vuPeak, activeR, uiState.linkEqChAB, { viewModel.toggleLinkEqChAB() }, accentR, onDoubleTapUnit = { soloIndex = 3 })
                            MsProtechEq3Unit("rack14_eq3_r", rightDeck.graphicEq14, rightDeck.graphicEqEnabled && activeR, rightDeck.gain, rightDeck.filter, rightDeck.vuLevel, accentR, { b, v -> viewModel.setGraphicEqBand(rightDeck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(rightDeck.deckId, !rightDeck.graphicEqEnabled) }, { viewModel.setDeckGain(rightDeck.deckId, it) }, { viewModel.setDeckFilter(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 5 })
                            DigitalBlueLcdAmpUnit("rack14_ca20_r", "CA20", null, 820, 880, false, activeR, rightDeck.eqHigh, rightDeck.eqMidHigh, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckEqHigh(rightDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 7 })
                            DigitalBlueLcdAmpUnit("rack14_cxd_r", "Comson", "CxD-12000", 800, 298, false, activeR, rightDeck.eqMid, rightDeck.fxRate, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckEqMid(rightDeck.deckId, it) }, { viewModel.setDeckFxRate(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 9 })
                            MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_B, activeR && msStages[1], rightDeck.eqLow, rightDeck.fxWetDry, rightDeck.vuLevel, rightDeck.vuPeak, "rack14_ms_r", { viewModel.setDeckEqLow(rightDeck.deckId, it) }, { viewModel.setDeckFxWetDry(rightDeck.deckId, it) }, { msStages[1] = !msStages[1] }, onDoubleTapUnit = { soloIndex = 11 })
                            DigitalBlueLcdAmpUnit("rack14_t12k_r", "T-12000", null, 2280, 218, true, activeR, rightDeck.subBassLevel, rightDeck.fxDepth, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckSubBassLevel(rightDeck.deckId, it) }, { viewModel.setDeckFxDepth(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 13 })
                            SubwooferDriveMeterAmpUnit("rack14_at10k_r", "AT-10000 PRO", null, activeR, rightDeck.volume, rightDeck.gain, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckVolume(rightDeck.deckId, it) }, { viewModel.setDeckGain(rightDeck.deckId, it) }, { togglePower(rightDeck, false) }, onDoubleTapUnit = { soloIndex = 15 })
                        }
                        rail()
                    }
                }
            }
            RackMusicBottomBar(uiState.deckA.isPlaying, uiState.deckB.isPlaying, onClick = { showMusicSheet = true })
        }

        AnimatedVisibility(visible = soloIndex >= 0, enter = fadeIn(), exit = fadeOut()) {
            if (soloIndex in soloTitles.indices) {
                val isLeft = soloIndex % 2 == 0
                val deck = if (isLeft) leftDeck else rightDeck
                val active = (if (isLeft) seqPowerA else seqPowerB) && deck.volume > 0.01f
                val accent = if (deck.deckId == DeckId.A) DeckACyan else DeckBCrimson
                val (t, sub) = soloTitles[soloIndex]
                RackSoloModalShell(t, "$sub · Deck ${deck.deckId.name}", accent, "rack14", { soloIndex = (soloIndex - 1 + soloTitles.size) % soloTitles.size }, { soloIndex = (soloIndex + 1) % soloTitles.size }, { soloIndex = -1 }) {
                    when (soloIndex) {
                        0, 1 -> ProAudioDistributorUnit("solo14_dist", if (isLeft) "220v" else "224v", active, deck.vuLevel, deck.vuPeak, uiState.beatStep, { togglePower(deck, isLeft) }, magnified = true)
                        2 -> MsX229CrossoverUnit("solo14_x229_l", listOf(deck.lowCut, deck.eqLow, deck.eqMid, deck.eqHigh, deck.gain, deck.filter), listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f), listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"), { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(deck.deckId, v); 1 -> viewModel.setDeckEqLow(deck.deckId, v); 2 -> viewModel.setDeckEqMid(deck.deckId, v); 3 -> viewModel.setDeckEqHigh(deck.deckId, v); 4 -> viewModel.setDeckGain(deck.deckId, v); 5 -> viewModel.setDeckFilter(deck.deckId, v) } }, deck.vuLevel, deck.vuPeak, active, deck.graphicEqEnabled, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, accent, magnified = true)
                        3 -> MsX229CrossoverUnit("solo14_x229_r", listOf(deck.subBassLevel, deck.eqSubBass, deck.eqMidHigh, deck.sweepKnob, deck.highCut, deck.fxWetDry), listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f), listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"), { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(deck.deckId, v); 1 -> viewModel.setDeckEqSubBass(deck.deckId, v); 2 -> viewModel.setDeckEqMidHigh(deck.deckId, v); 3 -> viewModel.setDeckSweepKnob(deck.deckId, v); 4 -> viewModel.setDeckHighCut(deck.deckId, v); 5 -> viewModel.setDeckFxWetDry(deck.deckId, v) } }, deck.vuLevel, deck.vuPeak, active, uiState.linkEqChAB, { viewModel.toggleLinkEqChAB() }, accent, magnified = true)
                        4, 5 -> MsProtechEq3Unit("solo14_eq3", deck.graphicEq14, deck.graphicEqEnabled && active, deck.gain, deck.filter, deck.vuLevel, accent, { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, { viewModel.setDeckGain(deck.deckId, it) }, { viewModel.setDeckFilter(deck.deckId, it) }, magnified = true)
                        6, 7 -> DigitalBlueLcdAmpUnit("solo14_ca20", "CA20", null, 820, 880, false, active, deck.eqHigh, deck.eqMidHigh, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqHigh(deck.deckId, it) }, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, magnified = true)
                        8, 9 -> DigitalBlueLcdAmpUnit("solo14_cxd", "Comson", "CxD-12000", 800, 298, false, active, deck.eqMid, deck.fxRate, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqMid(deck.deckId, it) }, { viewModel.setDeckFxRate(deck.deckId, it) }, magnified = true)
                        10 -> MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_A, active && msStages[0], deck.eqLow, deck.fxWetDry, deck.vuLevel, deck.vuPeak, "solo14_ms_l", { viewModel.setDeckEqLow(deck.deckId, it) }, { viewModel.setDeckFxWetDry(deck.deckId, it) }, { msStages[0] = !msStages[0] }, magnified = true)
                        11 -> MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_B, active && msStages[1], deck.eqLow, deck.fxWetDry, deck.vuLevel, deck.vuPeak, "solo14_ms_r", { viewModel.setDeckEqLow(deck.deckId, it) }, { viewModel.setDeckFxWetDry(deck.deckId, it) }, { msStages[1] = !msStages[1] }, magnified = true)
                        12, 13 -> DigitalBlueLcdAmpUnit("solo14_t12", "T-12000", null, 2280, 218, true, active, deck.subBassLevel, deck.fxDepth, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckFxDepth(deck.deckId, it) }, magnified = true)
                        14 -> SubwooferDriveMeterAmpUnit("solo14_ha", "HA-6600", "SUBWOOFER DRIVE", active, deck.volume, deck.gain, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckVolume(deck.deckId, it) }, { viewModel.setDeckGain(deck.deckId, it) }, { togglePower(deck, true) }, magnified = true)
                        else -> SubwooferDriveMeterAmpUnit("solo14_at", "AT-10000 PRO", null, active, deck.volume, deck.gain, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckVolume(deck.deckId, it) }, { viewModel.setDeckGain(deck.deckId, it) }, { togglePower(deck, false) }, magnified = true)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showMusicSheet, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            MusicControlSheetOverlay(uiState = uiState, viewModel = viewModel, onDismiss = { showMusicSheet = false })
        }
    }
}

/**
 * PLAYER 15: Flagship Mega Touring Rack
 * Unites 220V/224V Sequencers · Dual Graphic EQ · NA X-L229 / X-M229 Crossovers ·
 * OK AUDIO SOUND · MS Music Sound Red Mesh · AP-900 Digital LCD · Silver Comson DNA-20K · CA20 / CA50
 */
@Composable
fun FlagshipTourRack15MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    var seqPowerA by remember { mutableStateOf(true) }
    var seqPowerB by remember { mutableStateOf(true) }
    val msStages = remember { mutableStateListOf(true, true) }
    var naPower by remember { mutableStateOf(true) }
    var silverDnaPower by remember { mutableStateOf(true) }
    var soloIndex by remember { mutableIntStateOf(-1) }
    var showMusicSheet by remember { mutableStateOf(false) }

    val (leftDeck, rightDeck) = resolveSmartRackDecks(uiState)

    fun togglePower(target: DeckUiState, isLeft: Boolean) {
        val next = !(if (isLeft) seqPowerA else seqPowerB)
        if (isLeft) seqPowerA = next else seqPowerB = next
        if (!next) {
            if (target.volume > 0.02f) {
                if (target.deckId == DeckId.A) savedVolA = target.volume else savedVolB = target.volume
            }
            viewModel.setDeckVolume(target.deckId, 0f)
        } else {
            viewModel.setDeckVolume(target.deckId, (if (target.deckId == DeckId.A) savedVolA else savedVolB).coerceAtLeast(0.7f))
        }
    }

    val soloTitles = listOf(
        "Power Sequencer 220V" to "Channel A Voltage & Power",
        "Power Sequencer 224V" to "Channel B Voltage & Power",
        "ProTech EQ-215 (L)" to "Channel A Dual-Row 14-Band EQ",
        "DBX 231 (R)" to "Channel B Dual-Row 14-Band EQ",
        "NA X-L229 CROSSOVER" to "Wide Dual-Deck Sub/Bass Crossover",
        "OK AUDIO SOUND (L)" to "Channel A Brushed Titanium Stage",
        "OK AUDIO SOUND (R)" to "Channel B Brushed Titanium Stage",
        "MS Music Sound (L)" to "Channel A Red Mesh Blue-Meter Amp",
        "MS Music Sound (R)" to "Channel B Red Mesh Blue-Meter Amp",
        "Comson DNA-20K (Silver)" to "Dual Bridge Master Output Amp",
        "SOUNDSTANDARD CA20" to "Channel A Sub Drive Stage",
        "SOUNDSTANDARD CA50" to "Channel B Sub Drive Stage"
    )

    BackHandler(enabled = soloIndex >= 0 || showMusicSheet) {
        if (soloIndex >= 0) soloIndex = -1 else showMusicSheet = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0C10), ConsoleBackgroundDeep)))
            .testTag("skin_flagship_tour_rack_15")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RackPinchZoomViewport(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SilverFlightcaseFrame(testTag = "flagship_rack_15_chassis", modifier = Modifier.fillMaxWidth()) { rail ->
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        rail()
                        Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val activeL = seqPowerA && leftDeck.volume > 0.01f
                            val activeR = seqPowerB && rightDeck.volume > 0.01f
                            val accentL = if (leftDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson
                            val accentR = if (rightDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan

                            // Dual Columns Top Half
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    ProAudioDistributorUnit("rack15_dist_l", "220v", activeL, leftDeck.vuLevel, leftDeck.vuPeak, uiState.beatStep, { togglePower(leftDeck, true) }, onDoubleTapUnit = { soloIndex = 0 })
                                    DualRowGraphicEq11Unit(Rack11UnitId.DUAL_EQ_A, "ProTech", "EQ-215", "EQ-2", "14-BAND", false, leftDeck.graphicEq14, leftDeck.graphicEqEnabled && activeL, leftDeck.gain, leftDeck.filter, leftDeck.vuLevel, accentL, "rack15_l", { b, v -> viewModel.setGraphicEqBand(leftDeck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(leftDeck.deckId, !leftDeck.graphicEqEnabled) }, { viewModel.setDeckGain(leftDeck.deckId, it) }, { viewModel.setDeckFilter(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 2 })
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    ProAudioDistributorUnit("rack15_dist_r", "224v", activeR, rightDeck.vuLevel, rightDeck.vuPeak, uiState.beatStep, { togglePower(rightDeck, false) }, onDoubleTapUnit = { soloIndex = 1 })
                                    DualRowGraphicEq11Unit(Rack11UnitId.DUAL_EQ_B, "dbx", "231", "DBX 231", "14-BAND", true, rightDeck.graphicEq14, rightDeck.graphicEqEnabled && activeR, rightDeck.gain, rightDeck.filter, rightDeck.vuLevel, accentR, "rack15_r", { b, v -> viewModel.setGraphicEqBand(rightDeck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(rightDeck.deckId, !rightDeck.graphicEqEnabled) }, { viewModel.setDeckGain(rightDeck.deckId, it) }, { viewModel.setDeckFilter(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 3 })
                                }
                            }

                            // Full-width NA X-L229 Stereo Crossover bridge
                            NaCrossover13Unit(
                                "rack15_na_xover", "X-L229", Color(0xFFECEFF1), naPower && (activeL || activeR),
                                listOf(leftDeck.lowCut, leftDeck.eqLow, leftDeck.eqMid, leftDeck.eqHigh),
                                listOf(rightDeck.lowCut, rightDeck.eqLow, rightDeck.eqMid, rightDeck.eqHigh),
                                listOf("LO CUT", "BASS", "MID", "HIGH"),
                                listOf("LO CUT", "BASS", "MID", "HIGH"),
                                leftDeck.vuLevel, rightDeck.vuLevel, leftDeck.vuPeak, rightDeck.vuPeak,
                                { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(leftDeck.deckId, v); 1 -> viewModel.setDeckEqLow(leftDeck.deckId, v); 2 -> viewModel.setDeckEqMid(leftDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(leftDeck.deckId, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(rightDeck.deckId, v); 1 -> viewModel.setDeckEqLow(rightDeck.deckId, v); 2 -> viewModel.setDeckEqMid(rightDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(rightDeck.deckId, v) } },
                                { naPower = !naPower }, accentL, accentR,
                                onDoubleTapUnit = { soloIndex = 4 }
                            )

                            // Dual Columns OK AUDIO + MS MUSIC
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    OkAudioSoundUnit(Rack11UnitId.OK_AUDIO_A, activeL, leftDeck.eqHigh, leftDeck.eqMidHigh, leftDeck.vuLevel, leftDeck.vuPeak, accentL, "rack15_ok_l", { viewModel.setDeckEqHigh(leftDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(leftDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 5 })
                                    MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_A, activeL && msStages[0], leftDeck.eqMid, leftDeck.fxRate, leftDeck.vuLevel, leftDeck.vuPeak, "rack15_ms_l", { viewModel.setDeckEqMid(leftDeck.deckId, it) }, { viewModel.setDeckFxRate(leftDeck.deckId, it) }, { msStages[0] = !msStages[0] }, onDoubleTapUnit = { soloIndex = 7 })
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    OkAudioSoundUnit(Rack11UnitId.OK_AUDIO_B, activeR, rightDeck.eqHigh, rightDeck.eqMidHigh, rightDeck.vuLevel, rightDeck.vuPeak, accentR, "rack15_ok_r", { viewModel.setDeckEqHigh(rightDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 6 })
                                    MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_B, activeR && msStages[1], rightDeck.eqMid, rightDeck.fxRate, rightDeck.vuLevel, rightDeck.vuPeak, "rack15_ms_r", { viewModel.setDeckEqMid(rightDeck.deckId, it) }, { viewModel.setDeckFxRate(rightDeck.deckId, it) }, { msStages[1] = !msStages[1] }, onDoubleTapUnit = { soloIndex = 8 })
                                }
                            }

                            // Full-width Silver Comson DNA-20K Flagship Bridge Amp
                            ComsonSilverDna20kUnit(
                                "rack15_comson_silver", silverDnaPower && (activeL || activeR),
                                leftDeck.volume, rightDeck.volume,
                                maxOf(leftDeck.vuLevel, rightDeck.vuLevel), maxOf(leftDeck.vuPeak, rightDeck.vuPeak),
                                accentL,
                                { viewModel.setDeckVolume(leftDeck.deckId, it) },
                                { viewModel.setDeckVolume(rightDeck.deckId, it) },
                                { silverDnaPower = !silverDnaPower },
                                onDoubleTapUnit = { soloIndex = 9 }
                            )

                            // Bottom Dual CA20 / CA50 Sub Amps
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SoundstandardCa11Unit(Rack11UnitId.CA_SUB_A, "CA20", activeL, leftDeck.subBassLevel, leftDeck.eqLow, leftDeck.vuLevel, leftDeck.vuPeak, { viewModel.setDeckSubBassLevel(leftDeck.deckId, it) }, { viewModel.setDeckEqLow(leftDeck.deckId, it) }, "rack15_ca20", onDoubleTapUnit = { soloIndex = 10 })
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    SoundstandardCa11Unit(Rack11UnitId.CA_SUB_B, "CA50", activeR, rightDeck.subBassLevel, rightDeck.eqLow, rightDeck.vuLevel, rightDeck.vuPeak, { viewModel.setDeckSubBassLevel(rightDeck.deckId, it) }, { viewModel.setDeckEqLow(rightDeck.deckId, it) }, "rack15_ca50", onDoubleTapUnit = { soloIndex = 11 })
                                }
                            }
                        }
                        rail()
                    }
                }
            }
            RackMusicBottomBar(uiState.deckA.isPlaying, uiState.deckB.isPlaying, onClick = { showMusicSheet = true })
        }

        AnimatedVisibility(visible = soloIndex >= 0, enter = fadeIn(), exit = fadeOut()) {
            if (soloIndex in soloTitles.indices) {
                val isLeft = soloIndex % 2 == 0
                val deck = if (isLeft) leftDeck else rightDeck
                val active = (if (isLeft) seqPowerA else seqPowerB) && deck.volume > 0.01f
                val accent = if (deck.deckId == DeckId.A) DeckACyan else DeckBCrimson
                val (t, sub) = soloTitles[soloIndex]
                RackSoloModalShell(t, "$sub · Deck ${deck.deckId.name}", accent, "rack15", { soloIndex = (soloIndex - 1 + soloTitles.size) % soloTitles.size }, { soloIndex = (soloIndex + 1) % soloTitles.size }, { soloIndex = -1 }) {
                    when (soloIndex) {
                        0, 1 -> ProAudioDistributorUnit("solo15_dist", if (isLeft) "220v" else "224v", active, deck.vuLevel, deck.vuPeak, uiState.beatStep, { togglePower(deck, isLeft) }, magnified = true)
                        2 -> DualRowGraphicEq11Unit(Rack11UnitId.DUAL_EQ_A, "ProTech", "EQ-215", "EQ-2", "14-BAND", false, deck.graphicEq14, deck.graphicEqEnabled && active, deck.gain, deck.filter, deck.vuLevel, accent, "solo15_eq_l", { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, { viewModel.setDeckGain(deck.deckId, it) }, { viewModel.setDeckFilter(deck.deckId, it) }, magnified = true)
                        3 -> DualRowGraphicEq11Unit(Rack11UnitId.DUAL_EQ_B, "dbx", "231", "DBX 231", "14-BAND", true, deck.graphicEq14, deck.graphicEqEnabled && active, deck.gain, deck.filter, deck.vuLevel, accent, "solo15_eq_r", { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, { viewModel.setDeckGain(deck.deckId, it) }, { viewModel.setDeckFilter(deck.deckId, it) }, magnified = true)
                        4 -> NaCrossover13Unit("solo15_na", "X-L229", Color(0xFFECEFF1), naPower, listOf(leftDeck.lowCut, leftDeck.eqLow, leftDeck.eqMid, leftDeck.eqHigh), listOf(rightDeck.lowCut, rightDeck.eqLow, rightDeck.eqMid, rightDeck.eqHigh), listOf("LO CUT", "BASS", "MID", "HIGH"), listOf("LO CUT", "BASS", "MID", "HIGH"), leftDeck.vuLevel, rightDeck.vuLevel, leftDeck.vuPeak, rightDeck.vuPeak, { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(leftDeck.deckId, v); 1 -> viewModel.setDeckEqLow(leftDeck.deckId, v); 2 -> viewModel.setDeckEqMid(leftDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(leftDeck.deckId, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(rightDeck.deckId, v); 1 -> viewModel.setDeckEqLow(rightDeck.deckId, v); 2 -> viewModel.setDeckEqMid(rightDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(rightDeck.deckId, v) } }, { naPower = !naPower }, DeckACyan, DeckBCrimson, magnified = true)
                        5, 6 -> OkAudioSoundUnit(if (isLeft) Rack11UnitId.OK_AUDIO_A else Rack11UnitId.OK_AUDIO_B, active, deck.eqHigh, deck.eqMidHigh, deck.vuLevel, deck.vuPeak, accent, "solo15_ok", { viewModel.setDeckEqHigh(deck.deckId, it) }, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, magnified = true)
                        7 -> MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_A, active && msStages[0], deck.eqMid, deck.fxRate, deck.vuLevel, deck.vuPeak, "solo15_ms_l", { viewModel.setDeckEqMid(deck.deckId, it) }, { viewModel.setDeckFxRate(deck.deckId, it) }, { msStages[0] = !msStages[0] }, magnified = true)
                        8 -> MsMusicSoundUnit(Rack11UnitId.MS_MUSIC_B, active && msStages[1], deck.eqMid, deck.fxRate, deck.vuLevel, deck.vuPeak, "solo15_ms_r", { viewModel.setDeckEqMid(deck.deckId, it) }, { viewModel.setDeckFxRate(deck.deckId, it) }, { msStages[1] = !msStages[1] }, magnified = true)
                        9 -> ComsonSilverDna20kUnit("solo15_dna", silverDnaPower, leftDeck.volume, rightDeck.volume, maxOf(leftDeck.vuLevel, rightDeck.vuLevel), maxOf(leftDeck.vuPeak, rightDeck.vuPeak), DeckACyan, { viewModel.setDeckVolume(leftDeck.deckId, it) }, { viewModel.setDeckVolume(rightDeck.deckId, it) }, { silverDnaPower = !silverDnaPower }, magnified = true)
                        10 -> SoundstandardCa11Unit(Rack11UnitId.CA_SUB_A, "CA20", active, deck.subBassLevel, deck.eqLow, deck.vuLevel, deck.vuPeak, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckEqLow(deck.deckId, it) }, "solo15_ca20", magnified = true)
                        else -> SoundstandardCa11Unit(Rack11UnitId.CA_SUB_B, "CA50", active, deck.subBassLevel, deck.eqLow, deck.vuLevel, deck.vuPeak, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckEqLow(deck.deckId, it) }, "solo15_ca50", magnified = true)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showMusicSheet, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            MusicControlSheetOverlay(uiState = uiState, viewModel = viewModel, onDismiss = { showMusicSheet = false })
        }
    }
}
