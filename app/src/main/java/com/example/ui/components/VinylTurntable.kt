package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.model.DeckId
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MetallicMid
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VinylBlack
import com.example.ui.theme.VinylGroove
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * 60fps custom Canvas vinyl turntable with concentric micro-grooves, conical light sheen,
 * spinning neon center label art, articulated tonearm, and circular touch-drag scratching.
 */
@Composable
fun VinylTurntable(
    deckId: DeckId,
    isPlaying: Boolean,
    isScratching: Boolean,
    progressFraction: Float,
    effectiveBpm: Float,
    accentColor: Color,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rotationDeg by remember(deckId) { mutableFloatStateOf(0f) }
    val latestOnStart by rememberUpdatedState(onScratchStart)
    val latestOnDelta by rememberUpdatedState(onScratchDelta)
    val latestOnEnd by rememberUpdatedState(onScratchEnd)
    val latestBpm by rememberUpdatedState(effectiveBpm.coerceIn(60f, 200f))

    // Frame-synced 60fps platter spin without pushing rotation ticks into ViewModel state
    LaunchedEffect(isPlaying, isScratching) {
        if (!isPlaying || isScratching) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val degPerSec = 200f * (latestBpm / 128f)
                    rotationDeg = (rotationDeg + degPerSec * dtSec) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Deck ${deckId.name} rotating vinyl turntable" }
            .pointerInput(deckId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width * 0.46f
                    val cy = size.height * 0.50f
                    var prevAngle = atan2(down.position.y - cy, down.position.x - cx)
                    down.consume()
                    latestOnStart()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val angle = atan2(change.position.y - cy, change.position.x - cx)
                            var deltaRad = angle - prevAngle
                            if (deltaRad > PI) deltaRad -= (2.0 * PI).toFloat()
                            if (deltaRad < -PI) deltaRad += (2.0 * PI).toFloat()
                            val deltaDeg = (deltaRad * 180.0 / PI).toFloat()
                            prevAngle = angle
                            if (kotlin.math.abs(deltaDeg) > 0.15f) {
                                rotationDeg = (rotationDeg + deltaDeg + 360f) % 360f
                                latestOnDelta(deltaDeg)
                            }
                        }
                    } finally {
                        latestOnEnd()
                    }
                }
            }
    ) {
        val minDim = size.minDimension
        val platterRadius = minDim * 0.455f
        val vinylCenter = Offset(size.width * 0.46f, size.height * 0.50f)

        // Subtle reactive outer halo while playing or actively scratching
        if (isPlaying || isScratching) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isScratching) 0.40f else 0.24f),
                        Color.Transparent
                    ),
                    center = vinylCenter,
                    radius = platterRadius * 1.15f
                ),
                radius = platterRadius * 1.15f,
                center = vinylCenter
            )
        }

        // Platter contact drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.72f),
            radius = platterRadius * 1.02f,
            center = vinylCenter.copy(y = vinylCenter.y + 4f)
        )

        // Beveled metallic outer platter rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(MetallicDark, ConsoleBackgroundDeep, MetallicMid.copy(alpha = 0.5f)),
                start = Offset(vinylCenter.x - platterRadius, vinylCenter.y - platterRadius),
                end = Offset(vinylCenter.x + platterRadius, vinylCenter.y + platterRadius)
            ),
            radius = platterRadius,
            center = vinylCenter
        )

        val vinylRadius = platterRadius * 0.965f

        // Base black vinyl record disc
        drawCircle(
            color = VinylBlack,
            radius = vinylRadius,
            center = vinylCenter
        )

        // Fine rotating concentric micro-grooves + specular vinyl disc reflections
        rotate(degrees = rotationDeg, pivot = vinylCenter) {
            val grooveSteps = 16
            for (i in 1..grooveSteps) {
                val r = vinylRadius * (0.37f + (i.toFloat() / grooveSteps) * 0.60f)
                val alpha = if (i % 5 == 0) 0.55f else 0.26f
                drawCircle(
                    color = VinylGroove.copy(alpha = alpha),
                    radius = r,
                    center = vinylCenter,
                    style = Stroke(width = if (i % 5 == 0) 1.3f else 0.75f)
                )
            }

            // Tiny rotating cue marker tick near vinyl edge so motion is unmistakably readable
            drawLine(
                color = accentColor.copy(alpha = 0.85f),
                start = Offset(vinylCenter.x, vinylCenter.y - vinylRadius * 0.93f),
                end = Offset(vinylCenter.x, vinylCenter.y - vinylRadius * 0.79f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )

            // Center holographic album label art
            val labelRadius = vinylRadius * 0.34f
            if (deckId == DeckId.A) {
                drawDeckAPulseLabel(vinylCenter, labelRadius)
            } else {
                drawDeckBCrystalLabel(vinylCenter, labelRadius)
            }
        }

        // Fixed directional studio overhead vinyl specular sheen (stays fixed under lamp light)
        drawCircle(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.08f to Color.White.copy(alpha = 0.16f),
                    0.16f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.58f to Color.White.copy(alpha = 0.18f),
                    0.67f to Color.Transparent,
                    1.00f to Color.Transparent
                ),
                center = vinylCenter
            ),
            radius = vinylRadius * 0.96f,
            center = vinylCenter
        )

        // Crisp chrome rim border separating label from run-out groove
        drawCircle(
            color = accentColor.copy(alpha = 0.55f),
            radius = vinylRadius * 0.34f,
            center = vinylCenter,
            style = Stroke(width = 1.4f)
        )

        // Chrome center spindle peg
        drawCircle(
            color = ConsoleBackgroundDeep,
            radius = vinylRadius * 0.062f,
            center = vinylCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TextPrimary, MetallicMid),
                center = Offset(vinylCenter.x - 1.5f, vinylCenter.y - 1.5f),
                radius = vinylRadius * 0.05f
            ),
            radius = vinylRadius * 0.042f,
            center = vinylCenter
        )

        // Articulated top-right silver DJ tonearm tracking progressFraction
        drawTonearm(
            vinylCenter = vinylCenter,
            platterRadius = platterRadius,
            progressFraction = progressFraction.coerceIn(0f, 1f),
            isPlaying = isPlaying,
            accentColor = accentColor
        )
    }
}

private fun DrawScope.drawDeckAPulseLabel(center: Offset, radius: Float) {
    val clipCircle = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius,
                center.y - radius,
                center.x + radius,
                center.y + radius
            )
        )
    }
    clipPath(clipCircle) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonViolet, Color(0xFF1A0B3B), Color(0xFF0A0618)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        val waveA = Path().apply {
            moveTo(center.x - radius, center.y + radius * 0.18f)
            cubicTo(
                center.x - radius * 0.35f, center.y - radius * 0.65f,
                center.x + radius * 0.35f, center.y + radius * 0.55f,
                center.x + radius, center.y - radius * 0.12f
            )
        }
        val waveB = Path().apply {
            moveTo(center.x - radius, center.y - radius * 0.10f)
            cubicTo(
                center.x - radius * 0.28f, center.y + radius * 0.68f,
                center.x + radius * 0.32f, center.y - radius * 0.68f,
                center.x + radius, center.y + radius * 0.24f
            )
        }
        drawPath(waveA, color = NeonMagenta.copy(alpha = 0.45f), style = Stroke(radius * 0.24f, cap = StrokeCap.Round))
        drawPath(waveA, color = NeonPink, style = Stroke(radius * 0.08f, cap = StrokeCap.Round))
        drawPath(waveB, color = DeckACyan.copy(alpha = 0.42f), style = Stroke(radius * 0.20f, cap = StrokeCap.Round))
        drawPath(waveB, color = DeckACyan, style = Stroke(radius * 0.07f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawDeckBCrystalLabel(center: Offset, radius: Float) {
    val clipCircle = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius,
                center.y - radius,
                center.x + radius,
                center.y + radius
            )
        )
    }
    clipPath(clipCircle) {
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF6E9F8), Color(0xFFDDA7E8), Color(0xFF4A183E)),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            ),
            radius = radius,
            center = center
        )
        val facet = Path().apply {
            moveTo(center.x, center.y - radius * 0.72f)
            lineTo(center.x + radius * 0.62f, center.y - radius * 0.06f)
            lineTo(center.x + radius * 0.16f, center.y + radius * 0.68f)
            lineTo(center.x - radius * 0.58f, center.y + radius * 0.22f)
            close()
        }
        drawPath(
            path = facet,
            brush = Brush.linearGradient(
                colors = listOf(NeonMagenta, DeckBCrimson.copy(alpha = 0.85f), NeonViolet),
                start = Offset(center.x - radius * 0.5f, center.y - radius * 0.5f),
                end = Offset(center.x + radius * 0.5f, center.y + radius * 0.5f)
            )
        )
        drawPath(
            path = facet,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 1.6f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawTonearm(
    vinylCenter: Offset,
    platterRadius: Float,
    progressFraction: Float,
    isPlaying: Boolean,
    accentColor: Color
) {
    val pivot = Offset(
        x = (vinylCenter.x + platterRadius * 0.98f).coerceAtMost(size.width - platterRadius * 0.16f),
        y = (vinylCenter.y - platterRadius * 0.66f).coerceAtLeast(platterRadius * 0.24f)
    )
    val baseRadius = platterRadius * 0.165f

    // Gimbal mounting housing
    drawCircle(
        color = Color.Black.copy(alpha = 0.65f),
        radius = baseRadius * 1.1f,
        center = pivot.copy(y = pivot.y + 2f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MetallicLight, MetallicDark, ConsoleBorder),
            center = Offset(pivot.x - baseRadius * 0.25f, pivot.y - baseRadius * 0.25f),
            radius = baseRadius * 1.2f
        ),
        radius = baseRadius,
        center = pivot
    )
    drawCircle(
        color = ConsoleBackgroundDeep,
        radius = baseRadius * 0.48f,
        center = pivot
    )

    // Angle inward as playback tracks from outer groove toward inner label
    val sweepAngle = if (isPlaying) 8f + progressFraction * 16f else 3f + progressFraction * 16f

    rotate(degrees = sweepAngle, pivot = pivot) {
        val armLen = platterRadius * 1.18f
        val elbowY = pivot.y + armLen * 0.72f
        val tip = Offset(pivot.x - platterRadius * 0.22f, pivot.y + armLen)

        // Counterweight barrel behind pivot
        val cwW = baseRadius * 0.92f
        val cwH = baseRadius * 1.45f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(MetallicDark, MetallicLight, MetallicMid),
                startX = pivot.x - cwW / 2f,
                endX = pivot.x + cwW / 2f
            ),
            topLeft = Offset(pivot.x - cwW / 2f, pivot.y - cwH * 1.05f),
            size = Size(cwW, cwH),
            cornerRadius = CornerRadius(3f, 3f)
        )

        val shadowPath = Path().apply {
            moveTo(pivot.x - 3f, pivot.y + 3f)
            quadraticTo(pivot.x + platterRadius * 0.14f - 3f, elbowY + 3f, tip.x - 3f, tip.y + 3f)
        }
        drawPath(
            path = shadowPath,
            color = Color.Black.copy(alpha = 0.55f),
            style = Stroke(width = platterRadius * 0.068f, cap = StrokeCap.Round)
        )

        val armPath = Path().apply {
            moveTo(pivot.x, pivot.y)
            quadraticTo(pivot.x + platterRadius * 0.14f, elbowY, tip.x, tip.y)
        }
        drawPath(
            path = armPath,
            brush = Brush.verticalGradient(
                colors = listOf(MetallicLight, MetallicMid, MetallicLight),
                startY = pivot.y,
                endY = tip.y
            ),
            style = Stroke(width = platterRadius * 0.052f, cap = StrokeCap.Round)
        )

        // Headshell & finger cue lift
        val headAngleRad = (130.0 * PI / 180.0).toFloat()
        val headEnd = Offset(
            tip.x + cos(headAngleRad) * platterRadius * 0.24f,
            tip.y + sin(headAngleRad) * platterRadius * 0.24f
        )
        drawLine(
            color = MetallicDark,
            start = tip,
            end = headEnd,
            strokeWidth = platterRadius * 0.088f,
            cap = StrokeCap.Butt
        )
        drawLine(
            color = MetallicLight,
            start = tip,
            end = Offset(tip.x + platterRadius * 0.13f, tip.y + platterRadius * 0.06f),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )

        // Glowing needle cue LED
        if (isPlaying) {
            drawCircle(
                color = accentColor.copy(alpha = 0.5f),
                radius = 5.5f,
                center = headEnd
            )
        }
        drawCircle(
            color = if (isPlaying) accentColor else TextPrimary.copy(alpha = 0.65f),
            radius = 2.4f,
            center = headEnd
        )
    }
}
