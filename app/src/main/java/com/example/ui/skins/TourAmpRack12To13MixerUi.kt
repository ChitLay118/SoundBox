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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.roundToInt

/**
 * Shared silver aluminum + steel rail flightcase wrapper used by Players 12, 14, and 15.
 */
@Composable
internal fun SilverFlightcaseFrame(
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable (railContent: @Composable () -> Unit) -> Unit
) {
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
            .testTag(testTag)
    ) {
        content {
            Canvas(modifier = Modifier.width(6.dp).fillMaxHeight().background(Color(0xFF14171C))) {
                val cx = size.width / 2f
                val step = 14.dp.toPx()
                var y = step * 0.5f
                while (y < size.height - 4f) {
                    drawCircle(color = Color(0xFF8C94A0), radius = 1.4f, center = Offset(cx, y))
                    y += step
                }
            }
        }
    }
}

/**
 * Shared magnified Solo Unit modal wrapper for Players 12–15.
 */
@Composable
internal fun RackSoloModalShell(
    title: String,
    subtitle: String,
    accent: Color,
    tagPrefix: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    body: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905070A))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 20.dp)
            .testTag("${tagPrefix}_solo_unit_overlay"),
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
                .testTag("${tagPrefix}_solo_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = accent, fontFamily = DisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(subtitle, color = TextSecondary, fontFamily = MonoFontFamily, fontSize = 9.5.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = onPrev)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("${tagPrefix}_solo_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous unit", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = onNext)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("${tagPrefix}_solo_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next unit", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConsoleControlSurface)
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("${tagPrefix}_solo_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_dialog_desc), tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            body()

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

internal fun resolveSmartRackDecks(uiState: MixerUiState): Pair<DeckUiState, DeckUiState> {
    val hasDeckA = uiState.deckA.track != null || uiState.deckA.hasVideoLoaded
    val hasDeckB = uiState.deckB.track != null || uiState.deckB.hasVideoLoaded
    val left = if (hasDeckA || !hasDeckB) uiState.deckA else uiState.deckB
    val right = if (hasDeckB || !hasDeckA) uiState.deckB else uiState.deckA
    return left to right
}

/**
 * PLAYER 12: Exact 1:1 Image 1/3 Layout
 * PRO AUDIO DISTRIBUTOR 220V/224V · MS X-229 · PROTECH EQ-3
 * Left: NPE XL-1200 / 2200 / 4000 / AP-10000 · SOUNDSTANDARD CA20 · HA-6600
 * Right: Digital Blue LCD CA20 / CxD-12000 / AP-900 / T-12000 · COMSON DNA-20K · AT-10000 PRO
 */
@Composable
fun TourAmpRack12MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    var seqPowerA by remember { mutableStateOf(true) }
    var seqPowerB by remember { mutableStateOf(true) }
    val leftStages = remember { mutableStateListOf(true, true, true, true, true, true) }
    val rightStages = remember { mutableStateListOf(true, true) }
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
        "NPE XL-1200" to "Channel A High Power Stage",
        "CA20 Digital LCD" to "Channel B Dual Digital Power Stage",
        "NPE 2200" to "Channel A Mid Power Stage",
        "Comson CxD-12000 LCD" to "Channel B Digital Tour Stage",
        "NPE 4000" to "Channel A Low-Mid Power Stage",
        "AP-900 Digital LCD" to "Channel B High-Output Digital Stage",
        "AP-10000" to "Channel A Sub Power Stage",
        "T-12000 Digital LCD" to "Channel B Deep Bass Digital Stage",
        "SOUNDSTANDARD CA20" to "Channel A Touring Bass Amp",
        "COMSON DNA-20K" to "Channel B Master Tour Amp",
        "HA-6600 SUBWOOFER DRIVE" to "Channel A Master Sub Drive",
        "AT-10000 PRO" to "Channel B Master Output Amp"
    )

    BackHandler(enabled = soloIndex >= 0 || showMusicSheet) {
        if (soloIndex >= 0) soloIndex = -1 else showMusicSheet = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0C10), ConsoleBackgroundDeep)))
            .testTag("skin_pro_distributor_rack_12")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RackPinchZoomViewport(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SilverFlightcaseFrame(testTag = "tour_rack_12_chassis", modifier = Modifier.fillMaxWidth()) { rail ->
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        rail()
                        Column(
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val activeL = seqPowerA && leftDeck.volume > 0.01f
                            val accentL = if (leftDeck.deckId == DeckId.A) DeckACyan else DeckBCrimson
                            val liveVL = if (leftDeck.isPlaying) (220 - (leftDeck.vuPeak * 2f).roundToInt()).coerceIn(217, 223) else 220

                            ProAudioDistributorUnit("rack12_dist_l", "${liveVL}v", activeL, leftDeck.vuLevel, leftDeck.vuPeak, uiState.beatStep, { togglePower(leftDeck, true) }, onDoubleTapUnit = { soloIndex = 0 })
                            MsX229CrossoverUnit(
                                "rack12_x229_l",
                                listOf(leftDeck.lowCut, leftDeck.eqLow, leftDeck.eqMid, leftDeck.eqHigh, leftDeck.gain, leftDeck.filter),
                                listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f),
                                listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"),
                                { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(leftDeck.deckId, v); 1 -> viewModel.setDeckEqLow(leftDeck.deckId, v); 2 -> viewModel.setDeckEqMid(leftDeck.deckId, v); 3 -> viewModel.setDeckEqHigh(leftDeck.deckId, v); 4 -> viewModel.setDeckGain(leftDeck.deckId, v); 5 -> viewModel.setDeckFilter(leftDeck.deckId, v) } },
                                leftDeck.vuLevel, leftDeck.vuPeak, activeL, leftDeck.graphicEqEnabled, { viewModel.setGraphicEqEnabled(leftDeck.deckId, !leftDeck.graphicEqEnabled) }, accentL,
                                onDoubleTapUnit = { soloIndex = 2 }
                            )
                            MsProtechEq3Unit(
                                "rack12_eq3_l", leftDeck.graphicEq14, leftDeck.graphicEqEnabled && activeL, leftDeck.gain, leftDeck.filter, leftDeck.vuLevel, accentL,
                                { b, v -> viewModel.setGraphicEqBand(leftDeck.deckId, b, v) },
                                { viewModel.setGraphicEqEnabled(leftDeck.deckId, !leftDeck.graphicEqEnabled) },
                                { viewModel.setDeckGain(leftDeck.deckId, it) },
                                { viewModel.setDeckFilter(leftDeck.deckId, it) },
                                onDoubleTapUnit = { soloIndex = 4 }
                            )
                            NpeRedLabelAmpUnit("rack12_xl1200_l", "NPE XL-1200", true, activeL && leftStages[0], leftDeck.eqHigh, leftDeck.eqMidHigh, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckEqHigh(leftDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(leftDeck.deckId, it) }, { leftStages[0] = !leftStages[0] }, onDoubleTapUnit = { soloIndex = 6 })
                            NpeRedLabelAmpUnit("rack12_2200_l", "NPE 2200", true, activeL && leftStages[1], leftDeck.eqMid, leftDeck.fxRate, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckEqMid(leftDeck.deckId, it) }, { viewModel.setDeckFxRate(leftDeck.deckId, it) }, { leftStages[1] = !leftStages[1] }, onDoubleTapUnit = { soloIndex = 8 })
                            NpeRedLabelAmpUnit("rack12_4000_l", "NPE 4000", true, activeL && leftStages[2], leftDeck.eqLow, leftDeck.eqSubBass, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckEqLow(leftDeck.deckId, it) }, { viewModel.setDeckEqSubBass(leftDeck.deckId, it) }, { leftStages[2] = !leftStages[2] }, onDoubleTapUnit = { soloIndex = 10 })
                            NpeRedLabelAmpUnit("rack12_ap10k_l", "AP-10000", false, activeL && leftStages[3], leftDeck.subBassLevel, leftDeck.fxDepth, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckSubBassLevel(leftDeck.deckId, it) }, { viewModel.setDeckFxDepth(leftDeck.deckId, it) }, { leftStages[3] = !leftStages[3] }, onDoubleTapUnit = { soloIndex = 12 })
                            CenterSwitchCa20Unit("rack12_ca20_l", "CA20", activeL && leftStages[4], leftDeck.subBassLevel, leftDeck.eqLow, accentL, { viewModel.setDeckSubBassLevel(leftDeck.deckId, it) }, { viewModel.setDeckEqLow(leftDeck.deckId, it) }, { leftStages[4] = !leftStages[4] }, onDoubleTapUnit = { soloIndex = 14 })
                            SubwooferDriveMeterAmpUnit("rack12_ha6600_l", "HA-6600", "SUBWOOFER DRIVE", activeL && leftStages[5], leftDeck.volume, leftDeck.gain, leftDeck.vuLevel, leftDeck.vuPeak, accentL, { viewModel.setDeckVolume(leftDeck.deckId, it) }, { viewModel.setDeckGain(leftDeck.deckId, it) }, { togglePower(leftDeck, true) }, onDoubleTapUnit = { soloIndex = 16 })
                        }
                        rail()
                        Column(
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val activeR = seqPowerB && rightDeck.volume > 0.01f
                            val accentR = if (rightDeck.deckId == DeckId.B) DeckBCrimson else DeckACyan
                            val liveVR = if (rightDeck.isPlaying) (224 - (rightDeck.vuPeak * 2f).roundToInt()).coerceIn(220, 226) else 224

                            ProAudioDistributorUnit("rack12_dist_r", "${liveVR}v", activeR, rightDeck.vuLevel, rightDeck.vuPeak, uiState.beatStep, { togglePower(rightDeck, false) }, onDoubleTapUnit = { soloIndex = 1 })
                            MsX229CrossoverUnit(
                                "rack12_x229_r",
                                listOf(rightDeck.subBassLevel, rightDeck.eqSubBass, rightDeck.eqMidHigh, rightDeck.sweepKnob, rightDeck.highCut, rightDeck.fxWetDry),
                                listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f),
                                listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"),
                                { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(rightDeck.deckId, v); 1 -> viewModel.setDeckEqSubBass(rightDeck.deckId, v); 2 -> viewModel.setDeckEqMidHigh(rightDeck.deckId, v); 3 -> viewModel.setDeckSweepKnob(rightDeck.deckId, v); 4 -> viewModel.setDeckHighCut(rightDeck.deckId, v); 5 -> viewModel.setDeckFxWetDry(rightDeck.deckId, v) } },
                                rightDeck.vuLevel, rightDeck.vuPeak, activeR, uiState.linkEqChAB, { viewModel.toggleLinkEqChAB() }, accentR,
                                onDoubleTapUnit = { soloIndex = 3 }
                            )
                            MsProtechEq3Unit(
                                "rack12_eq3_r", rightDeck.graphicEq14, rightDeck.graphicEqEnabled && activeR, rightDeck.gain, rightDeck.filter, rightDeck.vuLevel, accentR,
                                { b, v -> viewModel.setGraphicEqBand(rightDeck.deckId, b, v) },
                                { viewModel.setGraphicEqEnabled(rightDeck.deckId, !rightDeck.graphicEqEnabled) },
                                { viewModel.setDeckGain(rightDeck.deckId, it) },
                                { viewModel.setDeckFilter(rightDeck.deckId, it) },
                                onDoubleTapUnit = { soloIndex = 5 }
                            )
                            DigitalBlueLcdAmpUnit("rack12_lcd_ca20_r", "CA20", null, 820, 880, false, activeR, rightDeck.eqHigh, rightDeck.eqMidHigh, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckEqHigh(rightDeck.deckId, it) }, { viewModel.setDeckEqMidHigh(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 7 })
                            DigitalBlueLcdAmpUnit("rack12_lcd_cxd_r", "Comson", "CxD-12000", 800, 298, false, activeR, rightDeck.eqMid, rightDeck.fxRate, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckEqMid(rightDeck.deckId, it) }, { viewModel.setDeckFxRate(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 9 })
                            DigitalBlueLcdAmpUnit("rack12_lcd_ap900_r", "AP-900", null, 2680, 588, true, activeR, rightDeck.eqLow, rightDeck.eqSubBass, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckEqLow(rightDeck.deckId, it) }, { viewModel.setDeckEqSubBass(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 11 })
                            DigitalBlueLcdAmpUnit("rack12_lcd_t12k_r", "T-12000", null, 2280, 218, true, activeR, rightDeck.subBassLevel, rightDeck.fxDepth, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckSubBassLevel(rightDeck.deckId, it) }, { viewModel.setDeckFxDepth(rightDeck.deckId, it) }, onDoubleTapUnit = { soloIndex = 13 })
                            SubwooferDriveMeterAmpUnit("rack12_comson_r", "COMSON", "DNA-20K", activeR && rightStages[0], rightDeck.volume, rightDeck.gain, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckVolume(rightDeck.deckId, it) }, { viewModel.setDeckGain(rightDeck.deckId, it) }, { rightStages[0] = !rightStages[0] }, onDoubleTapUnit = { soloIndex = 15 })
                            SubwooferDriveMeterAmpUnit("rack12_at10k_r", "AT-10000 PRO", null, activeR && rightStages[1], rightDeck.volume, rightDeck.gain, rightDeck.vuLevel, rightDeck.vuPeak, accentR, { viewModel.setDeckVolume(rightDeck.deckId, it) }, { viewModel.setDeckGain(rightDeck.deckId, it) }, { togglePower(rightDeck, false) }, onDoubleTapUnit = { soloIndex = 17 })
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
                RackSoloModalShell(
                    title = t,
                    subtitle = "$sub · Deck ${deck.deckId.name}",
                    accent = accent,
                    tagPrefix = "rack12",
                    onPrev = { soloIndex = (soloIndex - 1 + soloTitles.size) % soloTitles.size },
                    onNext = { soloIndex = (soloIndex + 1) % soloTitles.size },
                    onDismiss = { soloIndex = -1 }
                ) {
                    when (soloIndex) {
                        0, 1 -> ProAudioDistributorUnit("solo12_dist", if (isLeft) "220v" else "224v", active, deck.vuLevel, deck.vuPeak, uiState.beatStep, { togglePower(deck, isLeft) }, magnified = true)
                        2 -> MsX229CrossoverUnit("solo12_x229_l", listOf(deck.lowCut, deck.eqLow, deck.eqMid, deck.eqHigh, deck.gain, deck.filter), listOf(0f, 0.5f, 0.5f, 0.5f, 0.7f, 0.5f), listOf("LOW CUT", "BASS", "MID", "HIGH", "GAIN", "FILTER"), { i, v -> when (i) { 0 -> viewModel.setDeckLowCut(deck.deckId, v); 1 -> viewModel.setDeckEqLow(deck.deckId, v); 2 -> viewModel.setDeckEqMid(deck.deckId, v); 3 -> viewModel.setDeckEqHigh(deck.deckId, v); 4 -> viewModel.setDeckGain(deck.deckId, v); 5 -> viewModel.setDeckFilter(deck.deckId, v) } }, deck.vuLevel, deck.vuPeak, active, deck.graphicEqEnabled, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, accent, magnified = true)
                        3 -> MsX229CrossoverUnit("solo12_x229_r", listOf(deck.subBassLevel, deck.eqSubBass, deck.eqMidHigh, deck.sweepKnob, deck.highCut, deck.fxWetDry), listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f), listOf("SUB LVL", "SUB EQ", "MID-HI", "SWEEP", "HI CUT", "FX WET"), { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(deck.deckId, v); 1 -> viewModel.setDeckEqSubBass(deck.deckId, v); 2 -> viewModel.setDeckEqMidHigh(deck.deckId, v); 3 -> viewModel.setDeckSweepKnob(deck.deckId, v); 4 -> viewModel.setDeckHighCut(deck.deckId, v); 5 -> viewModel.setDeckFxWetDry(deck.deckId, v) } }, deck.vuLevel, deck.vuPeak, active, uiState.linkEqChAB, { viewModel.toggleLinkEqChAB() }, accent, magnified = true)
                        4, 5 -> MsProtechEq3Unit("solo12_eq3", deck.graphicEq14, deck.graphicEqEnabled && active, deck.gain, deck.filter, deck.vuLevel, accent, { b, v -> viewModel.setGraphicEqBand(deck.deckId, b, v) }, { viewModel.setGraphicEqEnabled(deck.deckId, !deck.graphicEqEnabled) }, { viewModel.setDeckGain(deck.deckId, it) }, { viewModel.setDeckFilter(deck.deckId, it) }, magnified = true)
                        6 -> NpeRedLabelAmpUnit("solo12_xl", "NPE XL-1200", true, active && leftStages[0], deck.eqHigh, deck.eqMidHigh, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqHigh(deck.deckId, it) }, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, { leftStages[0] = !leftStages[0] }, magnified = true)
                        7 -> DigitalBlueLcdAmpUnit("solo12_ca20_lcd", "CA20", null, 820, 880, false, active, deck.eqHigh, deck.eqMidHigh, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqHigh(deck.deckId, it) }, { viewModel.setDeckEqMidHigh(deck.deckId, it) }, magnified = true)
                        8 -> NpeRedLabelAmpUnit("solo12_22", "NPE 2200", true, active && leftStages[1], deck.eqMid, deck.fxRate, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqMid(deck.deckId, it) }, { viewModel.setDeckFxRate(deck.deckId, it) }, { leftStages[1] = !leftStages[1] }, magnified = true)
                        9 -> DigitalBlueLcdAmpUnit("solo12_cxd", "Comson", "CxD-12000", 800, 298, false, active, deck.eqMid, deck.fxRate, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqMid(deck.deckId, it) }, { viewModel.setDeckFxRate(deck.deckId, it) }, magnified = true)
                        10 -> NpeRedLabelAmpUnit("solo12_40", "NPE 4000", true, active && leftStages[2], deck.eqLow, deck.eqSubBass, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqLow(deck.deckId, it) }, { viewModel.setDeckEqSubBass(deck.deckId, it) }, { leftStages[2] = !leftStages[2] }, magnified = true)
                        11 -> DigitalBlueLcdAmpUnit("solo12_ap9", "AP-900", null, 2680, 588, true, active, deck.eqLow, deck.eqSubBass, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckEqLow(deck.deckId, it) }, { viewModel.setDeckEqSubBass(deck.deckId, it) }, magnified = true)
                        12 -> NpeRedLabelAmpUnit("solo12_ap10", "AP-10000", false, active && leftStages[3], deck.subBassLevel, deck.fxDepth, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckFxDepth(deck.deckId, it) }, { leftStages[3] = !leftStages[3] }, magnified = true)
                        13 -> DigitalBlueLcdAmpUnit("solo12_t12", "T-12000", null, 2280, 218, true, active, deck.subBassLevel, deck.fxDepth, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckFxDepth(deck.deckId, it) }, magnified = true)
                        14 -> CenterSwitchCa20Unit("solo12_ca20", "CA20", active && leftStages[4], deck.subBassLevel, deck.eqLow, accent, { viewModel.setDeckSubBassLevel(deck.deckId, it) }, { viewModel.setDeckEqLow(deck.deckId, it) }, { leftStages[4] = !leftStages[4] }, magnified = true)
                        15 -> SubwooferDriveMeterAmpUnit("solo12_comson", "COMSON", "DNA-20K", active && rightStages[0], deck.volume, deck.gain, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckVolume(deck.deckId, it) }, { viewModel.setDeckGain(deck.deckId, it) }, { rightStages[0] = !rightStages[0] }, magnified = true)
                        16 -> SubwooferDriveMeterAmpUnit("solo12_ha6600", "HA-6600", "SUBWOOFER DRIVE", active && leftStages[5], deck.volume, deck.gain, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckVolume(deck.deckId, it) }, { viewModel.setDeckGain(deck.deckId, it) }, { togglePower(deck, true) }, magnified = true)
                        else -> SubwooferDriveMeterAmpUnit("solo12_at10", "AT-10000 PRO", null, active && rightStages[1], deck.volume, deck.gain, deck.vuLevel, deck.vuPeak, accent, { viewModel.setDeckVolume(deck.deckId, it) }, { viewModel.setDeckGain(deck.deckId, it) }, { togglePower(deck, false) }, magnified = true)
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
 * PLAYER 13: Exact 1:1 Image 5 Layout
 * NA X-L229 · NA X-M229 · NA X-H229 · NA 2029 Control Amplifier · Silver Comson DNA-20K
 */
@Composable
fun NaComsonStack13MixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    var savedVolA by remember { mutableFloatStateOf(uiState.deckA.volume.coerceAtLeast(0.75f)) }
    var savedVolB by remember { mutableFloatStateOf(uiState.deckB.volume.coerceAtLeast(0.75f)) }
    val xoverPower = remember { mutableStateListOf(true, true, true) }
    var controlPower by remember { mutableStateOf(true) }
    var dnaPower by remember { mutableStateOf(true) }
    var soloIndex by remember { mutableIntStateOf(-1) }
    var showMusicSheet by remember { mutableStateOf(false) }

    val deckA = uiState.deckA
    val deckB = uiState.deckB

    fun toggleMasterDnaPower() {
        dnaPower = !dnaPower
        if (!dnaPower) {
            if (deckA.volume > 0.02f) savedVolA = deckA.volume
            if (deckB.volume > 0.02f) savedVolB = deckB.volume
            viewModel.setDeckVolume(DeckId.A, 0f)
            viewModel.setDeckVolume(DeckId.B, 0f)
        } else {
            viewModel.setDeckVolume(DeckId.A, savedVolA.coerceAtLeast(0.7f))
            viewModel.setDeckVolume(DeckId.B, savedVolB.coerceAtLeast(0.7f))
        }
    }

    val soloTitles = listOf(
        "NA X-L229 CROSSOVER" to "Sub / Low Dual-Deck Crossover",
        "NA X-M229 CROSSOVER" to "Mid / Sweep Dual-Deck Crossover",
        "NA X-H229 CROSSOVER" to "High / FX Dual-Deck Crossover",
        "NA 2029 CONTROL AMP" to "Multi-Band Faders & Color EQ Knobs",
        "Comson DNA-20K (Silver)" to "High Current Dual Bridge Power Amp"
    )

    BackHandler(enabled = soloIndex >= 0 || showMusicSheet) {
        if (soloIndex >= 0) soloIndex = -1 else showMusicSheet = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0C10), ConsoleBackgroundDeep)))
            .testTag("skin_na_comson_stack_13")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RackPinchZoomViewport(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SilverFlightcaseFrame(testTag = "na_comson_rack_13_chassis", modifier = Modifier.fillMaxWidth()) { rail ->
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        rail()
                        Column(
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            NaCrossover13Unit(
                                "rack13_xl229", "X-L229", Color(0xFFECEFF1), xoverPower[0] && dnaPower,
                                listOf(deckA.subBassLevel, deckA.eqSubBass, deckA.eqLow, deckA.lowCut),
                                listOf(deckB.subBassLevel, deckB.eqSubBass, deckB.eqLow, deckB.lowCut),
                                listOf("SUB", "SUB EQ", "BASS", "LO CUT"),
                                listOf("SUB", "SUB EQ", "BASS", "LO CUT"),
                                deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak,
                                { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(DeckId.A, v); 1 -> viewModel.setDeckEqSubBass(DeckId.A, v); 2 -> viewModel.setDeckEqLow(DeckId.A, v); 3 -> viewModel.setDeckLowCut(DeckId.A, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(DeckId.B, v); 1 -> viewModel.setDeckEqSubBass(DeckId.B, v); 2 -> viewModel.setDeckEqLow(DeckId.B, v); 3 -> viewModel.setDeckLowCut(DeckId.B, v) } },
                                { xoverPower[0] = !xoverPower[0] }, DeckACyan, DeckBCrimson,
                                onDoubleTapUnit = { soloIndex = 0 }
                            )
                            NaCrossover13Unit(
                                "rack13_xm229", "X-M229", Color(0xFFFFD54F), xoverPower[1] && dnaPower,
                                listOf(deckA.eqMid, deckA.eqMidHigh, deckA.sweepKnob, deckA.filter),
                                listOf(deckB.eqMid, deckB.eqMidHigh, deckB.sweepKnob, deckB.filter),
                                listOf("MID", "MID-HI", "SWEEP", "FILTER"),
                                listOf("MID", "MID-HI", "SWEEP", "FILTER"),
                                deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak,
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqMid(DeckId.A, v); 1 -> viewModel.setDeckEqMidHigh(DeckId.A, v); 2 -> viewModel.setDeckSweepKnob(DeckId.A, v); 3 -> viewModel.setDeckFilter(DeckId.A, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqMid(DeckId.B, v); 1 -> viewModel.setDeckEqMidHigh(DeckId.B, v); 2 -> viewModel.setDeckSweepKnob(DeckId.B, v); 3 -> viewModel.setDeckFilter(DeckId.B, v) } },
                                { xoverPower[1] = !xoverPower[1] }, DeckACyan, DeckBCrimson,
                                onDoubleTapUnit = { soloIndex = 1 }
                            )
                            NaCrossover13Unit(
                                "rack13_xh229", "X-H229", Color(0xFF80DEEA), xoverPower[2] && dnaPower,
                                listOf(deckA.eqHigh, deckA.highCut, deckA.fxWetDry, deckA.fxRate),
                                listOf(deckB.eqHigh, deckB.highCut, deckB.fxWetDry, deckB.fxRate),
                                listOf("HIGH", "HI CUT", "FX WET", "FX RATE"),
                                listOf("HIGH", "HI CUT", "FX WET", "FX RATE"),
                                deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak,
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.A, v); 1 -> viewModel.setDeckHighCut(DeckId.A, v); 2 -> viewModel.setDeckFxWetDry(DeckId.A, v); 3 -> viewModel.setDeckFxRate(DeckId.A, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.B, v); 1 -> viewModel.setDeckHighCut(DeckId.B, v); 2 -> viewModel.setDeckFxWetDry(DeckId.B, v); 3 -> viewModel.setDeckFxRate(DeckId.B, v) } },
                                { xoverPower[2] = !xoverPower[2] }, DeckACyan, DeckBCrimson,
                                onDoubleTapUnit = { soloIndex = 2 }
                            )
                            Na2029ControlAmpUnit(
                                "rack13_na2029", controlPower && dnaPower,
                                listOf(deckA.eqHigh, deckA.eqMid, deckA.eqLow, deckA.filter),
                                listOf(deckB.eqHigh, deckB.eqMid, deckB.eqLow, deckB.filter),
                                listOf(deckA.gain, deckA.eqLow, deckA.eqMid, deckA.eqHigh, deckB.eqLow, deckB.eqMid, uiState.masterVolume),
                                deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak,
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.A, v); 1 -> viewModel.setDeckEqMid(DeckId.A, v); 2 -> viewModel.setDeckEqLow(DeckId.A, v); 3 -> viewModel.setDeckFilter(DeckId.A, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.B, v); 1 -> viewModel.setDeckEqMid(DeckId.B, v); 2 -> viewModel.setDeckEqLow(DeckId.B, v); 3 -> viewModel.setDeckFilter(DeckId.B, v) } },
                                { i, v -> when (i) { 0 -> viewModel.setDeckGain(DeckId.A, v); 1 -> viewModel.setDeckEqLow(DeckId.A, v); 2 -> viewModel.setDeckEqMid(DeckId.A, v); 3 -> viewModel.setDeckEqHigh(DeckId.A, v); 4 -> viewModel.setDeckEqLow(DeckId.B, v); 5 -> viewModel.setDeckEqMid(DeckId.B, v); 6 -> viewModel.setMasterVolume(v) } },
                                { controlPower = !controlPower },
                                onDoubleTapUnit = { soloIndex = 3 }
                            )
                            ComsonSilverDna20kUnit(
                                "rack13_comson_silver", dnaPower && (deckA.volume > 0.01f || deckB.volume > 0.01f),
                                deckA.volume, deckB.volume,
                                maxOf(deckA.vuLevel, deckB.vuLevel), maxOf(deckA.vuPeak, deckB.vuPeak),
                                DeckACyan,
                                { viewModel.setDeckVolume(DeckId.A, it) },
                                { viewModel.setDeckVolume(DeckId.B, it) },
                                { toggleMasterDnaPower() },
                                onDoubleTapUnit = { soloIndex = 4 }
                            )
                        }
                        rail()
                    }
                }
            }

            RackMusicBottomBar(uiState.deckA.isPlaying, uiState.deckB.isPlaying, onClick = { showMusicSheet = true })
        }

        AnimatedVisibility(visible = soloIndex >= 0, enter = fadeIn(), exit = fadeOut()) {
            if (soloIndex in soloTitles.indices) {
                val (t, sub) = soloTitles[soloIndex]
                RackSoloModalShell(
                    title = t,
                    subtitle = "$sub · Dual Deck A & B",
                    accent = DeckACyan,
                    tagPrefix = "rack13",
                    onPrev = { soloIndex = (soloIndex - 1 + soloTitles.size) % soloTitles.size },
                    onNext = { soloIndex = (soloIndex + 1) % soloTitles.size },
                    onDismiss = { soloIndex = -1 }
                ) {
                    when (soloIndex) {
                        0 -> NaCrossover13Unit("solo13_xl", "X-L229", Color(0xFFECEFF1), xoverPower[0] && dnaPower, listOf(deckA.subBassLevel, deckA.eqSubBass, deckA.eqLow, deckA.lowCut), listOf(deckB.subBassLevel, deckB.eqSubBass, deckB.eqLow, deckB.lowCut), listOf("SUB", "SUB EQ", "BASS", "LO CUT"), listOf("SUB", "SUB EQ", "BASS", "LO CUT"), deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak, { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(DeckId.A, v); 1 -> viewModel.setDeckEqSubBass(DeckId.A, v); 2 -> viewModel.setDeckEqLow(DeckId.A, v); 3 -> viewModel.setDeckLowCut(DeckId.A, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckSubBassLevel(DeckId.B, v); 1 -> viewModel.setDeckEqSubBass(DeckId.B, v); 2 -> viewModel.setDeckEqLow(DeckId.B, v); 3 -> viewModel.setDeckLowCut(DeckId.B, v) } }, { xoverPower[0] = !xoverPower[0] }, DeckACyan, DeckBCrimson, magnified = true)
                        1 -> NaCrossover13Unit("solo13_xm", "X-M229", Color(0xFFFFD54F), xoverPower[1] && dnaPower, listOf(deckA.eqMid, deckA.eqMidHigh, deckA.sweepKnob, deckA.filter), listOf(deckB.eqMid, deckB.eqMidHigh, deckB.sweepKnob, deckB.filter), listOf("MID", "MID-HI", "SWEEP", "FILTER"), listOf("MID", "MID-HI", "SWEEP", "FILTER"), deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak, { i, v -> when (i) { 0 -> viewModel.setDeckEqMid(DeckId.A, v); 1 -> viewModel.setDeckEqMidHigh(DeckId.A, v); 2 -> viewModel.setDeckSweepKnob(DeckId.A, v); 3 -> viewModel.setDeckFilter(DeckId.A, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckEqMid(DeckId.B, v); 1 -> viewModel.setDeckEqMidHigh(DeckId.B, v); 2 -> viewModel.setDeckSweepKnob(DeckId.B, v); 3 -> viewModel.setDeckFilter(DeckId.B, v) } }, { xoverPower[1] = !xoverPower[1] }, DeckACyan, DeckBCrimson, magnified = true)
                        2 -> NaCrossover13Unit("solo13_xh", "X-H229", Color(0xFF80DEEA), xoverPower[2] && dnaPower, listOf(deckA.eqHigh, deckA.highCut, deckA.fxWetDry, deckA.fxRate), listOf(deckB.eqHigh, deckB.highCut, deckB.fxWetDry, deckB.fxRate), listOf("HIGH", "HI CUT", "FX WET", "FX RATE"), listOf("HIGH", "HI CUT", "FX WET", "FX RATE"), deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak, { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.A, v); 1 -> viewModel.setDeckHighCut(DeckId.A, v); 2 -> viewModel.setDeckFxWetDry(DeckId.A, v); 3 -> viewModel.setDeckFxRate(DeckId.A, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.B, v); 1 -> viewModel.setDeckHighCut(DeckId.B, v); 2 -> viewModel.setDeckFxWetDry(DeckId.B, v); 3 -> viewModel.setDeckFxRate(DeckId.B, v) } }, { xoverPower[2] = !xoverPower[2] }, DeckACyan, DeckBCrimson, magnified = true)
                        3 -> Na2029ControlAmpUnit("solo13_2029", controlPower && dnaPower, listOf(deckA.eqHigh, deckA.eqMid, deckA.eqLow, deckA.filter), listOf(deckB.eqHigh, deckB.eqMid, deckB.eqLow, deckB.filter), listOf(deckA.gain, deckA.eqLow, deckA.eqMid, deckA.eqHigh, deckB.eqLow, deckB.eqMid, uiState.masterVolume), deckA.vuLevel, deckB.vuLevel, deckA.vuPeak, deckB.vuPeak, { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.A, v); 1 -> viewModel.setDeckEqMid(DeckId.A, v); 2 -> viewModel.setDeckEqLow(DeckId.A, v); 3 -> viewModel.setDeckFilter(DeckId.A, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckEqHigh(DeckId.B, v); 1 -> viewModel.setDeckEqMid(DeckId.B, v); 2 -> viewModel.setDeckEqLow(DeckId.B, v); 3 -> viewModel.setDeckFilter(DeckId.B, v) } }, { i, v -> when (i) { 0 -> viewModel.setDeckGain(DeckId.A, v); 1 -> viewModel.setDeckEqLow(DeckId.A, v); 2 -> viewModel.setDeckEqMid(DeckId.A, v); 3 -> viewModel.setDeckEqHigh(DeckId.A, v); 4 -> viewModel.setDeckEqLow(DeckId.B, v); 5 -> viewModel.setDeckEqMid(DeckId.B, v); 6 -> viewModel.setMasterVolume(v) } }, { controlPower = !controlPower }, magnified = true)
                        else -> ComsonSilverDna20kUnit("solo13_dna", dnaPower && (deckA.volume > 0.01f || deckB.volume > 0.01f), deckA.volume, deckB.volume, maxOf(deckA.vuLevel, deckB.vuLevel), maxOf(deckA.vuPeak, deckB.vuPeak), DeckACyan, { viewModel.setDeckVolume(DeckId.A, it) }, { viewModel.setDeckVolume(DeckId.B, it) }, { toggleMasterDnaPower() }, magnified = true)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showMusicSheet, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            MusicControlSheetOverlay(uiState = uiState, viewModel = viewModel, onDismiss = { showMusicSheet = false })
        }
    }
}
