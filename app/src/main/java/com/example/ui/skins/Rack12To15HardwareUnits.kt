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
import com.example.model.GRAPHIC_EQ_14_LABELS
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.UiFontFamily
import kotlin.math.roundToInt

private val LcdIceGlow = Color(0xFF8BE2FF)
private val LcdBgDeep = Color(0xFF0A2444)
private val LcdBgLight = Color(0xFF1557A6)
private val SilverChassisTop = Color(0xFFC2C9D4)
private val SilverChassisMid = Color(0xFF8D95A2)
private val SilverChassisBottom = Color(0xFFB5BCC8)

internal fun Modifier.rackDoubleTapTag(
    tag: String,
    enabled: Boolean,
    onDoubleTap: (() -> Unit)?
): Modifier = if (enabled && onDoubleTap != null) {
    this.pointerInput(tag) {
        detectTapGestures(onDoubleTap = { onDoubleTap() })
    }
} else {
    this
}

/**
 * Row 1 (Image 1/3): PRO AUDIO DISTRIBUTOR (220V / 224V).
 */
@Composable
fun ProAudioDistributorUnit(
    tagKey: String,
    voltageText: String,
    isPoweredOn: Boolean,
    vuLevel: Float,
    vuPeak: Float,
    beatStep: Int,
    onTogglePower: () -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeBeat = beatStep % 6
    val signalOn = isPoweredOn && vuLevel > 0.03f
    val peakHot = isPoweredOn && vuPeak > 0.82f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 66.dp else 25.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 12.dp else 4.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(if (magnified) 86.dp else 36.dp)
                .height(if (magnified) 42.dp else 17.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0xFF040B18))
                .border(0.9.dp, Color(0xFF2D3C58), RoundedCornerShape(2.5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isPoweredOn) voltageText else "---",
                color = if (isPoweredOn) RackVoltBlue else Color(0xFF1D2C4A),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 22.sp else 9.5.sp,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leds = listOf(RackLedGreen, RackLedYellow, RackLedGreen, Color(0xFF2979FF), RackLedYellow, RackLedRed)
            leds.forEachIndexed { idx, col ->
                val lit = isPoweredOn && (idx == 0 || (signalOn && (idx == activeBeat || vuLevel > idx * 0.16f)) || (idx == 5 && peakHot))
                LedDot(color = col, isLit = lit, sizeDp = if (magnified) 7.5f else 3.2f)
            }
        }

        Text(
            text = "PRO AUDIO DISTRIBUTOR",
            color = RackSilverText.copy(alpha = 0.88f),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (magnified) 9.sp else 3.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )

        val pwrMod = if (magnified) Modifier.minimumInteractiveComponentSize() else Modifier.sizeIn(minWidth = 20.dp, minHeight = 20.dp)
        Box(
            modifier = pwrMod
                .clickable(onClick = onTogglePower)
                .testTag("${tagKey}_power"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(if (magnified) 28.dp else 13.dp)
                    .height(if (magnified) 32.dp else 15.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF0A0B0E))
                    .border(0.8.dp, Color(0xFF474C56), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPoweredOn) "I" else "O",
                    color = if (isPoweredOn) RackSilverText else RackMutedText,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 12.sp else 6.sp
                )
            }
        }
    }
}

/**
 * Row 2 (Image 1/3): MS MUSIC SOUND X-229 CROSSOVER.
 */
@Composable
fun MsX229CrossoverUnit(
    tagKey: String,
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
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 84.dp else 28.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 1.5.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier.width(if (magnified) 48.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MS", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 12.sp else 6.sp, maxLines = 1)
            Text("MUSIC SOUND", color = RackMutedText, fontFamily = MonoFontFamily, fontSize = if (magnified) 5.5.sp else 2.8.sp, maxLines = 1)
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until 6) {
                HardwareRotaryKnob(
                    value = knobValues.getOrElse(idx) { 0.5f },
                    onValueChange = { onKnobChange(idx, it) },
                    knobSize = if (magnified) 38.dp else 16.dp,
                    defaultValue = knobDefaults.getOrElse(idx) { 0.5f },
                    ringAccent = accent,
                    label = if (magnified) knobLabels.getOrElse(idx) { "" } else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey ${knobLabels.getOrElse(idx) { "Knob $idx" }}"
                )
                if (idx == 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 1.5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LedDot(RackLedGreen, isLit = isPoweredOn && vuLevel > 0.04f, sizeDp = if (magnified) 6f else 2.6f)
                        LedDot(RackLedYellow, isLit = isPoweredOn && vuLevel > 0.45f, sizeDp = if (magnified) 6f else 2.6f)
                        LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.86f, sizeDp = if (magnified) 6f else 2.6f)
                    }
                }
            }
        }

        val btnMod = if (magnified) Modifier.minimumInteractiveComponentSize() else Modifier.sizeIn(minWidth = 14.dp, minHeight = 18.dp)
        Box(
            modifier = btnMod
                .clickable(onClick = onToggleXover)
                .testTag("${tagKey}_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (magnified) 18.dp else 8.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (xoverActive) RackLedRed else Color(0xFF471817))
            )
        }

        Column(
            modifier = Modifier.width(if (magnified) 56.dp else 25.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("X-229", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 10.sp else 5.2.sp, maxLines = 1)
            Text("CROSSOVER", color = RackMutedText, fontFamily = MonoFontFamily, fontSize = if (magnified) 5.5.sp else 2.7.sp, maxLines = 1)
        }
    }
}

/**
 * Row 3 (Image 1/3): MS MUSIC SOUND PROTECH EQ-3 (14-Band Graphic EQ).
 */
@Composable
fun MsProtechEq3Unit(
    tagKey: String,
    bands: List<Float>,
    eqEnabled: Boolean,
    gainValue: Float,
    filterValue: Float,
    vuLevel: Float,
    accent: Color,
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
            .height(if (magnified) 152.dp else 46.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier.width(if (magnified) 56.dp else 25.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("MS", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 11.sp else 5.5.sp)
            val bypassMod = if (magnified) Modifier.minimumInteractiveComponentSize() else Modifier.height(10.dp)
            Row(
                modifier = bypassMod.fillMaxWidth().clickable(onClick = onToggleEq).testTag("${tagKey}_bypass"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedDot(RackLedGreen, isLit = eqEnabled, sizeDp = if (magnified) 6f else 2.8f)
                LedDot(RackLedRed, isLit = !eqEnabled || vuLevel > 0.85f, sizeDp = if (magnified) 6f else 2.8f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                HardwareRotaryKnob(
                    value = gainValue,
                    onValueChange = onGainChange,
                    knobSize = if (magnified) 24.dp else 11.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Gain"
                )
                HardwareRotaryKnob(
                    value = filterValue,
                    onValueChange = onFilterChange,
                    knobSize = if (magnified) 24.dp else 11.dp,
                    defaultValue = 0.5f,
                    ringAccent = accent,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Filter"
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(RackRecessedDark)
                .border(0.6.dp, Color(0xFF282C34), RoundedCornerShape(2.dp))
                .padding(horizontal = if (magnified) 4.dp else 1.5.dp, vertical = 2.dp)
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
                        accessibilityLabel = "$tagKey EQ Band $i",
                        onValueChange = { onBandChange(i, it) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            if (magnified) {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 0 until 14) {
                        Text(
                            text = GRAPHIC_EQ_14_LABELS.getOrElse(i) { "" }.replace("Hz", "").replace("k", "K"),
                            color = RackMutedText,
                            fontFamily = MonoFontFamily,
                            fontSize = 5.8.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.width(if (magnified) 54.dp else 24.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("PROTECH", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 8.5.sp else 4.2.sp, maxLines = 1)
            Text("EQ-3", color = if (eqEnabled) RackLedGreen else RackLedRed, fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = if (magnified) 9.sp else 4.6.sp, maxLines = 1)
        }
    }
}

/**
 * Image 1 Left Column: NPE Red-Label Series (`NPE XL-1200`, `NPE 2200`, `NPE 4000`, `AP-10000`).
 */
@Composable
fun NpeRedLabelAmpUnit(
    tagKey: String,
    leftLabel: String,
    isLeftLabelRed: Boolean,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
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
            .height(if (magnified) 118.dp else 44.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.8.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        Box(modifier = Modifier.weight(0.30f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            SlottedCoolingVents(rows = 5, modifier = Modifier.fillMaxSize())
            Text(
                text = leftLabel,
                color = if (isLeftLabelRed) Color(0xFFFF4038) else RackSilverText,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (magnified) 10.sp else 5.0.sp,
                maxLines = 1,
                modifier = Modifier
                    .background(Color(0xCC121418), RoundedCornerShape(2.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }

        Column(
            modifier = Modifier.weight(0.40f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("NPE", color = RackNpeRed, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 14.sp else 7.sp)
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 48.dp else 19.dp,
                    ringAccent = accent,
                    label = if (magnified) "CH A" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH A"
                )
                HardwareDualLedVuMeter(
                    levelL = vuLevel,
                    levelR = (vuLevel * 0.94f).coerceIn(0f, 1f),
                    peakL = vuPeak,
                    peakR = vuPeak,
                    isPoweredOn = isPoweredOn,
                    segments = 9,
                    magnified = magnified,
                    modifier = Modifier.width(if (magnified) 28.dp else 13.dp).fillMaxHeight()
                )
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 48.dp else 19.dp,
                    ringAccent = accent,
                    label = if (magnified) "CH B" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH B"
                )
            }
        }

        Row(
            modifier = Modifier.weight(0.30f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SlottedCoolingVents(rows = 5, modifier = Modifier.weight(1f).fillMaxHeight())
            IlluminatedRedRockerSwitch(
                isOn = isPoweredOn,
                onToggle = onTogglePower,
                magnified = magnified,
                accessibilityLabel = "$tagKey Power",
                testTag = "${tagKey}_power"
            )
        }

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Image 1 Right Column: Digital Glowing Blue LCD Amps (`CA20`, `Comson CxD-12000`, `AP-900`, `T-12000`).
 */
@Composable
fun DigitalBlueLcdAmpUnit(
    tagKey: String,
    modelTitle: String,
    subtitle: String?,
    baseWattA: Int,
    baseWattB: Int,
    useHoneycombVents: Boolean,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
    onChAChange: (Float) -> Unit,
    onChBChange: (Float) -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val liveA = if (isPoweredOn) ((baseWattA * (0.4f + chAValue * 0.6f)) + vuLevel * 180f).roundToInt() else 0
    val liveB = if (isPoweredOn) ((baseWattB * (0.4f + chBValue * 0.6f)) + vuPeak * 160f).roundToInt() else 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 128.dp else 44.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.8.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        if (useHoneycombVents) {
            PerforatedHoneycombGrille(dotSpacingDp = if (magnified) 5f else 3.5f, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))
        } else {
            SlottedCoolingVents(rows = 5, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))
        }

        Column(
            modifier = Modifier.weight(0.52f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(modelTitle, color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 12.sp else 5.8.sp, maxLines = 1)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = RackMutedText, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 8.sp else 4.sp, maxLines = 1)
                }
            }

            // Bright Glowing Blue LCD Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (magnified) 32.dp else 13.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isPoweredOn) Brush.horizontalGradient(listOf(LcdBgDeep, LcdBgLight, LcdBgDeep))
                        else Brush.horizontalGradient(listOf(Color(0xFF0A101A), Color(0xFF0F1824)))
                    )
                    .border(0.6.dp, if (isPoweredOn) Color(0xFF5FA8FF) else Color(0xFF283446), RoundedCornerShape(2.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPoweredOn) "$liveA   $liveB" else "STANDBY",
                    color = if (isPoweredOn) LcdIceGlow else Color(0xFF395070),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (magnified) 13.sp else 6.0.sp,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 40.dp else 15.dp,
                    ringAccent = LcdIceGlow,
                    label = if (magnified) "CH A" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Channel A"
                )
                Column(verticalArrangement = Arrangement.spacedBy(if (magnified) 3.dp else 1.dp)) {
                    LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.86f, sizeDp = if (magnified) 5.5f else 2.4f)
                    LedDot(RackLedGreen, isLit = isPoweredOn && vuLevel > 0.04f, sizeDp = if (magnified) 5.5f else 2.4f)
                }
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 40.dp else 15.dp,
                    ringAccent = accent,
                    label = if (magnified) "CH B" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Channel B"
                )
            }
        }

        if (useHoneycombVents) {
            PerforatedHoneycombGrille(dotSpacingDp = if (magnified) 5f else 3.5f, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))
        } else {
            SlottedCoolingVents(rows = 5, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))
        }

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Image 1 Left Row 8: SOUNDSTANDARD CA20 with center power switch.
 */
@Composable
fun CenterSwitchCa20Unit(
    tagKey: String,
    modelTitle: String,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    accent: Color,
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
            .height(if (magnified) 128.dp else 48.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.8.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
        PerforatedHoneycombGrille(dotSpacingDp = if (magnified) 5f else 3.6f, modifier = Modifier.weight(0.25f).fillMaxHeight().padding(vertical = 2.dp))

        Column(
            modifier = Modifier.weight(0.50f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SOUNDSTANDARD", color = RackSilverText.copy(alpha = 0.85f), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 8.sp else 3.8.sp, maxLines = 1)
                Text(modelTitle, color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 18.sp else 8.5.sp, maxLines = 1)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 44.dp else 18.dp,
                    ringAccent = accent,
                    label = if (magnified) "CH A" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH A"
                )
                PilotLampRockerSwitch(
                    isOn = isPoweredOn,
                    pilotColor = RackLedGreen,
                    onToggle = onTogglePower,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Power",
                    testTag = "${tagKey}_power"
                )
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 44.dp else 18.dp,
                    ringAccent = accent,
                    label = if (magnified) "CH B" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH B"
                )
            }
        }

        PerforatedHoneycombGrille(dotSpacingDp = if (magnified) 5f else 3.6f, modifier = Modifier.weight(0.25f).fillMaxHeight().padding(vertical = 2.dp))
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Image 1 Bottom Units: HA-6600 SUBWOOFER DRIVE / COMSON DNA-20K / AT-10000 PRO.
 */
@Composable
fun SubwooferDriveMeterAmpUnit(
    tagKey: String,
    brandTitle: String,
    subtitle: String?,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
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
            .height(if (magnified) 164.dp else 62.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF21242B), Color(0xFF131519))))
            .border(0.8.dp, RackFaceplateBorder)
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.5.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
        SlottedCoolingVents(rows = 5, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))

        Column(
            modifier = Modifier.weight(0.52f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(brandTitle, color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 14.sp else 6.5.sp, maxLines = 1)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = RackMutedText, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 8.5.sp else 4.0.sp, maxLines = 1)
                }
            }

            HardwareDualLedVuMeter(
                levelL = vuLevel,
                levelR = (vuLevel * 0.96f).coerceIn(0f, 1f),
                peakL = vuPeak,
                peakR = vuPeak,
                isPoweredOn = isPoweredOn,
                segments = 11,
                showDbLabels = magnified,
                magnified = magnified,
                modifier = Modifier.width(if (magnified) 76.dp else 32.dp).weight(1f).padding(vertical = 1.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 46.dp else 18.dp,
                    defaultValue = 0.85f,
                    ringAccent = accent,
                    label = if (magnified) "CH A" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH A"
                )
                PilotLampRockerSwitch(
                    isOn = isPoweredOn,
                    pilotColor = Color(0xFFFF6D00),
                    onToggle = onTogglePower,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Power",
                    testTag = "${tagKey}_power"
                )
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 46.dp else 18.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    label = if (magnified) "CH B" else null,
                    labelFontSp = 7.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey CH B"
                )
            }
        }

        SlottedCoolingVents(rows = 5, modifier = Modifier.weight(0.24f).fillMaxHeight().padding(vertical = 2.dp))
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
    }
}

/**
 * Image 5 Rows 1-3: Full-width NA Stereo Crossovers (NA X-L229, NA X-M229, NA X-H229).
 * Left side controls Deck A, Right side controls Deck B.
 */
@Composable
fun NaCrossover13Unit(
    tagKey: String,
    modelBadge: String,
    badgeColor: Color,
    isPoweredOn: Boolean,
    leftKnobs: List<Float>,
    rightKnobs: List<Float>,
    leftLabels: List<String>,
    rightLabels: List<String>,
    vuLeft: Float,
    vuRight: Float,
    peakLeft: Float,
    peakRight: Float,
    onLeftKnobChange: (Int, Float) -> Unit,
    onRightKnobChange: (Int, Float) -> Unit,
    onTogglePower: () -> Unit,
    accentA: Color,
    accentB: Color,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 92.dp else 44.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF21242B), Color(0xFF101216))))
            .border(0.8.dp, Color(0xFF3E444F))
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 4.dp, vertical = if (magnified) 6.dp else 3.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 3.dp)
    ) {
        IlluminatedRedRockerSwitch(
            isOn = isPoweredOn,
            onToggle = onTogglePower,
            magnified = magnified,
            accessibilityLabel = "$tagKey Power",
            testTag = "${tagKey}_power"
        )

        // Left Channel Knobs (Deck A)
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 0 until 4) {
                HardwareRotaryKnob(
                    value = leftKnobs.getOrElse(i) { 0.5f },
                    onValueChange = { onLeftKnobChange(i, it) },
                    knobSize = if (magnified) 36.dp else 20.dp,
                    ringAccent = accentA,
                    label = if (magnified) leftLabels.getOrElse(i) { "" } else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Left ${leftLabels.getOrElse(i) { "" }}"
                )
            }
        }

        // Left Dual Vertical Meter
        HardwareDualLedVuMeter(
            levelL = vuLeft,
            levelR = (vuLeft * 0.94f).coerceIn(0f, 1f),
            peakL = peakLeft,
            peakR = peakLeft,
            isPoweredOn = isPoweredOn,
            segments = 8,
            magnified = magnified,
            modifier = Modifier.width(if (magnified) 22.dp else 12.dp).fillMaxHeight()
        )

        // Center NA Badge
        Column(
            modifier = Modifier
                .width(if (magnified) 76.dp else 48.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0xFF15181E))
                .border(0.8.dp, Color(0xFF535966), RoundedCornerShape(2.5.dp))
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("NA", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 13.sp else 8.sp)
            Text(modelBadge, color = badgeColor, fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = if (magnified) 9.sp else 5.5.sp, maxLines = 1)
            Text("CROSSOVER", color = RackMutedText, fontFamily = MonoFontFamily, fontSize = if (magnified) 5.5.sp else 3.5.sp, maxLines = 1)
        }

        // Right Dual Vertical Meter
        HardwareDualLedVuMeter(
            levelL = vuRight,
            levelR = (vuRight * 0.94f).coerceIn(0f, 1f),
            peakL = peakRight,
            peakR = peakRight,
            isPoweredOn = isPoweredOn,
            segments = 8,
            magnified = magnified,
            modifier = Modifier.width(if (magnified) 22.dp else 12.dp).fillMaxHeight()
        )

        // Right Channel Knobs (Deck B)
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 0 until 4) {
                HardwareRotaryKnob(
                    value = rightKnobs.getOrElse(i) { 0.5f },
                    onValueChange = { onRightKnobChange(i, it) },
                    knobSize = if (magnified) 36.dp else 20.dp,
                    ringAccent = accentB,
                    label = if (magnified) rightLabels.getOrElse(i) { "" } else null,
                    labelFontSp = 6.5f,
                    magnified = magnified,
                    accessibilityLabel = "$tagKey Right ${rightLabels.getOrElse(i) { "" }}"
                )
            }
        }
    }
}

/**
 * Image 5 Row 4: NA PROFESSIONAL CONTROL AMPLIFIER (MODEL : NA 2029)
 * Multi-color EQ knobs on Left & Right, 4 center vertical LED meters, and bright Red/Yellow/Blue/White faders!
 */
@Composable
fun Na2029ControlAmpUnit(
    tagKey: String,
    isPoweredOn: Boolean,
    leftKnobs: List<Float>,
    rightKnobs: List<Float>,
    centerFaders: List<Float>,
    vuLeft: Float,
    vuRight: Float,
    peakLeft: Float,
    peakRight: Float,
    onLeftKnobChange: (Int, Float) -> Unit,
    onRightKnobChange: (Int, Float) -> Unit,
    onCenterFaderChange: (Int, Float) -> Unit,
    onTogglePower: () -> Unit,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val leftColors = listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF43A047), Color(0xFF1E88E5))
    val rightColors = listOf(Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFF29B6F6), Color(0xFF66BB6A))
    val faderColors = listOf(
        Color(0xFFE53935), Color(0xFFE53935),
        Color(0xFFFFD600), Color(0xFFFFD600),
        Color(0xFF2979FF), Color(0xFF2979FF),
        Color(0xFFECEFF1)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 256.dp else 188.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF1D2027), Color(0xFF0E1014))))
            .border(1.dp, Color(0xFF404652))
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 10.dp else 6.dp, vertical = if (magnified) 8.dp else 5.dp)
            .testTag(tagKey),
        verticalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 4.dp)
    ) {
        // Header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("NA", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 13.sp else 9.sp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PROFESSIONAL CONTROL AMPLIFIER", color = RackSilverText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 9.sp else 6.5.sp)
                Text("MODEL : NA 2029", color = Color(0xFFFFCA28), fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = if (magnified) 8.5.sp else 6.sp)
            }
            IlluminatedRedRockerSwitch(
                isOn = isPoweredOn,
                onToggle = onTogglePower,
                magnified = magnified,
                accessibilityLabel = "$tagKey Power",
                testTag = "${tagKey}_power"
            )
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 5.dp)
        ) {
            // Left Vertical Meter + 2x2 Color Knobs
            Column(
                modifier = Modifier.weight(0.28f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HardwareDualLedVuMeter(
                    levelL = vuLeft,
                    levelR = vuRight,
                    peakL = peakLeft,
                    peakR = peakRight,
                    isPoweredOn = isPoweredOn,
                    segments = 12,
                    magnified = magnified,
                    modifier = Modifier.width(if (magnified) 28.dp else 18.dp).weight(1f)
                )
                Spacer(Modifier.height(3.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    HardwareRotaryKnob(value = leftKnobs.getOrElse(0) { 0.5f }, onValueChange = { onLeftKnobChange(0, it) }, knobSize = if (magnified) 30.dp else 20.dp, ringAccent = leftColors[0], magnified = magnified, accessibilityLabel = "$tagKey L1")
                    HardwareRotaryKnob(value = leftKnobs.getOrElse(1) { 0.5f }, onValueChange = { onLeftKnobChange(1, it) }, knobSize = if (magnified) 30.dp else 20.dp, ringAccent = leftColors[1], magnified = magnified, accessibilityLabel = "$tagKey L2")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    HardwareRotaryKnob(value = leftKnobs.getOrElse(2) { 0.5f }, onValueChange = { onLeftKnobChange(2, it) }, knobSize = if (magnified) 30.dp else 20.dp, ringAccent = leftColors[2], magnified = magnified, accessibilityLabel = "$tagKey L3")
                    HardwareRotaryKnob(value = leftKnobs.getOrElse(3) { 0.5f }, onValueChange = { onLeftKnobChange(3, it) }, knobSize = if (magnified) 30.dp else 20.dp, ringAccent = leftColors[3], magnified = magnified, accessibilityLabel = "$tagKey L4")
                }
            }

            // Center 4 Vertical LED Meters + Colorful Red/Yellow/Blue/White Fader Bank
            Column(
                modifier = Modifier.weight(0.44f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(RackRecessedDark)
                        .border(0.6.dp, Color(0xFF343A46), RoundedCornerShape(3.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HardwareDualLedVuMeter(vuLeft, (vuLeft * 0.9f).coerceIn(0f, 1f), peakLeft, peakLeft, isPoweredOn, segments = 10, magnified = magnified, modifier = Modifier.width(if (magnified) 24.dp else 15.dp).fillMaxHeight())
                    HardwareDualLedVuMeter(vuRight, (vuRight * 0.92f).coerceIn(0f, 1f), peakRight, peakRight, isPoweredOn, segments = 10, magnified = magnified, modifier = Modifier.width(if (magnified) 24.dp else 15.dp).fillMaxHeight())
                }

                Row(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF0A0C10))
                        .border(0.6.dp, Color(0xFF343A46), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (i in 0 until 7) {
                        HardwareVerticalEqSlider(
                            value = centerFaders.getOrElse(i) { 0.5f },
                            enabled = isPoweredOn,
                            accent = faderColors[i],
                            magnified = magnified,
                            accessibilityLabel = "$tagKey Fader $i",
                            onValueChange = { onCenterFaderChange(i, it) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            // Right 2x2 Multi-Color Knobs
            Column(
                modifier = Modifier.weight(0.28f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    HardwareRotaryKnob(value = rightKnobs.getOrElse(0) { 0.5f }, onValueChange = { onRightKnobChange(0, it) }, knobSize = if (magnified) 32.dp else 21.dp, ringAccent = rightColors[0], magnified = magnified, accessibilityLabel = "$tagKey R1")
                    HardwareRotaryKnob(value = rightKnobs.getOrElse(1) { 0.5f }, onValueChange = { onRightKnobChange(1, it) }, knobSize = if (magnified) 32.dp else 21.dp, ringAccent = rightColors[1], magnified = magnified, accessibilityLabel = "$tagKey R2")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    HardwareRotaryKnob(value = rightKnobs.getOrElse(2) { 0.5f }, onValueChange = { onRightKnobChange(2, it) }, knobSize = if (magnified) 32.dp else 21.dp, ringAccent = rightColors[2], magnified = magnified, accessibilityLabel = "$tagKey R3")
                    HardwareRotaryKnob(value = rightKnobs.getOrElse(3) { 0.5f }, onValueChange = { onRightKnobChange(3, it) }, knobSize = if (magnified) 32.dp else 21.dp, ringAccent = rightColors[3], magnified = magnified, accessibilityLabel = "$tagKey R4")
                }
                Text("MIC / LINE", color = RackMutedText, fontFamily = MonoFontFamily, fontSize = if (magnified) 7.sp else 5.sp)
            }
        }
    }
}

/**
 * Image 5 Bottom Unit: Comson Silver Faceplate DNA-20K Power Amplifier.
 */
@Composable
fun ComsonSilverDna20kUnit(
    tagKey: String,
    isPoweredOn: Boolean,
    chAVolume: Float,
    chBGain: Float,
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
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
            .height(if (magnified) 206.dp else 148.dp)
            .background(Brush.verticalGradient(listOf(SilverChassisTop, SilverChassisMid, SilverChassisBottom)))
            .border(1.5.dp, Color(0xFF424854))
            .rackDoubleTapTag(tagKey, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 5.dp, vertical = if (magnified) 8.dp else 5.dp)
            .testTag(tagKey),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 20.dp else 14.dp))

        // Left Power Section
        Column(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF14171D))
                .border(0.8.dp, Color(0xFF3E4552), RoundedCornerShape(3.dp))
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                text = "HIGH CURRENT\nDUAL BRIDGE",
                color = RackSilverText.copy(alpha = 0.85f),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (magnified) 7.5.sp else 5.sp,
                lineHeight = if (magnified) 8.5.sp else 6.sp,
                textAlign = TextAlign.Center
            )
            PilotLampRockerSwitch(
                isOn = isPoweredOn,
                pilotColor = RackLedGreen,
                onToggle = onTogglePower,
                magnified = magnified,
                accessibilityLabel = "$tagKey Power",
                testTag = "${tagKey}_power"
            )
            Text("POWER", color = RackMutedText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = if (magnified) 8.sp else 5.5.sp)
        }

        // Center Comson Logo + Perforated Dual Meter Window + DNA-20K Gold Badge
        Column(
            modifier = Modifier.weight(0.52f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF171A20))
                    .border(0.8.dp, Color(0xFF454C59), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("Comson", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 14.sp else 10.sp)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0A0C10))
                    .border(1.dp, Color(0xFF3E4450), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                PerforatedHoneycombGrille(dotSpacingDp = if (magnified) 5.5f else 4.2f, modifier = Modifier.fillMaxSize())
                HardwareDualLedVuMeter(
                    levelL = vuLevel,
                    levelR = (vuLevel * 0.95f).coerceIn(0f, 1f),
                    peakL = vuPeak,
                    peakR = vuPeak,
                    isPoweredOn = isPoweredOn,
                    segments = 14,
                    showDbLabels = true,
                    magnified = magnified,
                    modifier = Modifier.width(if (magnified) 92.dp else 64.dp).fillMaxHeight().padding(vertical = 4.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF2B2418))
                    .border(0.8.dp, Color(0xFF9C8454), RoundedCornerShape(3.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("DNA-20K", color = Color(0xFFE7D29A), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = if (magnified) 13.sp else 9.sp)
            }
        }

        // Right Dual Channel Level Knobs
        Column(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF14171D))
                .border(0.8.dp, Color(0xFF3E4552), RoundedCornerShape(3.dp))
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            HardwareRotaryKnob(
                value = chBGain,
                onValueChange = onChBGainChange,
                knobSize = if (magnified) 48.dp else 32.dp,
                defaultValue = 0.7f,
                ringAccent = accent,
                label = "CH.B",
                labelFontSp = if (magnified) 8.5f else 6f,
                magnified = magnified,
                accessibilityLabel = "$tagKey Level CH B"
            )
            HardwareRotaryKnob(
                value = chAVolume,
                onValueChange = onChAVolumeChange,
                knobSize = if (magnified) 48.dp else 32.dp,
                defaultValue = 0.85f,
                ringAccent = accent,
                label = "CH.A",
                labelFontSp = if (magnified) 8.5f else 6f,
                magnified = magnified,
                accessibilityLabel = "$tagKey Level CH A"
            )
        }

        RackHandle(Modifier.width(if (magnified) 20.dp else 14.dp))
    }
}
