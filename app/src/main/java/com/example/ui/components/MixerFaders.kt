package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleRecessedTrack
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MetallicMid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VuGreen
import com.example.ui.theme.VuOff
import com.example.ui.theme.VuRed
import com.example.ui.theme.VuYellow

/**
 * Hardware vertical channel volume fader (0f bottom -> 1f top) with anodized metallic thumb cap.
 */
@Composable
fun VerticalChannelFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    isMuted: Boolean,
    accessibilityLabel: String,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = accessibilityLabel }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val capHalf = (size.height * 0.085f).coerceAtLeast(10f)
                    val usable = (size.height - capHalf * 2f).coerceAtLeast(1f)
                    fun updateAt(y: Float) {
                        val norm = 1f - ((y - capHalf) / usable).coerceIn(0f, 1f)
                        latestOnChange(norm)
                    }
                    down.consume()
                    updateAt(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        updateAt(change.position.y)
                    }
                }
            }
    ) {
        val cx = size.width / 2f
        val capHeight = (size.height * 0.145f).coerceIn(18f, 30f)
        val capWidth = (size.width * 0.90f).coerceIn(24f, 44f)
        val trackTop = capHeight * 0.55f
        val trackBottom = size.height - capHeight * 0.85f
        val trackHeight = (trackBottom - trackTop).coerceAtLeast(10f)
        val slotWidth = (size.width * 0.14f).coerceIn(4f, 7f)

        // Calibration hardware tick lines on left and right of slot
        val tickCount = 10
        for (i in 0..tickCount) {
            val ty = trackTop + (trackHeight * i / tickCount)
            val isMajor = i == 0 || i == 2 || i == 5 || i == tickCount
            val tickLen = if (isMajor) capWidth * 0.42f else capWidth * 0.27f
            drawLine(
                color = if (isMajor) TextMuted.copy(alpha = 0.7f) else ConsoleBorder,
                start = Offset(cx - tickLen, ty),
                end = Offset(cx - slotWidth * 0.9f, ty),
                strokeWidth = if (isMajor) 1.4f else 0.9f
            )
            drawLine(
                color = if (isMajor) TextMuted.copy(alpha = 0.7f) else ConsoleBorder,
                start = Offset(cx + slotWidth * 0.9f, ty),
                end = Offset(cx + tickLen, ty),
                strokeWidth = if (isMajor) 1.4f else 0.9f
            )
        }

        // Recessed channel slot
        drawRoundRect(
            color = ConsoleRecessedTrack,
            topLeft = Offset(cx - slotWidth / 2f, trackTop),
            size = Size(slotWidth, trackHeight),
            cornerRadius = CornerRadius(slotWidth / 2f, slotWidth / 2f)
        )

        val thumbY = trackBottom - clamped * trackHeight

        // Glowing active fill below thumb cap
        if (!isMuted && clamped > 0.01f) {
            drawLine(
                color = accentColor.copy(alpha = 0.75f),
                start = Offset(cx, trackBottom),
                end = Offset(cx, thumbY),
                strokeWidth = slotWidth * 0.55f,
                cap = StrokeCap.Round
            )
        }

        // Bottom active channel indicator LED dot
        val ledCenter = Offset(cx, size.height - 4.dp.toPx())
        val ledColor = if (isMuted) VuOff else accentColor
        if (!isMuted) {
            drawCircle(
                color = accentColor.copy(alpha = 0.35f),
                radius = 5.5f,
                center = ledCenter
            )
        }
        drawCircle(
            color = ledColor,
            radius = 2.8f,
            center = ledCenter
        )

        // Metallic concave horizontal fader cap
        val left = cx - capWidth / 2f
        val top = thumbY - capHeight / 2f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.72f),
            topLeft = Offset(left, top + 3f),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(MetallicLight, MetallicMid, MetallicDark, MetallicMid, MetallicLight.copy(alpha = 0.75f)),
                startY = top,
                endY = top + capHeight
            ),
            topLeft = Offset(left, top),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // Engraved center tactile grip hairline
        drawLine(
            color = if (isMuted) VuOff else ConsoleBackgroundDeep,
            start = Offset(left + 3f, thumbY),
            end = Offset(left + capWidth - 3f, thumbY),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (isMuted) TextMuted.copy(alpha = 0.3f) else accentColor.copy(alpha = 0.9f),
            start = Offset(left + 6f, thumbY),
            end = Offset(left + capWidth - 6f, thumbY),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Multi-segment green/yellow/red LED VU level meter with smooth floating peak-hold indicator.
 */
@Composable
fun LedVuMeter(
    level: Float,
    peak: Float,
    modifier: Modifier = Modifier,
    segments: Int = 12
) {
    val safeLevel = level.coerceIn(0f, 1f)
    val safePeak = peak.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .width(6.dp)
            .fillMaxHeight()
    ) {
        val gap = 2.2f
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        val litCount = (safeLevel * segments).toInt()
        val peakIndex = if (safePeak > 0.04f) {
            ((safePeak * segments).toInt() - 1).coerceIn(0, segments - 1)
        } else -1

        for (i in 0 until segments) {
            val fromTopIndex = segments - 1 - i
            val y = fromTopIndex * (segH + gap)
            val norm = (i + 1f) / segments
            val activeColor = when {
                norm <= 0.62f -> VuGreen
                norm <= 0.85f -> VuYellow
                else -> VuRed
            }
            val isLit = i < litCount
            val isPeak = i == peakIndex

            drawRoundRect(
                color = when {
                    isLit -> activeColor
                    isPeak -> activeColor.copy(alpha = 0.92f)
                    else -> VuOff
                },
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

/**
 * Horizontal equal-power DJ crossfader (-1f Deck A left, 0f balanced center, +1f Deck B right).
 * Supports smooth direct-touch gliding and double-tap snap back to center 0f.
 */
@Composable
fun HorizontalCrossfader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accessibilityLabel: String,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestValue by rememberUpdatedState(value.coerceIn(-1f, 1f))
    val clamped = value.coerceIn(-1f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = accessibilityLabel }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnChange(0f)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val capHalf = (size.width * 0.075f).coerceAtLeast(10f)
                    val usable = (size.width - capHalf * 2f).coerceAtLeast(1f)
                    fun updateAt(x: Float) {
                        val prev = latestValue
                        val norm = ((x - capHalf) / usable).coerceIn(0f, 1f)
                        val mapped = norm * 2f - 1f
                        if ((prev < 0f && mapped >= 0f) || (prev > 0f && mapped <= 0f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        latestOnChange(mapped)
                    }
                    down.consume()
                    updateAt(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        updateAt(change.position.x)
                    }
                }
            }
    ) {
        val cy = size.height / 2f
        val capWidth = (size.width * 0.135f).coerceIn(16f, 26f)
        val capHeight = (size.height * 0.78f).coerceIn(22f, 36f)
        val trackLeft = capWidth * 0.65f
        val trackRight = size.width - capWidth * 0.65f
        val trackWidth = (trackRight - trackLeft).coerceAtLeast(10f)
        val slotHeight = 6f
        val centerX = (trackLeft + trackRight) / 2f

        // Dual guide rail ticks
        val ticks = 8
        for (i in 0..ticks) {
            val tx = trackLeft + trackWidth * i / ticks
            val isCenter = i == ticks / 2
            val tickH = if (isCenter) capHeight * 0.48f else capHeight * 0.28f
            val color = when {
                isCenter -> MetallicLight.copy(alpha = 0.75f)
                i == 0 -> DeckACyan.copy(alpha = 0.85f)
                i == ticks -> DeckBCrimson.copy(alpha = 0.85f)
                else -> ConsoleBorder
            }
            drawLine(
                color = color,
                start = Offset(tx, cy - tickH),
                end = Offset(tx, cy + tickH),
                strokeWidth = if (isCenter) 1.8f else 1.1f
            )
        }

        // Recessed slot rail
        drawRoundRect(
            color = ConsoleRecessedTrack,
            topLeft = Offset(trackLeft, cy - slotHeight / 2f),
            size = Size(trackWidth, slotHeight),
            cornerRadius = CornerRadius(slotHeight / 2f, slotHeight / 2f)
        )

        val thumbX = trackLeft + ((clamped + 1f) * 0.5f) * trackWidth

        // Directional blend glow from center to cap
        if (clamped < -0.02f) {
            drawLine(
                color = DeckACyan.copy(alpha = 0.85f),
                start = Offset(centerX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        } else if (clamped > 0.02f) {
            drawLine(
                color = DeckBCrimson.copy(alpha = 0.85f),
                start = Offset(centerX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }

        // Vertical brushed metallic crossfader cap
        val left = thumbX - capWidth / 2f
        val top = cy - capHeight / 2f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.72f),
            topLeft = Offset(left + 1.5f, top + 3f),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(4.5f, 4.5f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(MetallicMid, MetallicLight, MetallicDark, MetallicLight, MetallicMid),
                startX = left,
                endX = left + capWidth
            ),
            topLeft = Offset(left, top),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(4.5f, 4.5f)
        )
        drawLine(
            color = ConsoleBackgroundDeep,
            start = Offset(thumbX, top + 3f),
            end = Offset(thumbX, top + capHeight - 3f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }
}
