package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.WaveformUnplayed

/**
 * Interactive horizontal audio waveform overview with tap/drag seeking, beat-grid lines,
 * active loop range highlight, and playhead cursor.
 */
@Composable
fun WaveformBar(
    waveform: List<Float>,
    hasTrack: Boolean,
    progressFraction: Float,
    isLoopActive: Boolean,
    loopStartFraction: Float,
    loopEndFraction: Float,
    accentColor: Color,
    deckLabel: String,
    onSeekFraction: (Float) -> Unit,
    onEmptyTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestHasTrack by rememberUpdatedState(hasTrack)
    val latestOnSeek by rememberUpdatedState(onSeekFraction)
    val latestOnEmptyTap by rememberUpdatedState(onEmptyTap)
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(ConsoleBackgroundDeep)
            .border(1.dp, ConsoleBorder, shape)
            .semantics { contentDescription = "$deckLabel waveform seek bar" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    if (!latestHasTrack) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                latestOnEmptyTap()
                                break
                            }
                        }
                        return@awaitEachGesture
                    }

                    fun seekAt(x: Float) {
                        val width = size.width.coerceAtLeast(1).toFloat()
                        latestOnSeek((x / width).coerceIn(0f, 1f))
                    }
                    seekAt(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        seekAt(change.position.x)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f

            // Subtle horizontal centerline & 16-beat reference grid
            drawLine(
                color = ConsoleBorderSubtle.copy(alpha = 0.7f),
                start = Offset(0f, centerY),
                end = Offset(w, centerY),
                strokeWidth = 0.9f
            )
            val gridSteps = 16
            for (i in 1 until gridSteps) {
                val gx = w * i / gridSteps
                val isBar = i % 4 == 0
                drawLine(
                    color = if (isBar) ConsoleBorder.copy(alpha = 0.65f) else ConsoleBorderSubtle.copy(alpha = 0.32f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = if (isBar) 1.0f else 0.6f
                )
            }

            if (!hasTrack || waveform.isEmpty()) return@Canvas

            val progress = progressFraction.coerceIn(0f, 1f)
            val playheadX = progress * w

            // Active beat-loop highlight span
            if (isLoopActive && loopEndFraction > loopStartFraction) {
                val lxStart = loopStartFraction.coerceIn(0f, 1f) * w
                val lxEnd = loopEndFraction.coerceIn(0f, 1f) * w
                drawRect(
                    color = FilterAmber.copy(alpha = 0.22f),
                    topLeft = Offset(lxStart, 0f),
                    size = Size((lxEnd - lxStart).coerceAtLeast(2f), h)
                )
                drawLine(FilterAmber, Offset(lxStart, 0f), Offset(lxStart, h), strokeWidth = 1.8f)
                drawLine(FilterAmber, Offset(lxEnd, 0f), Offset(lxEnd, h), strokeWidth = 1.8f)
            }

            val barCount = waveform.size
            val slotW = w / barCount
            val barW = (slotW * 0.66f).coerceAtLeast(1.5f)
            val maxHalfH = h * 0.43f

            val playedBrush = Brush.verticalGradient(
                colors = listOf(accentColor, accentColor.copy(alpha = 0.72f), accentColor)
            )
            val unplayedBrush = Brush.verticalGradient(
                colors = listOf(
                    WaveformUnplayed.copy(alpha = 0.85f),
                    WaveformUnplayed.copy(alpha = 0.48f),
                    WaveformUnplayed.copy(alpha = 0.85f)
                )
            )

            for (i in 0 until barCount) {
                val amp = waveform[i].coerceIn(0.08f, 1f)
                val halfH = (amp * maxHalfH).coerceAtLeast(2.2f)
                val bx = i * slotW + (slotW - barW) * 0.5f
                val isPlayed = (bx + barW * 0.5f) <= playheadX
                drawRoundRect(
                    brush = if (isPlayed) playedBrush else unplayedBrush,
                    topLeft = Offset(bx, centerY - halfH),
                    size = Size(barW, halfH * 2f),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // Soft glow halo & crisp vertical playhead marker
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 5f
            )
            drawLine(
                color = TextPrimary,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 2f
            )
            val capSize = 5.5f
            val marker = Path().apply {
                moveTo(playheadX - capSize, 0f)
                lineTo(playheadX + capSize, 0f)
                lineTo(playheadX, capSize * 1.2f)
                close()
            }
            drawPath(marker, color = Color.White)
        }

        if (!hasTrack) {
            Text(
                text = stringResource(R.string.swipe_track_hint),
                color = TextMuted,
                fontFamily = UiFontFamily,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
