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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.GRAPHIC_EQ_14_LABELS
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.UiFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal val RackChassisBlack = Color(0xFF0E1013)
internal val RackFaceplateTop = Color(0xFF262A30)
internal val RackFaceplateBottom = Color(0xFF131519)
internal val RackFaceplateBorder = Color(0xFF393E47)
internal val RackRecessedDark = Color(0xFF07090C)
internal val RackVoltBlue = Color(0xFF2C89FF)
internal val RackCaElectricBlue = Color(0xFF1E5BFF)
internal val RackNpeRed = Color(0xFFE52421)
internal val RackLedGreen = Color(0xFF29E653)
internal val RackLedYellow = Color(0xFFFFCA28)
internal val RackLedRed = Color(0xFFFF2D2D)
internal val RackLedOff = Color(0xFF1D2127)
internal val RackSilverText = Color(0xFFDEE4ED)
internal val RackMutedText = Color(0xFF939AA8)

/**
 * Identifies each individual rack machine in the flightcase so double-tapping any machine
 * opens its dedicated magnified Solo View with live controls.
 */
enum class RackUnitId(
    val deckId: DeckId,
    val title: String,
    val subtitle: String
) {
    SEQ_A(DeckId.A, "Power Sequencer · 220V", "Channel A Power & Voltage Monitor"),
    SEQ_B(DeckId.B, "Power Sequencer · 222V", "Channel B Power & Voltage Monitor"),
    GRAPHIC_EQ_A(DeckId.A, "14-Band Graphic EQ", "Channel A · 25Hz – 16kHz Equalizer"),
    GRAPHIC_EQ_B(DeckId.B, "14-Band Graphic EQ", "Channel B · 25Hz – 16kHz Equalizer"),
    X442_A(DeckId.A, "X-442 Stereo Crossover", "Channel A · Cut / Low / Mid / High / Gain / Filter"),
    X442_B(DeckId.B, "X-442 Stereo Crossover", "Channel B · Cut / Low / Mid / High / Gain / Filter"),
    X1250_A(DeckId.A, "X-1250 Sub & Sweep Processor", "Channel A · Sub / Mid-High / Sweep / Hi-Cut / FX"),
    X1000_B(DeckId.B, "X-1250 / X-1000 Processor", "Channel B · Sub / Mid-High / Sweep / Hi-Cut / FX"),
    NPE_XL1200_A(DeckId.A, "NPE XL-1200", "Channel A · High / Mid-High Power Stage"),
    NPE_XL1200_B(DeckId.B, "NPE XL-1200", "Channel B · High / Mid-High Power Stage"),
    NPE_2200_A(DeckId.A, "NPE 2200", "Channel A · Midrange / FX Rate Power Stage"),
    NPE_2200_B(DeckId.B, "NPE 2200", "Channel B · Midrange / FX Rate Power Stage"),
    NPE_4000_A(DeckId.A, "NPE 4000", "Channel A · Low / Sub-Bass Power Stage"),
    NPE_4000_B(DeckId.B, "NPE 4000", "Channel B · Low / Sub-Bass Power Stage"),
    NPE_E5000_A(DeckId.A, "NPE E-5000", "Channel A · Sub-Bass / FX Depth Power Stage"),
    NPE_AP10000_B(DeckId.B, "NPE AP-10000", "Channel B · Sub-Bass / FX Depth Power Stage"),
    NPE_MESH_A(DeckId.A, "NPE Output Stage", "Channel A · Master Volume & Input Trim"),
    NPE_MESH_B(DeckId.B, "NPE Output Stage", "Channel B · Master Volume & Input Trim"),
    CA20_A(DeckId.A, "CA20 Class H Professional", "Channel A · Sub-Bass Drive & Low EQ"),
    CA50_B(DeckId.B, "CA50 Class H Professional", "Channel B · Sub-Bass Drive & Low EQ"),
    COMSON_DNA20K_A(DeckId.A, "COMSON DNA-20K", "Channel A · Touring Main Amplifier"),
    AT10000_PRO_B(DeckId.B, "AT-10000 PRO", "Channel B · Touring Main Amplifier")
}

/**
 * Attaches double-tap unit zoom detection to a rack module faceplate without blocking
 * drags or taps on child knobs, faders, and switches.
 */
internal fun Modifier.rackUnitDoubleTap(
    unitId: RackUnitId,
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
 * Authentic pro-audio black rotary knob with crisp white scale dots, knurled bezel,
 * and pointer bar. Supports vertical drag (consuming drag so parent scroll/zoom never fights)
 * and double-tap reset to default.
 */
@Composable
fun HardwareRotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    knobSize: Dp,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    defaultValue: Float = 0.5f,
    ringAccent: Color = Color.White,
    label: String? = null,
    labelFontSp: Float = 5.2f,
    magnified: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestDefault by rememberUpdatedState(defaultValue)
    var dragAccum by remember { mutableFloatStateOf(value) }
    var lastTapUpUptime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableFloatStateOf(Float.NaN) }
    var lastTapPosY by remember { mutableFloatStateOf(Float.NaN) }
    val clamped = value.coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(knobSize)
                .semantics { contentDescription = accessibilityLabel }
                .pointerInput(magnified) {
                    val slop = (viewConfiguration.touchSlop * 0.45f).coerceAtLeast(3f)
                    val doubleTapWindow = viewConfiguration.doubleTapTimeoutMillis
                    val doubleTapSlop = (viewConfiguration.touchSlop * 4f).coerceAtLeast(36f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (magnified) down.consume()
                        dragAccum = latestValue
                        val downPos = down.position
                        var lastY = downPos.y
                        var isDragging = false
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } > 1) {
                                isDragging = true
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!isDragging && magnified) {
                                    val now = change.uptimeMillis
                                    val sameSpot = !lastTapPos.isNaN() &&
                                        Offset(change.position.x - lastTapPos, change.position.y - lastTapPosY)
                                            .getDistance() <= doubleTapSlop
                                    if (sameSpot && (now - lastTapUpUptime) in 1..doubleTapWindow) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestOnChange(latestDefault)
                                        lastTapUpUptime = 0L
                                    } else {
                                        lastTapUpUptime = now
                                        lastTapPos = change.position.x
                                        lastTapPosY = change.position.y
                                    }
                                }
                                break
                            }
                            if (!isDragging && (change.position - downPos).getDistance() > slop) {
                                isDragging = true
                            }
                            if (isDragging) {
                                val dy = change.position.y - lastY
                                lastY = change.position.y
                                change.consume()
                                val prev = dragAccum
                                val next = (prev - dy / 130f).coerceIn(0f, 1f)
                                if ((prev < latestDefault && next >= latestDefault) ||
                                    (prev > latestDefault && next <= latestDefault)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                dragAccum = next
                                latestOnChange(next)
                            }
                        }
                    }
                }
        ) {
            val side = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val tickRadius = side * 0.455f

            val dotCount = 11
            for (i in 0 until dotCount) {
                val frac = i.toFloat() / (dotCount - 1)
                val deg = 135f + frac * 270f
                val rad = (deg * PI / 180.0).toFloat()
                val pt = Offset(center.x + cos(rad) * tickRadius, center.y + sin(rad) * tickRadius)
                val activeDot = frac <= clamped + 0.02f
                drawCircle(
                    color = if (activeDot) ringAccent.copy(alpha = 0.92f) else Color(0xFF69707D),
                    radius = if (i == 0 || i == 5 || i == 10) (side * 0.038f).coerceAtLeast(1.2f) else (side * 0.025f).coerceAtLeast(0.9f),
                    center = pt
                )
            }

            val bodyRadius = side * 0.365f
            drawCircle(
                color = Color.Black.copy(alpha = 0.85f),
                radius = bodyRadius + 1.2f,
                center = center.copy(y = center.y + 1.2f)
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF4B5059), Color(0xFF14161A)),
                    startY = center.y - bodyRadius,
                    endY = center.y + bodyRadius
                ),
                radius = bodyRadius,
                center = center
            )

            val capRadius = bodyRadius * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF35383F), Color(0xFF101215)),
                    center = Offset(center.x - capRadius * 0.25f, center.y - capRadius * 0.25f),
                    radius = capRadius * 1.4f
                ),
                radius = capRadius,
                center = center
            )

            val angleDeg = 135f + clamped * 270f
            val angleRad = (angleDeg * PI / 180.0).toFloat()
            val innerR = capRadius * 0.16f
            val outerR = bodyRadius * 0.96f
            drawLine(
                color = if (abs(clamped - defaultValue) > 0.04f) ringAccent else Color(0xFFF4F6FA),
                start = Offset(center.x + cos(angleRad) * innerR, center.y + sin(angleRad) * innerR),
                end = Offset(center.x + cos(angleRad) * outerR, center.y + sin(angleRad) * outerR),
                strokeWidth = (side * 0.078f).coerceIn(1.5f, 3.2f),
                cap = StrokeCap.Round
            )
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = RackSilverText,
                fontFamily = UiFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = labelFontSp.sp,
                lineHeight = (labelFontSp + 1.5f).sp,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
fun RackHandle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxHeight()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val plateH = (h * 0.15f).coerceIn(4f, 12f)
        drawRoundRect(
            color = Color(0xFF0A0B0D),
            topLeft = Offset(w * 0.12f, 2f),
            size = Size(w * 0.76f, plateH),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = Color(0xFF0A0B0D),
            topLeft = Offset(w * 0.12f, h - plateH - 2f),
            size = Size(w * 0.76f, plateH),
            cornerRadius = CornerRadius(2f, 2f)
        )
        val barPath = Path().apply {
            moveTo(cx, plateH)
            cubicTo(cx - w * 0.28f, h * 0.28f, cx - w * 0.28f, h * 0.72f, cx, h - plateH)
        }
        drawPath(
            path = barPath,
            color = Color.Black.copy(alpha = 0.75f),
            style = Stroke(width = (w * 0.44f).coerceIn(3f, 8f), cap = StrokeCap.Round)
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF1A1D22), Color(0xFF5D636E), Color(0xFF16181C)),
                startX = cx - w * 0.26f,
                endX = cx + w * 0.26f
            ),
            start = Offset(cx, plateH + 1f),
            end = Offset(cx, h - plateH - 1f),
            strokeWidth = (w * 0.36f).coerceIn(2.6f, 6.5f),
            cap = StrokeCap.Round
        )
        val boltRadius = (w * 0.14f).coerceIn(1.2f, 3.0f)
        drawCircle(Color(0xFFBCC3CF), radius = boltRadius, center = Offset(cx, plateH * 0.55f + 1.5f))
        drawCircle(Color(0xFFBCC3CF), radius = boltRadius, center = Offset(cx, h - plateH * 0.55f - 1.5f))
    }
}

@Composable
fun SlottedCoolingVents(
    rows: Int = 5,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF101215))
            .border(0.6.dp, Color(0xFF2D3139), RoundedCornerShape(2.dp))
    ) {
        val padX = size.width * 0.06f
        val padY = size.height * 0.14f
        val usableH = (size.height - padY * 2f).coerceAtLeast(4f)
        val slotH = (usableH / rows) * 0.52f
        val step = usableH / rows
        for (r in 0 until rows) {
            val y = padY + r * step + (step - slotH) * 0.5f
            drawRoundRect(
                color = Color(0xFF030405),
                topLeft = Offset(padX, y),
                size = Size((size.width - padX * 2f).coerceAtLeast(2f), slotH.coerceAtLeast(1.4f)),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }
    }
}

@Composable
fun PerforatedHoneycombGrille(
    modifier: Modifier = Modifier,
    dotSpacingDp: Float = 3.8f
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF14171B))
            .border(0.6.dp, Color(0xFF2D3139), RoundedCornerShape(2.dp))
    ) {
        val step = dotSpacingDp.dp.toPx().coerceAtLeast(3.2f)
        val radius = (step * 0.30f).coerceAtLeast(1.0f)
        var row = 0
        var y = step * 0.6f
        while (y < size.height - radius) {
            val offsetX = if (row % 2 == 1) step * 0.5f else 0f
            var x = step * 0.6f + offsetX
            while (x < size.width - radius) {
                drawCircle(
                    color = Color(0xFF040507),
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

@Composable
fun IlluminatedRedRockerSwitch(
    isOn: Boolean,
    onToggle: () -> Unit,
    accessibilityLabel: String,
    testTag: String,
    magnified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visW = if (magnified) 26.dp else 14.dp
    val visH = if (magnified) 34.dp else 19.dp
    val touchModifier = if (magnified) {
        Modifier.minimumInteractiveComponentSize()
    } else {
        Modifier.sizeIn(minWidth = 22.dp, minHeight = 24.dp)
    }
    Box(
        modifier = modifier
            .then(touchModifier)
            .clickable(onClick = onToggle)
            .testTag(testTag)
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(visW)
                .height(visH)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0xFF08090B))
                .border(0.8.dp, Color(0xFF424752), RoundedCornerShape(2.5.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(
                        if (isOn) {
                            Brush.verticalGradient(
                                listOf(Color(0xFFFF4A3D), Color(0xFFC9120B), Color(0xFFFF6E48))
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF441817), Color(0xFF280D0C)))
                        }
                    )
                    .border(
                        width = 0.7.dp,
                        color = if (isOn) Color(0xFFFF9880) else Color(0xFF532422),
                        shape = RoundedCornerShape(1.5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isOn) "I" else "O",
                    color = if (isOn) Color(0xFFFFF0EE) else Color(0xFF8C5552),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (magnified) 11.sp else 6.5.sp
                )
            }
        }
    }
}

@Composable
fun PilotLampRockerSwitch(
    isOn: Boolean,
    pilotColor: Color,
    onToggle: () -> Unit,
    accessibilityLabel: String,
    testTag: String,
    magnified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visW = if (magnified) 24.dp else 13.dp
    val visH = if (magnified) 30.dp else 16.dp
    val touchModifier = if (magnified) {
        Modifier.minimumInteractiveComponentSize()
    } else {
        Modifier.sizeIn(minWidth = 22.dp, minHeight = 26.dp)
    }
    Column(
        modifier = modifier
            .then(touchModifier)
            .clickable(onClick = onToggle)
            .testTag(testTag)
            .semantics { contentDescription = accessibilityLabel },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.5.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .size(if (magnified) 10.dp else 5.5.dp)
                .clip(CircleShape)
                .background(if (isOn) pilotColor else RackLedOff)
                .border(0.6.dp, Color(0xFF3E424A), CircleShape)
        )
        Box(
            modifier = Modifier
                .width(visW)
                .height(visH)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF0A0B0E))
                .border(0.8.dp, Color(0xFF424752), RoundedCornerShape(2.dp))
                .padding(1.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isOn) listOf(Color(0xFF2E323A), Color(0xFF14161A))
                            else listOf(Color(0xFF1A1C20), Color(0xFF2E323A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isOn) "I\nO" else "O",
                    color = RackSilverText.copy(alpha = 0.88f),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 8.sp else 4.8.sp,
                    lineHeight = if (magnified) 8.5.sp else 5.2.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun HardwareDualLedVuMeter(
    levelL: Float,
    levelR: Float,
    peakL: Float,
    peakR: Float,
    isPoweredOn: Boolean,
    segments: Int = 10,
    showDbLabels: Boolean = false,
    magnified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val safeL = if (isPoweredOn) levelL.coerceIn(0f, 1f) else 0f
    val safeR = if (isPoweredOn) levelR.coerceIn(0f, 1f) else 0f
    val safePeakL = if (isPoweredOn) peakL.coerceIn(0f, 1f) else 0f
    val safePeakR = if (isPoweredOn) peakR.coerceIn(0f, 1f) else 0f

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF060709))
            .border(0.6.dp, Color(0xFF2B3038), RoundedCornerShape(2.dp))
            .padding(horizontal = if (magnified) 5.dp else 2.5.dp, vertical = if (magnified) 4.dp else 2.dp),
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 4.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SingleHardwareVuColumn(safeL, safePeakL, segments, Modifier.weight(1f).fillMaxHeight())
        if (showDbLabels) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf("CLIP", "00", "-03", "-06", "-10", "-15", "-20", "-40").forEach { lbl ->
                    Text(
                        text = lbl,
                        color = if (lbl == "CLIP") RackLedRed else RackSilverText.copy(alpha = 0.84f),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (magnified) 7.5.sp else 4.sp,
                        lineHeight = if (magnified) 8.sp else 4.3.sp
                    )
                }
            }
        }
        SingleHardwareVuColumn(safeR, safePeakR, segments, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun SingleHardwareVuColumn(
    level: Float,
    peak: Float,
    segments: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gap = 1.6f
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1.4f)
        val litCount = (level * segments).roundToInt().coerceIn(0, segments)
        val peakIdx = if (peak > 0.04f) ((peak * segments).roundToInt() - 1).coerceIn(0, segments - 1) else -1
        for (i in 0 until segments) {
            val fromTop = segments - 1 - i
            val y = fromTop * (segH + gap)
            val norm = (i + 1f) / segments
            val activeColor = when {
                norm <= 0.60f -> RackLedGreen
                norm <= 0.84f -> RackLedYellow
                else -> RackLedRed
            }
            val lit = i < litCount
            val isPeak = i == peakIdx
            drawRoundRect(
                color = when {
                    lit -> activeColor
                    isPeak -> activeColor.copy(alpha = 0.92f)
                    else -> RackLedOff
                },
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
        }
    }
}

/**
 * Unit 1: Power Sequencer (220V Left / 222V Right).
 */
@Composable
fun PowerSequencerUnit(
    unitId: RackUnitId,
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
            .height(if (magnified) 66.dp else 28.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 12.dp else 4.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 10.dp else 3.dp)
    ) {
        val powerTouchModifier = if (magnified) {
            Modifier.minimumInteractiveComponentSize()
        } else {
            Modifier.sizeIn(minWidth = 22.dp, minHeight = 24.dp)
        }
        Box(
            modifier = powerTouchModifier
                .clickable(onClick = onTogglePower)
                .testTag("${deckTag}_sequencer_power"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(if (magnified) 32.dp else 15.dp)
                    .height(if (magnified) 34.dp else 16.dp)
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
                    fontSize = if (magnified) 13.sp else 7.sp
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 7.dp else 2.8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftColors = listOf(RackLedRed, RackLedGreen, RackLedYellow, Color(0xFF2979FF), RackLedRed)
            leftColors.forEachIndexed { idx, col ->
                val lit = isPoweredOn && (idx == 1 || (signalOn && (idx == activeBeat || vuLevel > idx * 0.18f)) || (idx == 4 && peakHot))
                LedDot(color = col, isLit = lit, sizeDp = if (magnified) 8.5f else 4.2f)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (magnified) 46.dp else 21.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0xFF050A17))
                .border(0.9.dp, Color(0xFF2E3A54), RoundedCornerShape(2.5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isPoweredOn) voltageText else "---",
                color = if (isPoweredOn) RackVoltBlue else Color(0xFF1D2C4A),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (magnified) 25.sp else 11.5.sp,
                letterSpacing = if (magnified) 1.5.sp else 0.6.sp,
                maxLines = 1
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 7.dp else 2.8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val rightColors = listOf(RackLedYellow, RackLedGreen, RackLedGreen, RackLedRed)
            rightColors.forEachIndexed { idx, col ->
                val lit = isPoweredOn && ((idx == 1) || (signalOn && (idx == 0 || idx == 2)) || (idx == 3 && peakHot))
                LedDot(color = col, isLit = lit, sizeDp = if (magnified) 8.5f else 4.2f)
            }
        }

        Box(
            modifier = Modifier
                .width(if (magnified) 38.dp else 16.dp)
                .height(if (magnified) 28.dp else 14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1A1D22))
                .border(0.6.dp, Color(0xFF393E47), RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "AC",
                color = RackMutedText,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (magnified) 9.sp else 4.8.sp
            )
        }
    }
}

/**
 * Unit 2: 14-Band Hardware Graphic Equalizer ("Graphic" badge).
 */
@Composable
fun GraphicEqRackUnit(
    unitId: RackUnitId,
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
            .height(if (magnified) 156.dp else 54.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 3.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.5.dp)
    ) {
        Column(
            modifier = Modifier
                .width(if (magnified) 64.dp else 30.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val bypassModifier = if (magnified) {
                Modifier.minimumInteractiveComponentSize()
            } else {
                Modifier.height(12.dp)
            }
            Row(
                modifier = bypassModifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleEq)
                    .testTag("${deckTag}_graphic_eq_bypass"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedDot(RackLedRed, isLit = !eqEnabled || vuLevel > 0.85f, sizeDp = if (magnified) 6.5f else 3.2f)
                LedDot(RackLedYellow, isLit = eqEnabled && vuLevel > 0.45f, sizeDp = if (magnified) 6.5f else 3.2f)
                LedDot(RackLedGreen, isLit = eqEnabled, sizeDp = if (magnified) 6.5f else 3.2f)
                LedDot(RackLedGreen, isLit = eqEnabled && vuLevel > 0.05f, sizeDp = if (magnified) 6.5f else 3.2f)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
            ) {
                HardwareRotaryKnob(
                    value = gainValue,
                    onValueChange = onGainChange,
                    knobSize = if (magnified) 32.dp else 14.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    label = if (magnified) "GAIN" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag Graphic Input Gain"
                )
                HardwareRotaryKnob(
                    value = filterValue,
                    onValueChange = onFilterChange,
                    knobSize = if (magnified) 32.dp else 14.dp,
                    defaultValue = 0.5f,
                    ringAccent = accent,
                    label = if (magnified) "RANGE" else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag Graphic Filter Sweep"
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
                horizontalArrangement = Arrangement.spacedBy(if (magnified) 2.dp else 0.8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 14) {
                    val bandVal = bands.getOrElse(i) { 0.5f }
                    HardwareVerticalEqSlider(
                        value = bandVal,
                        enabled = eqEnabled,
                        accent = accent,
                        magnified = magnified,
                        accessibilityLabel = "$deckTag EQ Band ${GRAPHIC_EQ_14_LABELS.getOrElse(i) { "${i + 1}" }}",
                        onValueChange = { onBandChange(i, it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("${deckTag}_rack_eq_band_$i")
                    )
                }
            }
            if (magnified) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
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
                            fontSize = 6.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(if (magnified) 54.dp else 28.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2D323A), Color(0xFF1A1D22))))
                .border(0.6.dp, Color(0xFF424752), RoundedCornerShape(2.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Graphic",
                    color = RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 10.sp else 5.8.sp,
                    maxLines = 1
                )
                Text(
                    text = if (eqEnabled) "EQ-14" else "BYPASS",
                    color = if (eqEnabled) RackLedGreen else RackLedRed,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 7.5.sp else 4.4.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun HardwareVerticalEqSlider(
    value: Float,
    enabled: Boolean,
    accent: Color,
    magnified: Boolean,
    accessibilityLabel: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    var lastTapUpUptime by remember { mutableLongStateOf(0L) }
    var lastTapX by remember { mutableFloatStateOf(Float.NaN) }
    var lastTapY by remember { mutableFloatStateOf(Float.NaN) }
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .semantics { contentDescription = accessibilityLabel }
            .pointerInput(magnified) {
                val slop = (viewConfiguration.touchSlop * 0.35f).coerceAtLeast(2.5f)
                val doubleTapWindow = viewConfiguration.doubleTapTimeoutMillis
                val doubleTapSlop = (viewConfiguration.touchSlop * 4f).coerceAtLeast(36f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (magnified) down.consume()
                    val pad = if (magnified) 8f else 4f
                    val usable = (size.height - pad * 2f).coerceAtLeast(4f)
                    fun push(y: Float) {
                        val norm = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
                        latestOnChange(norm)
                    }
                    val downPos = down.position
                    var isDragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1) {
                            isDragging = true
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!isDragging) {
                                if (magnified) {
                                    val now = change.uptimeMillis
                                    val sameSpot = !lastTapX.isNaN() &&
                                        Offset(change.position.x - lastTapX, change.position.y - lastTapY)
                                            .getDistance() <= doubleTapSlop
                                    if (sameSpot && (now - lastTapUpUptime) in 1..doubleTapWindow) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestOnChange(0.5f)
                                        lastTapUpUptime = 0L
                                    } else {
                                        lastTapUpUptime = now
                                        lastTapX = change.position.x
                                        lastTapY = change.position.y
                                        push(change.position.y)
                                    }
                                } else {
                                    push(change.position.y)
                                }
                            }
                            break
                        }
                        if (!isDragging && (change.position - downPos).getDistance() > slop) {
                            isDragging = true
                        }
                        if (isDragging) {
                            change.consume()
                            push(change.position.y)
                        }
                    }
                }
            }
    ) {
        val cx = size.width / 2f
        val top = if (magnified) 7f else 3f
        val bottom = size.height - (if (magnified) 7f else 3f)
        val trackH = (bottom - top).coerceAtLeast(4f)
        drawLine(
            color = Color(0xFF3E4450),
            start = Offset(0f, top + trackH * 0.5f),
            end = Offset(size.width, top + trackH * 0.5f),
            strokeWidth = if (magnified) 1.4f else 0.8f
        )
        drawLine(
            color = Color(0xFF020203),
            start = Offset(cx, top),
            end = Offset(cx, bottom),
            strokeWidth = if (magnified) 3.5f else 2.0f,
            cap = StrokeCap.Round
        )
        val thumbY = bottom - clamped * trackH
        val capW = (size.width * 0.88f).coerceIn(4.5f, if (magnified) 20f else 10f)
        val capH = if (magnified) 12f else 5.5f
        drawRoundRect(
            color = if (enabled) Color(0xFF353A44) else Color(0xFF1F2228),
            topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
        drawLine(
            color = if (enabled && abs(clamped - 0.5f) > 0.05f) accent else Color(0xFFE4E9F2),
            start = Offset(cx - capW * 0.42f, thumbY),
            end = Offset(cx + capW * 0.42f, thumbY),
            strokeWidth = if (magnified) 2.0f else 1.2f
        )
    }
}

/**
 * Units 3 & 4: `X-442`, `X-1250`, `X-1000` Crossovers & Processors.
 */
@Composable
fun CrossoverKnobUnit(
    unitId: RackUnitId,
    leftBadge: String,
    rightBadge: String,
    knobValues: List<Float>,
    knobDefaults: List<Float>,
    knobLabels: List<String>,
    onKnobChange: (Int, Float) -> Unit,
    vuLevel: Float,
    vuPeak: Float,
    isPoweredOn: Boolean,
    accent: Color,
    deckTag: String,
    showRightRocker: Boolean = false,
    rockerState: Boolean = false,
    onToggleRocker: (() -> Unit)? = null,
    magnified: Boolean = false,
    onDoubleTapUnit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (magnified) 84.dp else 31.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.7.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 3.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.dp)
    ) {
        ModelNamePlate(leftBadge, magnified, Modifier.width(if (magnified) 48.dp else 23.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until 6) {
                HardwareRotaryKnob(
                    value = knobValues.getOrElse(idx) { 0.5f },
                    onValueChange = { onKnobChange(idx, it) },
                    knobSize = if (magnified) 40.dp else 18.dp,
                    defaultValue = knobDefaults.getOrElse(idx) { 0.5f },
                    ringAccent = accent,
                    label = if (magnified) knobLabels.getOrElse(idx) { "" } else null,
                    labelFontSp = 7f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $leftBadge ${knobLabels.getOrElse(idx) { "Knob $idx" }}"
                )
                if (idx == 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LedDot(RackLedGreen, isLit = isPoweredOn && vuLevel > 0.04f, sizeDp = if (magnified) 6.5f else 3.2f)
                        LedDot(RackLedYellow, isLit = isPoweredOn && vuLevel > 0.45f, sizeDp = if (magnified) 6.5f else 3.2f)
                        LedDot(RackLedRed, isLit = isPoweredOn && vuPeak > 0.85f, sizeDp = if (magnified) 6.5f else 3.2f)
                    }
                }
            }
        }

        ModelNamePlate(rightBadge, magnified, Modifier.width(if (magnified) 48.dp else 23.dp))

        if (showRightRocker && onToggleRocker != null) {
            val rockerTouchModifier = if (magnified) {
                Modifier.minimumInteractiveComponentSize()
            } else {
                Modifier.sizeIn(minWidth = 18.dp, minHeight = 24.dp)
            }
            Box(
                modifier = rockerTouchModifier
                    .clickable(onClick = onToggleRocker)
                    .testTag("${deckTag}_${leftBadge}_rocker"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(if (magnified) 24.dp else 11.dp)
                        .height(if (magnified) 32.dp else 16.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(Color(0xFF0A0B0E))
                        .border(0.6.dp, Color(0xFF424752), RoundedCornerShape(1.5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (rockerState) "ON" else "OF",
                        color = if (rockerState) RackLedGreen else RackMutedText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (magnified) 8.sp else 4.3.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelNamePlate(text: String, magnified: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(if (magnified) 42.dp else 21.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF292D35))
            .border(0.6.dp, Color(0xFF464B55), RoundedCornerShape(2.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFFE9EFF8),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (magnified) 10.sp else 5.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Middle Bay: `NPE` Power Amplifier Unit (`XL-1200`, `2200`, `4000`, `E-5000`, `AP-10000`, Mesh Stage).
 */
@Composable
fun NpePowerAmpUnit(
    unitId: RackUnitId,
    modelName: String,
    useHoneycombMesh: Boolean,
    usePilotLampSwitch: Boolean,
    isPoweredOn: Boolean,
    chAValue: Float,
    chBValue: Float,
    chADefault: Float,
    chBDefault: Float,
    chALabel: String = "CH A",
    chBLabel: String = "CH B",
    vuLevel: Float,
    vuPeak: Float,
    accent: Color,
    deckTag: String,
    unitTag: String,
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
            .height(if (magnified) 118.dp else 46.dp)
            .background(Brush.verticalGradient(listOf(RackFaceplateTop, RackFaceplateBottom)))
            .border(0.8.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 2.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 7.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))

        if (useHoneycombMesh) {
            PerforatedHoneycombGrille(
                dotSpacingDp = if (magnified) 5.5f else 3.6f,
                modifier = Modifier.weight(0.26f).fillMaxHeight().padding(vertical = 2.dp)
            )
        } else {
            SlottedCoolingVents(rows = 5, modifier = Modifier.weight(0.26f).fillMaxHeight().padding(vertical = 2.dp))
        }

        Column(
            modifier = Modifier.weight(0.44f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "NPE",
                color = RackNpeRed,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (magnified) 16.sp else 8.sp,
                lineHeight = if (magnified) 17.sp else 8.5.sp,
                letterSpacing = 0.6.sp
            )
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAValue,
                    onValueChange = onChAChange,
                    knobSize = if (magnified) 52.dp else 22.dp,
                    defaultValue = chADefault,
                    ringAccent = accent,
                    label = if (magnified) chALabel else "CH A",
                    labelFontSp = if (magnified) 8.5f else 4.8f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $modelName $chALabel"
                )
                HardwareDualLedVuMeter(
                    levelL = vuLevel,
                    levelR = (vuLevel * 0.94f).coerceIn(0f, 1f),
                    peakL = vuPeak,
                    peakR = (vuPeak * 0.95f).coerceIn(0f, 1f),
                    isPoweredOn = isPoweredOn,
                    segments = 10,
                    magnified = magnified,
                    modifier = Modifier
                        .width(if (magnified) 32.dp else 15.dp)
                        .height(if (magnified) 72.dp else 27.dp)
                )
                HardwareRotaryKnob(
                    value = chBValue,
                    onValueChange = onChBChange,
                    knobSize = if (magnified) 52.dp else 22.dp,
                    defaultValue = chBDefault,
                    ringAccent = accent,
                    label = if (magnified) chBLabel else "CH B",
                    labelFontSp = if (magnified) 8.5f else 4.8f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $modelName $chBLabel"
                )
            }
        }

        Column(
            modifier = Modifier.weight(0.30f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = modelName,
                    color = RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (magnified) 13.sp else 7.sp,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (useHoneycombMesh) {
                    PerforatedHoneycombGrille(
                        dotSpacingDp = if (magnified) 5.5f else 3.6f,
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 1.dp)
                    )
                } else {
                    SlottedCoolingVents(rows = 4, modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 1.dp))
                }

                if (usePilotLampSwitch) {
                    PilotLampRockerSwitch(
                        isOn = isPoweredOn,
                        pilotColor = RackLedRed,
                        onToggle = onTogglePower,
                        magnified = magnified,
                        accessibilityLabel = "$deckTag $modelName Power Switch",
                        testTag = "${deckTag}_amp_${unitTag}_power"
                    )
                } else {
                    IlluminatedRedRockerSwitch(
                        isOn = isPoweredOn,
                        onToggle = onTogglePower,
                        magnified = magnified,
                        accessibilityLabel = "$deckTag $modelName Power Switch",
                        testTag = "${deckTag}_amp_${unitTag}_power"
                    )
                }
            }
        }

        RackHandle(Modifier.width(if (magnified) 16.dp else 7.dp))
    }
}

/**
 * Bottom Bay Unit 1: `CA20` (Left) & `CA50` (Right) `CLASS H PROFESSIONAL` Subwoofer Amps.
 */
@Composable
fun CaSubAmpUnit(
    unitId: RackUnitId,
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
            .height(if (magnified) 148.dp else 64.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF1F2228), Color(0xFF121417))))
            .border(0.8.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 3.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF121418))
                .border(0.8.dp, Color(0xFF2D323A), RoundedCornerShape(2.dp))
        ) {
            PerforatedHoneycombGrille(
                modifier = Modifier.fillMaxSize(),
                dotSpacingDp = if (magnified) 5.5f else 3.8f
            )

            Text(
                text = modelText,
                color = if (isPoweredOn) RackCaElectricBlue.copy(alpha = 0.92f) else RackCaElectricBlue.copy(alpha = 0.35f),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (magnified) 64.sp else 27.sp,
                letterSpacing = (-1.0).sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (magnified) 4.dp else 1.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (magnified) 30.dp else 10.dp,
                        end = if (magnified) 30.dp else 10.dp,
                        top = 2.dp,
                        bottom = if (magnified) 14.dp else 7.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                HardwareRotaryKnob(
                    value = knobLeftValue,
                    onValueChange = onLeftKnobChange,
                    knobSize = if (magnified) 62.dp else 26.dp,
                    defaultValue = 0.5f,
                    ringAccent = Color(0xFF4C8DFF),
                    label = if (magnified) "SUB DRIVE" else null,
                    labelFontSp = 8.5f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $modelText Sub Bass Level"
                )

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = if (magnified) 6.dp else 2.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CaStatusLedRow("CLIP", RackLedRed, isPoweredOn && vuPeak > 0.88f, magnified)
                    CaStatusLedRow("CLIP", RackLedYellow, isPoweredOn && vuPeak > 0.72f, magnified)
                    CaStatusLedRow("SIG", RackLedGreen, isPoweredOn && vuLevel > 0.04f, magnified)
                    CaStatusLedRow("PROT", Color(0xFF2979FF), !isPoweredOn, magnified)
                    CaStatusLedRow("ON", RackLedGreen, isPoweredOn, magnified)
                }

                HardwareRotaryKnob(
                    value = knobRightValue,
                    onValueChange = onRightKnobChange,
                    knobSize = if (magnified) 62.dp else 26.dp,
                    defaultValue = 0.5f,
                    ringAccent = Color(0xFF4C8DFF),
                    label = if (magnified) "BASS EQ" else null,
                    labelFontSp = 8.5f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $modelText Bass EQ"
                )
            }

            Text(
                text = "CLASS H PROFESSIONAL",
                color = RackSilverText.copy(alpha = 0.90f),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (magnified) 9.sp else 4.8.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp)
            )
        }

        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
    }
}

@Composable
private fun CaStatusLedRow(label: String, color: Color, lit: Boolean, magnified: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 5.dp else 2.dp)
    ) {
        Text(
            text = label,
            color = RackSilverText.copy(alpha = 0.88f),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (magnified) 8.sp else 4.1.sp
        )
        LedDot(color = color, isLit = lit, sizeDp = if (magnified) 7.5f else 3.4f)
    }
}

/**
 * Bottom Bay Unit 2: `COMSON DNA-20K` & `AT-10000 PRO` Heavy Touring Amp.
 */
@Composable
fun ComsonAtBottomAmpUnit(
    unitId: RackUnitId,
    brandTitle: String,
    modelSubtitle: String?,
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
            .height(if (magnified) 196.dp else 84.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF21242B), Color(0xFF131519))))
            .border(0.8.dp, RackFaceplateBorder)
            .rackUnitDoubleTap(unitId, !magnified, onDoubleTapUnit)
            .padding(horizontal = if (magnified) 8.dp else 2.5.dp, vertical = if (magnified) 6.dp else 3.dp)
            .testTag(if (magnified) "solo_unit_${unitId.name.lowercase(Locale.US)}" else "rack_unit_${unitId.name.lowercase(Locale.US)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (magnified) 8.dp else 2.5.dp)
    ) {
        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))

        PerforatedHoneycombGrille(
            dotSpacingDp = if (magnified) 5.5f else 3.8f,
            modifier = Modifier
                .weight(0.22f)
                .fillMaxHeight()
                .padding(vertical = 2.dp)
        )

        Column(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = brandTitle,
                    color = RackSilverText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = if (magnified) 15.sp else 7.5.sp,
                    lineHeight = if (magnified) 16.sp else 8.sp,
                    maxLines = 1
                )
                if (!modelSubtitle.isNullOrBlank()) {
                    Text(
                        text = modelSubtitle,
                        color = RackSilverText.copy(alpha = 0.88f),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (magnified) 12.sp else 6.2.sp,
                        lineHeight = if (magnified) 13.sp else 6.8.sp,
                        maxLines = 1
                    )
                }
            }

            HardwareDualLedVuMeter(
                levelL = vuLevel,
                levelR = (vuLevel * 0.96f).coerceIn(0f, 1f),
                peakL = vuPeak,
                peakR = (vuPeak * 0.97f).coerceIn(0f, 1f),
                isPoweredOn = isPoweredOn,
                segments = 12,
                showDbLabels = true,
                magnified = magnified,
                modifier = Modifier
                    .width(if (magnified) 92.dp else 42.dp)
                    .weight(1f)
                    .padding(vertical = 2.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareRotaryKnob(
                    value = chAVolume,
                    onValueChange = onChAVolumeChange,
                    knobSize = if (magnified) 54.dp else 23.dp,
                    defaultValue = 0.85f,
                    ringAccent = accent,
                    label = "CHANNEL A",
                    labelFontSp = if (magnified) 8.5f else 4.6f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $brandTitle Channel A Level"
                )
                HardwareRotaryKnob(
                    value = chBGain,
                    onValueChange = onChBGainChange,
                    knobSize = if (magnified) 54.dp else 23.dp,
                    defaultValue = 0.7f,
                    ringAccent = accent,
                    label = "CHANNEL B",
                    labelFontSp = if (magnified) 8.5f else 4.6f,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $brandTitle Channel B Trim"
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(0.22f)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(if (magnified) 6.dp else 2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PerforatedHoneycombGrille(
                dotSpacingDp = if (magnified) 5.5f else 3.8f,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PilotLampRockerSwitch(
                    isOn = isPoweredOn,
                    pilotColor = Color(0xFFFF6D00),
                    onToggle = onTogglePower,
                    magnified = magnified,
                    accessibilityLabel = "$deckTag $brandTitle Main Power Switch",
                    testTag = "${deckTag}_bottom_amp_power"
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "POWER",
                    color = RackMutedText,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (magnified) 8.sp else 4.4.sp
                )
            }
        }

        RackHandle(Modifier.width(if (magnified) 18.dp else 8.dp))
    }
}

@Composable
internal fun LedDot(
    color: Color,
    isLit: Boolean,
    sizeDp: Float = 4.2f
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (isLit) color else RackLedOff)
            .border(0.4.dp, Color(0xFF2F343C), CircleShape)
    )
}
