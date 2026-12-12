package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.KnobCapBottom
import com.example.ui.theme.KnobCapTop
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bipolar pro-audio rotary knob rendered with Jetpack Compose Canvas.
 * Vertical drag adjusts value in [0f, 1f] (0.5f center detent); double-tap snaps flat.
 */
@Composable
fun RotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    primaryLabel: String,
    secondaryLabel: String?,
    compactSingleLine: Boolean,
    knobDiameter: Dp,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    labelColor: Color = TextSecondary
) {
    val haptic = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestOnChange by rememberUpdatedState(onValueChange)
    var dragAccum by remember { mutableFloatStateOf(value) }

    val isOffCenter = abs(value - 0.5f) > 0.03f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(knobDiameter)
                .semantics { contentDescription = accessibilityLabel }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnChange(0.5f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = latestValue },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val prev = dragAccum
                            val sensitivity = 1f / 150f
                            val next = (prev - dragAmount * sensitivity).coerceIn(0f, 1f)
                            if ((prev < 0.5f && next >= 0.5f) || (prev > 0.5f && next <= 0.5f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            dragAccum = next
                            latestOnChange(next)
                        }
                    )
                }
        ) {
            val side = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = (side * 0.088f).coerceAtLeast(2.2f)
            val arcRadius = side * 0.45f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // Recessed 270-degree LED track (135 deg bottom-left -> 405 deg bottom-right)
            drawArc(
                color = ConsoleBackgroundDeep,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth + 1.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = ConsoleBorder,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 0.72f, cap = StrokeCap.Round)
            )

            // Subtle 12-o'clock center detent notch above the arc
            drawLine(
                color = if (!isOffCenter) TextPrimary else TextSecondary.copy(alpha = 0.7f),
                start = Offset(center.x, center.y - arcRadius - strokeWidth * 0.9f),
                end = Offset(center.x, center.y - arcRadius + strokeWidth * 0.2f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )

            // Bipolar glowing LED value arc sweeping out from 270 degrees (top center)
            val clamped = value.coerceIn(0f, 1f)
            val sweep = (clamped - 0.5f) * 270f
            if (abs(sweep) > 1.2f) {
                drawArc(
                    color = accentColor.copy(alpha = 0.32f),
                    startAngle = 270f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * 2.1f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = 270f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Outer metallic housing shadow & bevel
            val bodyRadius = side * 0.345f
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = bodyRadius + 1.5f,
                center = center.copy(y = center.y + 1.5f)
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(MetallicLight.copy(alpha = 0.45f), ConsoleBackgroundDeep),
                    startY = center.y - bodyRadius,
                    endY = center.y + bodyRadius
                ),
                radius = bodyRadius,
                center = center
            )

            // Recessed dark brushed aluminum knob cap
            val capRadius = bodyRadius * 0.87f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KnobCapTop, KnobCapBottom),
                    center = Offset(center.x - capRadius * 0.25f, center.y - capRadius * 0.28f),
                    radius = capRadius * 1.45f
                ),
                radius = capRadius,
                center = center
            )

            // Rotating indicator needle line
            val angleDeg = 135f + clamped * 270f
            val angleRad = (angleDeg * PI / 180.0).toFloat()
            val innerR = capRadius * 0.22f
            val outerR = capRadius * 0.90f
            val pStart = Offset(center.x + cos(angleRad) * innerR, center.y + sin(angleRad) * innerR)
            val pEnd = Offset(center.x + cos(angleRad) * outerR, center.y + sin(angleRad) * outerR)
            drawLine(
                color = if (isOffCenter) accentColor else TextPrimary,
                start = pStart,
                end = pEnd,
                strokeWidth = (side * 0.068f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }

        Text(
            text = primaryLabel,
            color = if (isOffCenter) accentColor else labelColor,
            fontFamily = UiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compactSingleLine) 7.5.sp else 8.sp,
            lineHeight = if (compactSingleLine) 10.sp else 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (!compactSingleLine && !secondaryLabel.isNullOrBlank()) {
            Text(
                text = secondaryLabel,
                color = labelColor.copy(alpha = 0.82f),
                fontSize = 7.sp,
                lineHeight = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
