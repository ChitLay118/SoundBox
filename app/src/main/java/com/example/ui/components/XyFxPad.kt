package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FxType
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Interactive 2D XY FX touch pad with crosshair controlling Filter frequency (X-axis)
 * and Resonance / Echo / Wet mix (Y-axis). Releases cleanly to center unless HOLD-locked.
 */
@Composable
fun XyFxPad(
    x: Float,
    y: Float,
    selectedFx: FxType,
    isShiftLocked: Boolean,
    accentColor: Color,
    deckLabel: String,
    onMove: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isTouched by remember { mutableStateOf(false) }
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnRelease by rememberUpdatedState(onRelease)

    val normX = x.coerceIn(0f, 1f)
    val normY = y.coerceIn(0f, 1f)
    val isEngaged = isTouched || isShiftLocked || abs(normX - 0.5f) > 0.03f || abs(normY - 0.5f) > 0.03f

    val freqHz = (140.0 * 130.0.pow(normX.toDouble())).roundToInt()
    val freqText = if (freqHz >= 1000) String.format("%.1fkHz", freqHz / 1000f) else "${freqHz}Hz"
    val wetText = "${(normY * 100f).roundToInt()}%"

    val shape = RoundedCornerShape(8.dp)
    val borderColor = when {
        isTouched -> accentColor
        isShiftLocked -> FilterAmber.copy(alpha = 0.8f)
        else -> ConsoleBorder
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(ConsoleBackgroundDeep)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .semantics { contentDescription = "$deckLabel XY effects touch pad" }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { latestOnMove(0.5f, 0.5f) }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isTouched = true
                    down.consume()
                    fun push(pos: Offset) {
                        val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = 1f - (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnMove(nx, ny)
                    }
                    push(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            push(change.position)
                        }
                    } finally {
                        isTouched = false
                        latestOnRelease()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle 4x4 studio calibration grid
            val divisions = 4
            for (i in 1 until divisions) {
                val isMid = i == divisions / 2
                val color = if (isMid) ConsoleBorder.copy(alpha = 0.72f) else ConsoleBorderSubtle.copy(alpha = 0.55f)
                val gx = size.width * i / divisions
                val gy = size.height * i / divisions
                drawLine(color, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = if (isMid) 1.1f else 0.7f)
                drawLine(color, Offset(0f, gy), Offset(size.width, gy), strokeWidth = if (isMid) 1.1f else 0.7f)
            }

            val px = normX * size.width
            val py = (1f - normY) * size.height
            val crosshairCenter = Offset(px, py)

            // Reactive neon aura beneath active touch/lock coordinates
            if (isEngaged) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = if (isTouched) 0.42f else 0.24f), Color.Transparent),
                        center = crosshairCenter,
                        radius = size.minDimension * 0.40f
                    ),
                    radius = size.minDimension * 0.40f,
                    center = crosshairCenter
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(px, 0f),
                    end = Offset(px, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(0f, py),
                    end = Offset(size.width, py),
                    strokeWidth = 1f
                )
            }

            // Signature crisp '+' crosshair reticle
            val arm = (size.minDimension * 0.115f).coerceIn(10f, 20f)
            val reticleColor = if (isTouched) accentColor else MetallicLight
            drawLine(
                color = reticleColor,
                start = Offset(px - arm, py),
                end = Offset(px + arm, py),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = reticleColor,
                start = Offset(px, py - arm),
                end = Offset(px, py + arm),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            if (isEngaged) {
                drawCircle(
                    color = accentColor,
                    radius = 3.5f,
                    center = crosshairCenter
                )
            }
        }

        // Unobtrusive telemetry corners
        Text(
            text = selectedFx.shortLabel,
            color = if (isEngaged) accentColor else TextMuted,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 5.dp, vertical = 3.dp)
        )
        if (isShiftLocked) {
            Text(
                text = "HOLD",
                color = FilterAmber,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            )
        }
        Text(
            text = freqText,
            color = TextMuted,
            fontFamily = MonoFontFamily,
            fontSize = 7.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
        Text(
            text = wetText,
            color = TextMuted,
            fontFamily = MonoFontFamily,
            fontSize = 7.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}
