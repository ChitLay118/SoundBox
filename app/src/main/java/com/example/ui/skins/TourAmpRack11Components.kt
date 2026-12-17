package com.example.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.GRAPHIC_EQ_14_LABELS
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.UiFontFamily
import java.util.Locale
import kotlin.math.roundToInt

private val MsMusicBlue = Color(0xFF3FA2FF)
private val MsBlueMeterLow = Color(0xFF157BFF)
private val MsBlueMeterMid = Color(0xFF3CC8FF)
private val MsBlueMeterPeak = Color(0xFFB3F0FF)
private val RedMeshBase = Color(0xFFB71C1C)
private val RedMeshHighlight = Color(0xFFD92B2B)
private val DbxRedAccent = Color(0xFFE53935)
private val OkTitaniumTop = Color(0xFF454A54)
private val OkTitaniumMid = Color(0xFF2B2F37)
private val OkTitaniumBottom = Color(0xFF3A3F48)

enum class Rack11UnitId(
    val deckId: DeckId,
    val title: String,
    val subtitle: String
) {
    SEQ_A(DeckId.A, "Power Sequencer · 220V", "Channel A Power & Voltage Monitor"),
    SEQ_B(DeckId.B, "Power Sequencer · 221V", "Channel B Power & Voltage Monitor"),
    DUAL_EQ_A(DeckId.A, "ProTech EQ-215 · EQ-2", "Channel A · Dual-Row 14-Band Graphic EQ"),
    DUAL_EQ_B(DeckId.B, "DBX 231 Graphic EQ", "Channel B · Dual-Row 14-Band Graphic EQ"),
    XOVER_TOP_A(DeckId.A, "dbx 234XL Stereo Crossover", "Channel A · Cut / Bass / Mid / High / Gain / Filter"),
    XOVER_TOP_B(DeckId.B, "NA X-L229 / X-4229", "Channel B · Cut / Bass / Mid / High / Gain / Filter"),
    XOVER_BOT_A(DeckId.A, "dbx 234XL Sub Processor", "Channel A · Sub / Mid-Hi / Sweep / Hi-Cut / FX"),
    XOVER_BOT_B(DeckId.B, "NA X-1220 / X-M229", "Channel B · Sub / Mid-Hi / Sweep / Hi-Cut / FX"),
    OK_AUDIO_A(DeckId.A, "OK AUDIO SOUND", "Channel A · Dual Horizontal VU & High Stage"),
    OK_AUDIO_B(DeckId.B, "OK AUDIO SOUND", "Channel B · Dual Horizontal VU & High Stage"),
    MS_MUSIC_A(DeckId.A, "MS Music Sound", "Channel A · Red Mesh Blue-Meter Power Amp"),
    MS_MUSIC_B(DeckId.B, "MS Music Sound", "Channel B · Red Mesh Blue-Meter Power Amp"),
    NPE_AP_A(DeckId.A, "AP-10000 Power Amp", "Channel A · Low / Sub-Bass Power Stage"),
    NPE_AP_B(DeckId.B, "NPE 4000 / E-5000", "Channel B · Low / Sub-Bass Power Stage"),
    COMSON_A(DeckId.A, "Comson DNA-20K", "Channel A · Master Level & Gain Amp"),
    COMSON_B(DeckId.B, "Comson DNA-20K", "Channel B · Master Level & Gain Amp"),
    CA_SUB_A(DeckId.A, "SOUNDSTANDARD CA20", "Channel A · Sub Drive & Bass EQ"),
    CA_SUB_B(DeckId.B, "SOUNDSTANDARD CA50", "Channel B · Sub Drive & Bass EQ")
}

internal fun Modifier.rack11UnitDoubleTap(
    unitId: Rack11UnitId,
    enabled: Boolean,
    onDoubleTap: (() -> Unit)?
): Modifier = if (enabled && onDoubleTap != null) {
    this.pointerInput(unitId) {
        detectTapGestures(onDoubleTap = { onDoubleTap() })
    }
} else {
    this
}

/**
 * Row 1: Power Sequencer (220V Left / 221V Right + USB 5V port).
 */
@Composable
fun PowerSequencer11Unit(
    unitId: Rack11UnitId,
    voltageText: String,
    isPoweredOn: Boolean,
    vuLevel: Float,
    vuPeak: Float,
    beatStep: Int,
    onTogglePower: () -> Unit,
    deckTag: String,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeBeat = beatStep % 5
    val signalOn = isPoweredOn && vuLevel > 0.03f
    val peakHot = isPoweredOn && vuPeak > 0.82f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 66.dp else 24.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 12.dp else 4.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 10.dp else 3.dp)
    ) {
        val powerTouchModifier = if (magnified) {
            Modifier.minimumInteractiveComponentSize()
        } else {
            Modifier.sizeIn(minWidth = 22.dp, minHeight = 20.dp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.dp)
        ) {
            Box(
                modifier = powerTouchModifier
                    .clickable(onClick = onTogglePower)
                    .testTag("${deckTag}_seq11_power"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(if (magnified) 30.dp else 13.dp)
                        .height(if (magnified) 32.dp else 14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF0A0B0D))
                        .border(0.8.dp, Color(0xFF474C56), RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPoweredOn) "I" else "O",
                        color = if (isPoweredOn) RackSilverText else RackMutedText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (magnified) 12.sp else 6.5.sp
                    )
                }
            }
            Text(
                text = if (unitId == Rack11UnitId.SEQ_A) "220V" else "221V",
                color = RackMutedText,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (magnified) 8.sp else 4.2.sp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (magnified) 44.dp else 18.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0xFF050B18))
                .border(0.9.dp, Color(0xFF2D3C58), RoundedCornerShape(2.5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isPoweredOn) voltageText else "---",
                color = if (isPoweredOn) RackVoltBlue else Color(0xFF1D2C4A),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 24.sp else 10.5.sp,
                letterSpacing = if (magnified) 1.5.sp else 0.6.sp,
                maxLines = 1
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val colors = listOf(RackLedGreen, RackLedYellow, RackLedGreen, Color(0xFF2979FF), RackLedRed)
            colors.forEachIndexed { idx, col ->
                val lit = isPoweredOn && (idx == 0 || (signalOn && (idx == activeBeat || vuLevel > idx * 0.19f)) || (idx == 4 && peakHot))
                LedDot(color = col, isLit = lit, sizeDp = if (magnified) 8f else 3.4f)
            }
        }

        // Recessed USB light port badge matching the photo's right edge
        Box(
            modifier = Modifier
                .width(if (magnified) 38.dp else 17.dp)
                .height(if (magnified) 24.dp else 11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF0C0E12))
                .border(0.6.dp, Color(0xFF3E444F), RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "USB",
                color = if (isPoweredOn) Color(0xFF7CA7E8) else RackMutedText,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (magnified) 8.sp else 4.2.sp
            )
        }
    }
}

/**
 * Row 2: Dual-Row Graphic Equalizer ("ProTech EQ-215 / EQ-2" Left, "DBX 231" Right).
 */
@Composable
fun DualRowGraphicEq11Unit(
    unitId: Rack11UnitId,
    leftBrandTop: String,
    leftBrandSub: String,
    rightBadgeTop: String,
    rightBadgeSub: String,
    isDbxRed: Boolean,
    bands: List<Float>,
    eqEnabled: Boolean,
    gainValue: Float,
    filterValue: Float,
    vuLevel: Float,
    accent: Color,
    deckTag: String,
    onBandChange: (Int, Float) -> Unit,
    onToggleEq: () -> Unit,
    onGainChange: (Float) -> Unit,
    onFilterChange: (Float) -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 216.dp else 66.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 2.5.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        // Left Brand + Dual Knobs + Bypass LEDs
        Column(
            modifier = Modifier
                .width(if (magnified) 68.dp else 31.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = leftBrandTop,
                    color = if (isDbxRed) DbxRedAccent else RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = if (magnified) 10.sp else 5.0.sp,
                    maxLines = 1
                )
                Text(
                    text = leftBrandSub,
                    color = RackMutedText,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 7.sp else 3.8.sp,
                    maxLines = 1
                )
            }

            val bypassMod = if (magnified) Modifier.minimumInteractiveComponentSize() else Modifier.height(10.dp)
            Row(
                modifier = bypassMod
                    .fillMaxWidth()
                    .clickable(onClick = onToggleEq)
                    .testTag("${deckTag}_eq11_bypass"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedDot(RackLedRed, isLit = !eqEnabled || vuLevel > 0.85f, sizeDp = if (magnified) 6f else 2.8f)
                LedDot(RackLedYellow, isLit = eqEnabled && vuLevel > 0.45f, sizeDp = if (magnified) 6f else 2.8f)
                LedDot(RackLedGreen, isLit = eqEnabled, sizeDp = if (magnified) 6f else 2.8f)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp)
            ) {
                HardwareRotaryKnob(
                    value = gainValue,
                    onValueChange = onGainChange,
                    knobSize = if (magnified) 28.dp else 13.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    label = if (magnified) "GAIN" else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $rightBadgeTop Gain"
                )
                HardwareRotaryKnob(
                    value = filterValue,
                    onValueChange = onFilterChange,
                    knobSize = if (magnified) 28.dp else 13.dp,
                    defaultValue = 0.5f,
                    ringAccent = accent,
                    label = if (magnified) "FILTER" else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $rightBadgeTop Filter"
                )
            }
        }

        // Dual Stacked 14-Band Fader Banks
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.dp)
        ) {
            for (bank in 0..1) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(2.dp))
                        .background(RackRecessedDark)
                        .border(0.5.dp, Color(0xFF2B3038), RoundedCornerShape(2.dp))
                        .padding(horizontal = if (magnified) 4.dp else 1.5.dp, vertical = 1.5.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (magnified) 2.dp else 0.7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 14) {
                            HardwareVerticalEqSlider(
                                value = bands.getOrElse(i) { 0.5f },
                                enabled = eqEnabled,
                                accent = accent,
                                magnified = magnified,
                                accessibilityLabel = "$deckTag EQ Bank ${bank + 1} ${GRAPHIC_EQ_14_LABELS.getOrElse(i) { "${i + 1}" }}",
                                onValueChange = { onBandChange(i, it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("${deckTag}_eq11_b${bank}_$i")
                            )
                        }
                    }
                    if (magnified && bank == 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (i in 0 until 14) {
                                Text(
                                    text = GRAPHIC_EQ_14_LABELS.getOrElse(i) { "" }
                                        .replace("Hz", "")
                                        .replace("k", "K"),
                                    color = RackMutedText,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 5.8.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right Badge (`EQ-2` or `DBX 231`)
        Box(
            modifier = Modifier
                .width(if (magnified) 56.dp else 25.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2D323A), Color(0xFF191C21))))
                .border(0.6.dp, Color(0xFF444A55), RoundedCornerShape(2.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = rightBadgeTop,
                    color = RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (magnified) 10.sp else 5.2.sp,
                    maxLines = 1
                )
                Text(
                    text = if (eqEnabled) rightBadgeSub else "BYPASS",
                    color = if (eqEnabled) RackLedGreen else RackLedRed,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 7.sp else 3.8.sp,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Row 3 (Top & Bottom): dbx 234XL / NA X-L229 / NA X-1220 Dual Stacked Crossovers.
 */
@Composable
fun Crossover234XlUnit(
    unitId: Rack11UnitId,
    leftBrand: String,
    isLeftBrandRed: Boolean,
    rightModelLine1: String,
    rightModelLine2: String?,
    knobValues: List<Float>,
    knobDefaults: List<Float>,
    knobLabels: List<String>,
    onKnobChange: (Int, Float) -> Unit,
    vuLevel: Float,
    vuPeak: Float,
    isPoweredOn: Boolean,
    xoverActive: Boolean,
    onToggleXover: () -> Unit,
    accent: Color,
    deckTag: String,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 84.dp else 25.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 1.5.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        // Left Brand Box ("dbx" red or "NA")
        Box(
            modifier = Modifier
                .width(if (magnified) 42.dp else 18.dp)
                .height(if (magnified) 38.dp else 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isLeftBrandRed) Color(0xFF281214) else Color(0xFF262A32))
                .border(0.6.dp, if (isLeftBrandRed) DbxRedAccent.copy(alpha = 0.7f) else Color(0xFF474D57), RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = leftBrand,
                color = if (isLeftBrandRed) DbxRedAccent else RackSilverText,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (magnified) 12.sp else 5.8.sp,
                maxLines = 1
            )
        }

        // 6 Rotary Crossover Knobs + LED indicators + Red illuminated button
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until 6) {
                HardwareRotaryKnob(
                    value = knobValues.getOrElse(idx) { 0.5f },
                    onValueChange = { onKnobChange(idx, it) },
                    knobSize = if (magnified) 38.dp else 15.dp,
                    defaultValue = knobDefaults.getOrElse(idx) { 0.5f },
                    ringAccent = accent,
                    label = if (magnified) knobLabels.getOrElse(idx) { "" } else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $rightModelLine1 ${knobLabels.getOrElse(idx) { "Knob $idx" }}"
                )
                if (idx == 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LedDot(RackLedGreen, isLit = isPoweredOn && vuLevel > 0.04f, sizeDp = if (magnified) 6f else 2.6f)
                        LedDot(RackLedYellow, isLit = isPoweredOn && vuLevel > 0.48f, sizeDp = if (magnified) 6f else 2.6f)
                        LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.85f, sizeDp = if (magnified) 6f else 2.6f)
                    }
                }
            }
        }

        // Illuminated Red XOVER / LINK Pushbutton
        val btnMod = if (magnified) Modifier.minimumInteractiveComponentSize() else Modifier.sizeIn(minWidth = 14.dp, minHeight = 18.dp)
        Box(
            modifier = btnMod
                .clickable(onClick = onToggleXover)
                .testTag("${deckTag}_${unitId.name.lowercase(Locale.US)}_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (magnified) 18.dp else 8.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (xoverActive) RackLedRed else Color(0xFF4B1918))
                    .border(0.6.dp, Color(0xFF6B2A28), RoundedCornerShape(1.5.dp))
            )
        }

        // Right Model Badge
        Column(
            modifier = Modifier
                .width(if (magnified) 56.dp else 24.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF21242B))
                .border(0.6.dp, Color(0xFF40454F), RoundedCornerShape(2.dp))
                .padding(horizontal = 2.dp, vertical = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = rightModelLine1,
                color = RackSilverText,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 8.5.sp else 4.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
            if (!rightModelLine2.isNullOrBlank()) {
                Text(
                    text = rightModelLine2,
                    color = RackMutedText,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 7.sp else 3.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

/**
 * Row 4: "OK AUDIO SOUND" Brushed Titanium Amp with Horizontal LED Meters across Vents.
 */
@Composable
fun OkAudioSoundUnit(
    unitId: Rack11UnitId,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
    deckTag: String,
    onChAChange: (Float) -> Unit,
    onChBChange: (Float) -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 124.dp else 44.dp)
            .background(Brush.verticalGradient(listOf(OkTitaniumTop, OkTitaniumMid, OkTitaniumBottom)))
            .border(0.8.dp, Color(0xFF565C68))
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        // Left Vent + Horizontal LED Meter + Left Gain Knob
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SlottedCoolingVents(rows = 4, modifier = Modifier.fillMaxSize())
                HorizontalLedBarMeter(
                    level = if (isPoweredOn) vuLevel else 0f,
                    peak = if (isPoweredOn) vuPeak else 0f,
                    segments = 10,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(if (magnified) 14.dp else 5.5.dp)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
            HardwareRotaryKnob(
                value = chAValue,
                onValueChange = onChAChange,
                knobSize = if (magnified) 38.dp else 15.dp,
                defaultValue = 0.5f,
                ringAccent = accent,
                label = if (magnified) "HIGH GAIN" else null,
                labelFontSp = 7f,
                magnified = magnified,
                accessibilityLabel = "$deckTag OK Audio Left Gain"
            )
        }

        // Center Circular "OK AUDIO SOUND" Badge + Status LEDs
        Column(
            modifier = Modifier.width(if (magnified) 82.dp else 36.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (magnified) 56.dp else 25.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF262A30), Color(0xFF101216))))
                    .border(1.dp, Color(0xFF6B7280), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "OK",
                        color = Color.White,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = if (magnified) 17.sp else 7.8.sp,
                        lineHeight = if (magnified) 18.sp else 8.sp
                    )
                    Text(
                        text = "AUDIO SOUND",
                        color = RackSilverText.copy(alpha = 0.85f),
                        fontFamily = UiFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (magnified) 5.8.sp else 2.8.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(if (magnified) 4.dp else 1.5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.8.dp)) {
                LedDot(RackLedGreen, isLit = isPoweredOn, sizeDp = if (magnified) 5.5f else 2.6f)
                LedDot(RackLedYellow, isLit = isPoweredOn && vuLevel > 0.4f, sizeDp = if (magnified) 5.5f else 2.6f)
                LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.86f, sizeDp = if (magnified) 5.5f else 2.6f)
            }
        }

        // Right Vent + Horizontal LED Meter + Right Gain Knob
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SlottedCoolingVents(rows = 4, modifier = Modifier.fillMaxSize())
                HorizontalLedBarMeter(
                    level = if (isPoweredOn) (vuLevel * 0.96f).coerceIn(0f, 1f) else 0f,
                    peak = if (isPoweredOn) vuPeak else 0f,
                    segments = 10,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(if (magnified) 14.dp else 5.5.dp)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
            HardwareRotaryKnob(
                value = chBValue,
                onValueChange = onChBChange,
                knobSize = if (magnified) 38.dp else 15.dp,
                defaultValue = 0.5f,
                ringAccent = accent,
                label = if (magnified) "MID-HI" else null,
                labelFontSp = 7f,
                magnified = magnified,
                accessibilityLabel = "$deckTag OK Audio Right Gain"
            )
        }

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Row 5: "MS Music Sound" Amplifier (Bright Blue Header + Red Honeycomb Grilles + Blue Vertical Meters).
 */
@Composable
fun MsMusicSoundUnit(
    unitId: Rack11UnitId,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    deckTag: String,
    onChAChange: (Float) -> Unit,
    onChBChange: (Float) -> Unit,
    onTogglePower: () -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 148.dp else 54.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF1E2127), Color(0xFF0E1014))))
            .border(0.8.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp)
        ) {
            // Top blue brand bar
            Text(
                text = "MS Music Sound",
                color = if (isPoweredOn) MsMusicBlue else MsMusicBlue.copy(alpha = 0.45f),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 13.sp else 6.2.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Red Honeycomb Grille + Red Rocker Power Switch
                Box(
                    modifier = Modifier.weight(0.32f).fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    RedHoneycombGrille(
                        dotSpacingDp = if (magnified) 5.2f else 3.5f,
                        modifier = Modifier.fillMaxSize()
                    )
                    IlluminatedRedRockerSwitch(
                        isOn = isPoweredOn,
                        onToggle = onTogglePower,
                        magnified = magnified,
                        accessibilityLabel = "$deckTag MS Music Sound Power",
                        testTag = "${deckTag}_ms_power",
                        modifier = Modifier.padding(start = if (magnified) 6.dp else 2.dp)
                    )
                }

                // Center Blue Dual Vertical LED Meters + 2 Gain Knobs
                Column(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF05070B))
                            .border(0.6.dp, Color(0xFF2B3442), RoundedCornerShape(2.dp))
                            .padding(horizontal = if (magnified) 6.dp else 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BlueVerticalLedColumn(
                            level = if (isPoweredOn) vuLevel else 0f,
                            peak = if (isPoweredOn) vuPeak else 0f,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            listOf("0", "-6", "-12", "-24").forEach {
                                Text(
                                    text = it,
                                    color = RackSilverText.copy(alpha = 0.78f),
                                    fontFamily = MonoFontFamily,
                                    fontSize = if (magnified) 6.5.sp else 3.2.sp,
                                    lineHeight = if (magnified) 7.sp else 3.5.sp
                                )
                            }
                        }
                        BlueVerticalLedColumn(
                            level = if (isPoweredOn) (vuLevel * 0.94f).coerceIn(0f, 1f) else 0f,
                            peak = if (isPoweredOn) vuPeak else 0f,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        HardwareRotaryKnob(
                            value = chAValue,
                            onValueChange = onChAChange,
                            knobSize = if (magnified) 38.dp else 15.dp,
                            defaultValue = 0.5f,
                            ringAccent = MsMusicBlue,
                            label = if (magnified) "GAIN A" else null,
                            labelFontSp = 6.5f,
                            magnified = magnified,
                            accessibilityLabel = "$deckTag MS Music Gain A"
                        )
                        HardwareRotaryKnob(
                            value = chBValue,
                            onValueChange = onChBChange,
                            knobSize = if (magnified) 38.dp else 15.dp,
                            defaultValue = 0.5f,
                            ringAccent = MsMusicBlue,
                            label = if (magnified) "GAIN B" else null,
                            labelFontSp = 6.5f,
                            magnified = magnified,
                            accessibilityLabel = "$deckTag MS Music Gain B"
                        )
                    }
                }

                // Right Red Honeycomb Grille + Secondary Switch Indicator
                Box(
                    modifier = Modifier.weight(0.32f).fillMaxHeight(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    RedHoneycombGrille(
                        dotSpacingDp = if (magnified) 5.2f else 3.5f,
                        modifier = Modifier.fillMaxSize()
                    )
                    IlluminatedRedRockerSwitch(
                        isOn = isPoweredOn,
                        onToggle = onTogglePower,
                        magnified = magnified,
                        accessibilityLabel = "$deckTag MS Music Sound Power Right",
                        testTag = "${deckTag}_ms_power_r",
                        modifier = Modifier.padding(end = if (magnified) 6.dp else 2.dp)
                    )
                }
            }
        }

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Row 6: "AP-10000" (Left) & "NPE 4000/E-5000" (Right) Center-Meter Power Amp.
 */
@Composable
fun NpeApCenterMeterUnit(
    unitId: Rack11UnitId,
    title: String,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
    deckTag: String,
    onChAChange: (Float) -> Unit,
    onChBChange: (Float) -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 136.dp else 50.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.8.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        PerforatedHoneycombGrille(
            dotSpacingDp = if (magnified) 5.2f else 3.6f,
            modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp)
        )

        Column(
            modifier = Modifier.weight(0.52f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = RackSilverText,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 12.sp else 5.8.sp,
                maxLines = 1
            )

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (magnified) 3.dp else 1.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    listOf("CH", "SIG", "CLIP", "ON").forEach {
                        Text(
                            text = it,
                            color = RackMutedText,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (magnified) 6.5.sp else 3.3.sp
                        )
                    }
                }

                HardwareDualLedVuMeter(
                    levelL = vuLevel,
                    levelR = (vuLevel * 0.94f).coerceIn(0f, 1f),
                    peakL = vuPeak,
                    peakR = vuPeak,
                    isPoweredOn = isPoweredOn,
                    segments = 8,
                    magnified = magnified,
                    modifier = Modifier
                        .width(if (magnified) 30.dp else 13.dp)
                        .fillMaxHeight()
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.86f, sizeDp = if (magnified) 6f else 2.8f)
                    LedDot(RackLedYellow, isLit = isPoweredOn && vuLevel > 0.55f, sizeDp = if (magnified) 6f else 2.8f)
                    LedDot(Color(0xFF2979FF), isLit = !isPoweredOn, sizeDp = if (magnified) 6f else 2.8f)
                    LedDot(RackLedGreen, isLit = isPoweredOn, sizeDp = if (magnified) 6f else 2.8f)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 42.dp else 17.dp,
                    defaultValue = 0.5f,
                    ringAccent = accent,
                    label = if (magnified) "BASS" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $title Gain A"
                )
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 42.dp else 17.dp,
                    defaultValue = 0.5f,
                    ringAccent = accent,
                    label = if (magnified) "SUB LVL" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $title Gain B"
                )
            }
        }

        PerforatedHoneycombGrille(
            dotSpacingDp = if (magnified) 5.2f else 3.6f,
            modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp)
        )

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Row 7: "Comson DNA-20K" with Tall Dual Vertical LED Columns, Dual Knobs & Right Power Rocker.
 */
@Composable
fun ComsonDna20k11Unit(
    unitId: Rack11UnitId,
    isPoweredOn: Boolean,
    chAVolume: Float,
    chBGain: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
    deckTag: String,
    onChAVolumeChange: (Float) -> Unit,
    onChBGainChange: (Float) -> Unit,
    onTogglePower: () -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 168.dp else 64.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF23262D), Color(0xFF13151A))))
            .border(0.8.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.5.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))

        // Left & Center: Two tall LED bar columns sitting directly above CH A / CH B knobs
        Row(
            modifier = Modifier.weight(0.70f).fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                HardwareDualLedVuMeter(
                    levelL = vuLevel,
                    levelR = (vuLevel * 0.96f).coerceIn(0f, 1f),
                    peakL = vuPeak,
                    peakR = vuPeak,
                    isPoweredOn = isPoweredOn,
                    segments = 12,
                    magnified = magnified,
                    modifier = Modifier
                        .width(if (magnified) 26.dp else 11.dp)
                        .weight(1f)
                )
                Spacer(Modifier.height(if (magnified) 4.dp else 1.5.dp))
                HardwareRotaryKnob(
                    value = chAVolume,
                    onValueChange = onChAVolumeChange,
                    knobSize = if (magnified) 46.dp else 18.dp,
                    defaultValue = 0.85f,
                    ringAccent = accent,
                    label = if (magnified) "CH A VOL" else "CH A",
                    labelFontSp = if (magnified) 7.5f else 4.2f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag Comson DNA-20K Channel A Volume"
                )
            }

            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                HardwareDualLedVuMeter(
                    levelL = (vuLevel * 0.94f).coerceIn(0f, 1f),
                    levelR = vuLevel,
                    peakL = vuPeak,
                    peakR = vuPeak,
                    isPoweredOn = isPoweredOn,
                    segments = 12,
                    magnified = magnified,
                    modifier = Modifier
                        .width(if (magnified) 26.dp else 11.dp)
                        .weight(1f)
                )
                Spacer(Modifier.height(if (magnified) 4.dp else 1.5.dp))
                HardwareRotaryKnob(
                    value = chBGain,
                    onValueChange = onChBGainChange,
                    knobSize = if (magnified) 46.dp else 18.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    label = if (magnified) "CH B GAIN" else "CH B",
                    labelFontSp = if (magnified) 7.5f else 4.2f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag Comson DNA-20K Channel B Gain"
                )
            }
        }

        // Right Side: "Comson DNA-20K" + Vertical Power Switch
        Column(
            modifier = Modifier.weight(0.30f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Comson",
                    color = RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = if (magnified) 13.sp else 6.2.sp,
                    maxLines = 1
                )
                Text(
                    text = "DNA-20K",
                    color = RackSilverText.copy(alpha = 0.88f),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 10.sp else 5.0.sp,
                    maxLines = 1
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PilotLampRockerSwitch(
                    isOn = isPoweredOn,
                    pilotColor = Color(0xFFFF8F00),
                    onToggle = onTogglePower,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag Comson DNA-20K Power",
                    testTag = "${deckTag}_comson11_power"
                )
                Text(
                    text = "POWER",
                    color = RackMutedText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 7.sp else 3.8.sp
                )
            }
        }

        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
    }
}

/**
 * Row 8 (Bottom): "SOUNDSTANDARD CA20" (Left) & "SOUNDSTANDARD CA50" (Right).
 */
@Composable
fun SoundstandardCa11Unit(
    unitId: Rack11UnitId,
    modelText: String,
    isPoweredOn: Boolean,
    knobLeftValue: Float,
    knobRightValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    onLeftKnobChange: (Float) -> Unit,
    onRightKnobChange: (Float) -> Unit,
    deckTag: String,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 152.dp else 58.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF1F2228), Color(0xFF121417))))
            .border(0.8.dp, RackFaceplateBorder)
            .rack11UnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.5.dp)
            .testTag(if (magnified) "solo_11_unit_${unitId.name.lowercase(Locale.US)}" else "rack11_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF101216))
                .border(0.8.dp, Color(0xFF2D323A), RoundedCornerShape(2.dp))
        ) {
            PerforatedHoneycombGrille(
                modifier = Modifier.fillMaxSize(),
                dotSpacingDp = if (magnified) 5.5f else 3.8f
            )

            Text(
                text = modelText,
                color = if (isPoweredOn) RackCaElectricBlue.copy(alpha = 0.94f) else RackCaElectricBlue.copy(alpha = 0.35f),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (magnified) 62.sp else 25.sp,
                letterSpacing = (-1.0).sp,
                modifier = Modifier.align(Alignment.Center)
            )

            // SOUNDSTANDARD circular logo + wordmark centered near top
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (magnified) 6.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (magnified) 12.dp else 5.5.dp)
                        .clip(CircleShape)
                        .border(1.dp, RackSilverText, CircleShape)
                )
                Text(
                    text = "SOUNDSTANDARD",
                    color = RackSilverText.copy(alpha = 0.94f),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (magnified) 8.5.sp else 4.0.sp,
                    letterSpacing = 0.4.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (magnified) 28.dp else 9.dp,
                        end = if (magnified) 28.dp else 9.dp,
                        bottom = if (magnified) 8.dp else 3.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                HardwareRotaryKnob(
                    value = knobLeftValue,
                    onValueChange = onLeftKnobChange,
                    knobSize = if (magnified) 54.dp else 22.dp,
                    defaultValue = 0.5f,
                    ringAccent = Color(0xFF4C8DFF),
                    label = if (magnified) "SUB DRIVE" else null,
                    labelFontSp = 8f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag SOUNDSTANDARD $modelText Sub Drive"
                )

                Column(
                    modifier = Modifier.padding(bottom = if (magnified) 6.dp else 2.dp),
                    verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.88f, sizeDp = if (magnified) 7f else 3f)
                    LedDot(RackLedYellow, isLit = isPoweredOn && vuPeak > 0.72f, sizeDp = if (magnified) 7f else 3f)
                    LedDot(RackLedGreen, isLit = isPoweredOn && vuLevel > 0.04f, sizeDp = if (magnified) 7f else 3f)
                    LedDot(Color(0xFF2979FF), isLit = !isPoweredOn, sizeDp = if (magnified) 7f else 3f)
                }

                HardwareRotaryKnob(
                    value = knobRightValue,
                    onValueChange = onRightKnobChange,
                    knobSize = if (magnified) 54.dp else 22.dp,
                    defaultValue = 0.5f,
                    ringAccent = Color(0xFF4C8DFF),
                    label = if (magnified) "BASS EQ" else null,
                    labelFontSp = 8f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag SOUNDSTANDARD $modelText Bass EQ"
                )
            }
        }

        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
    }
}

@Composable
private fun HorizontalLedBarMeter(
    level: Float,
    peak: Float,
    segments: Int,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(1.5.dp))
            .background(Color(0xFF06080B))
            .padding(1.dp)
    ) {
        val gap = 1.6f
        val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(1.4f)
        val litCount = (level * segments).roundToInt().coerceIn(0, segments)
        val peakIdx = if (peak > 0.05f) ((peak * segments).roundToInt() - 1).coerceIn(0, segments - 1) else -1
        for (i in 0 until segments) {
            val x = i * (segW + gap)
            val norm = (i + 1f) / segments
            val activeColor = when {
                norm <= 0.62f -> RackLedGreen
                norm <= 0.84f -> RackLedYellow
                else -> RackLedRed
            }
            val lit = i < litCount
            val isPeak = i == peakIdx
            drawRoundRect(
                color = when {
                    lit -> activeColor
                    isPeak -> activeColor.copy(alpha = 0.9f)
                    else -> RackLedOff
                },
                topLeft = Offset(x, 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(1f, 1f)
            )
        }
    }
}

@Composable
private fun BlueVerticalLedColumn(
    level: Float,
    peak: Float,
    modifier: Modifier = Modifier
) {
    val segments = 9
    Canvas(modifier = modifier) {
        val gap = 1.6f
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1.4f)
        val litCount = (level * segments).roundToInt().coerceIn(0, segments)
        val peakIdx = if (peak > 0.05f) ((peak * segments).roundToInt() - 1).coerceIn(0, segments - 1) else -1
        for (i in 0 until segments) {
            val fromTop = segments - 1 - i
            val y = fromTop * (segH + gap)
            val norm = (i + 1f) / segments
            val activeColor = when {
                norm <= 0.60f -> MsBlueMeterLow
                norm <= 0.86f -> MsBlueMeterMid
                else -> MsBlueMeterPeak
            }
            val lit = i < litCount
            val isPeak = i == peakIdx
            drawRoundRect(
                color = when {
                    lit -> activeColor
                    isPeak -> MsBlueMeterPeak
                    else -> Color(0xFF131A26)
                },
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
        }
    }
}

@Composable
private fun RedHoneycombGrille(
    modifier: Modifier = Modifier,
    dotSpacingDp: Float = 3.6f
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(RedMeshHighlight, RedMeshBase)))
            .border(0.8.dp, Color(0xFFE54848), RoundedCornerShape(2.dp))
    ) {
        val step = dotSpacingDp.dp.toPx().coerceAtLeast(3.2f)
        val radius = (step * 0.31f).coerceAtLeast(1.0f)
        var row = 0
        var y = step * 0.6f
        while (y < size.height - radius) {
            val offsetX = if (row % 2 == 1) step * 0.5f else 0f
            var x = step * 0.6f + offsetX
            while (x < size.width - radius) {
                drawCircle(
                    color = Color(0xFF120405),
                    radius = radius,
                    center = Offset(x, y)
                )
                x += step
            }
            y += step * 0.85f
            row++
        }
    }
}
