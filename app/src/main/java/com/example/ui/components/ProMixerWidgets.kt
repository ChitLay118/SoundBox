package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.formatTimeMs
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleRecessedTrack
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MetallicMid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.VuGreen
import com.example.ui.theme.VuOff
import com.example.ui.theme.VuRed
import com.example.ui.theme.VuYellow
import com.example.ui.theme.WaveformUnplayed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val RgbCyan = Color(0xFF00E5FF)
private val RgbElectricPurple = Color(0xFF7C4DFF)
private val RgbNeonOrange = Color(0xFFFF3D00)
private val RgbEmerald = Color(0xFF00E676)

/**
 * Animated RGB neon NOVANEX brand badge for the top bar open space between the center
 * Screen switcher and far-right settings/fullscreen icons.
 */
@Composable
fun AnimatedNovanexRgbBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "novanex_rgb_transition")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "novanex_rgb_shift"
    )

    val palette = listOf(RgbCyan, RgbElectricPurple, RgbNeonOrange, RgbEmerald, RgbCyan)
    val phase = shift * 4f
    val borderBrush = Brush.horizontalGradient(
        colors = listOf(
            sampleRgbLoop(palette, phase),
            sampleRgbLoop(palette, phase + 1.2f),
            sampleRgbLoop(palette, phase + 2.4f),
            sampleRgbLoop(palette, phase + 3.6f)
        )
    )
    val textBrush = Brush.horizontalGradient(
        colors = listOf(
            sampleRgbLoop(palette, phase + 0.4f),
            sampleRgbLoop(palette, phase + 1.6f),
            sampleRgbLoop(palette, phase + 2.8f)
        )
    )

    val badgeShape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(badgeShape)
            .background(ConsoleBackgroundDeep.copy(alpha = 0.88f))
            .border(1.1.dp, borderBrush, badgeShape)
            .padding(horizontal = 10.dp)
            .testTag("novanex_rgb_badge"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.novanex_brand_label),
            style = TextStyle(
                brush = textBrush,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                letterSpacing = 2.0.sp
            ),
            maxLines = 1
        )
    }
}

private fun sampleRgbLoop(palette: List<Color>, t: Float): Color {
    val wrapped = ((t % 4f) + 4f) % 4f
    val idx = wrapped.toInt().coerceIn(0, 3)
    val frac = wrapped - idx
    val c1 = palette[idx]
    val c2 = palette[idx + 1]
    return Color(
        red = c1.red + (c2.red - c1.red) * frac,
        green = c1.green + (c2.green - c1.green) * frac,
        blue = c1.blue + (c2.blue - c1.blue) * frac,
        alpha = 1f
    )
}

/**
 * Swipeable compact track header reused across all 5 new DJ Mixer skins so horizontal
 * swipe left/right track switching and tap-to-open Music Library remain identical.
 */
@Composable
fun SwipeableSkinTrackHeader(
    deckId: DeckId,
    title: String?,
    isRemoteTrack: Boolean,
    isDownloadedOffline: Boolean,
    trackIndex: Int,
    libraryCount: Int,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    deckTag: String,
    onTapHeader: () -> Unit,
    onSwipeTrack: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hasVideoLoaded: Boolean = false,
    isVideoViewportVisible: Boolean = false,
    onOpenVideoPicker: (() -> Unit)? = null,
    onToggleVideoViewport: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 40.dp.toPx() }
    val maxOffsetPx = with(density) { 22.dp.toPx() }
    val latestOnSwipe by rememberUpdatedState(onSwipeTrack)
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val visualOffsetX by animateFloatAsState(
        targetValue = (rawDragX * 0.35f).coerceIn(-maxOffsetPx, maxOffsetPx),
        label = "skin_header_swipe_offset"
    )
    val swipingNext = rawDragX <= -thresholdPx * 0.55f
    val swipingPrev = rawDragX >= thresholdPx * 0.55f
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(29.dp)
            .clip(shape)
            .background(ConsoleBackgroundDeep.copy(alpha = 0.86f))
            .border(
                width = 1.dp,
                color = if (abs(rawDragX) >= thresholdPx) accent else ConsoleBorder,
                shape = shape
            )
            .clickable(onClick = onTapHeader)
            .pointerInput(deckId) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        rawDragX = 0f
                        crossedThreshold = false
                    },
                    onDragCancel = {
                        rawDragX = 0f
                        crossedThreshold = false
                    },
                    onDragEnd = {
                        val drag = rawDragX
                        rawDragX = 0f
                        crossedThreshold = false
                        if (drag <= -thresholdPx) latestOnSwipe(1)
                        else if (drag >= thresholdPx) latestOnSwipe(-1)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        rawDragX += dragAmount
                        val nowCrossed = abs(rawDragX) >= thresholdPx
                        if (nowCrossed && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!nowCrossed) {
                            crossedThreshold = false
                        }
                    }
                )
            }
            .padding(horizontal = 6.dp)
            .testTag("${deckTag}_track_header"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(visualOffsetX.roundToInt(), 0) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(0.8.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = deckId.name,
                    color = accent,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                )
            }
            if (libraryCount > 1) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = null,
                    tint = if (swipingPrev) accent else TextMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = when {
                    swipingNext && libraryCount > 0 -> stringResource(R.string.next_track_hint)
                    swipingPrev && libraryCount > 0 -> stringResource(R.string.prev_track_hint)
                    !title.isNullOrBlank() -> title
                    else -> stringResource(R.string.no_song_loaded)
                },
                color = when {
                    swipingNext || swipingPrev -> accent
                    !title.isNullOrBlank() -> TextPrimary
                    else -> TextMuted
                },
                fontFamily = UiFontFamily,
                fontWeight = if (!title.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (libraryCount > 1) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = if (swipingNext) accent else TextMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(12.dp)
                )
            }
            if (isRemoteTrack && !swipingNext && !swipingPrev) {
                val badgeColor = if (isDownloadedOffline) VuGreen else FilterAmber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(0.6.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = if (isDownloadedOffline) "OFF" else "NET",
                        color = badgeColor,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp
                    )
                }
            }
            if (trackIndex >= 0 && libraryCount > 1 && !hasVideoLoaded) {
                Text(
                    text = "${trackIndex + 1}/$libraryCount",
                    color = TextMuted,
                    fontFamily = MonoFontFamily,
                    fontSize = 8.sp
                )
            }
            if (hasVideoLoaded && onToggleVideoViewport != null) {
                Box(
                    modifier = Modifier
                        .height(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isVideoViewportVisible) accent.copy(alpha = 0.24f) else ConsoleControlSurface)
                        .border(0.7.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .clickable(onClick = onToggleVideoViewport)
                        .padding(horizontal = 3.5.dp)
                        .testTag("${deckTag}_header_mode_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (isVideoViewportVisible) Icons.Filled.Audiotrack else Icons.Filled.Videocam,
                            contentDescription = stringResource(
                                if (isVideoViewportVisible) R.string.switch_to_audio_mode_desc
                                else R.string.switch_to_video_view_desc
                            ),
                            tint = accent,
                            modifier = Modifier.size(9.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isVideoViewportVisible) R.string.audio_mode_short
                                else R.string.video_mode_short
                            ),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.5.sp
                        )
                    }
                }
            }
            if (onOpenVideoPicker != null) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (hasVideoLoaded) accent.copy(alpha = 0.16f) else ConsoleControlSurface)
                        .border(0.7.dp, if (hasVideoLoaded) accent else ConsoleBorder, RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenVideoPicker)
                        .testTag("${deckTag}_header_video_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.OndemandVideo,
                        contentDescription = stringResource(R.string.pick_video_youtube_desc),
                        tint = if (hasVideoLoaded) accent else TextSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = "${formatTimeMs(positionMs)}/${formatTimeMs(durationMs)}",
                color = if (title != null) TextSecondary else TextMuted,
                fontFamily = MonoFontFamily,
                fontSize = 9.sp
            )
        }
    }
}

/**
 * Interactive vertical LED-lit strip fader with glowing multi-segment LED ladder beside the
 * recessed channel slot, calibration ticks, metallic thumb cap, and double-tap reset.
 */
@Composable
fun LedStripFader(
    value: Float,
    defaultValue: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    primaryLabel: String,
    secondaryLabel: String? = null,
    isBipolar: Boolean = false,
    accessibilityLabel: String,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = primaryLabel,
            color = if (abs(clamped - defaultValue) > 0.03f) accentColor else TextPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            lineHeight = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!secondaryLabel.isNullOrBlank()) {
            Text(
                text = secondaryLabel,
                color = TextSecondary,
                fontSize = 6.5.sp,
                lineHeight = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { contentDescription = accessibilityLabel }
                .pointerInput(defaultValue) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnChange(defaultValue)
                        }
                    )
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pad = (size.height * 0.08f).coerceAtLeast(8f)
                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                        fun push(y: Float) {
                            val norm = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
                            latestOnChange(norm)
                        }
                        down.consume()
                        push(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            push(change.position.y)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val capH = (h * 0.11f).coerceIn(11f, 18f)
            val capW = (w * 0.56f).coerceIn(14f, 28f)
            val padY = capH * 0.6f
            val trackTop = padY
            val trackBottom = h - padY
            val trackH = (trackBottom - trackTop).coerceAtLeast(8f)

            val trackCenterX = w * 0.38f
            val ladderX = w * 0.72f
            val ladderW = (w * 0.22f).coerceIn(4f, 8f)

            // Ticks on left side of slot
            val tickCount = 8
            for (i in 0..tickCount) {
                val ty = trackTop + trackH * i / tickCount
                val isMid = i == tickCount / 2
                drawLine(
                    color = if (isMid) TextSecondary else ConsoleBorder,
                    start = Offset(trackCenterX - capW * 0.52f, ty),
                    end = Offset(trackCenterX - 3f, ty),
                    strokeWidth = if (isMid) 1.4f else 0.8f
                )
            }

            // Recessed track slot
            val slotW = (w * 0.10f).coerceIn(3f, 5f)
            drawRoundRect(
                color = ConsoleRecessedTrack,
                topLeft = Offset(trackCenterX - slotW / 2f, trackTop),
                size = Size(slotW, trackH),
                cornerRadius = CornerRadius(slotW / 2f, slotW / 2f)
            )

            val thumbY = trackBottom - clamped * trackH
            val midY = trackBottom - 0.5f * trackH

            // Active neon bar inside track
            if (isBipolar) {
                drawLine(
                    color = accentColor,
                    start = Offset(trackCenterX, midY),
                    end = Offset(trackCenterX, thumbY),
                    strokeWidth = slotW * 0.65f,
                    cap = StrokeCap.Round
                )
            } else if (clamped > 0.01f) {
                drawLine(
                    color = accentColor,
                    start = Offset(trackCenterX, trackBottom),
                    end = Offset(trackCenterX, thumbY),
                    strokeWidth = slotW * 0.65f,
                    cap = StrokeCap.Round
                )
            }

            // Glowing LED ladder beside fader
            val segments = 12
            val segGap = 2f
            val segH = ((trackH - segGap * (segments - 1)) / segments).coerceAtLeast(2f)
            val litCount = (clamped * segments).roundToInt()
            for (i in 0 until segments) {
                val segTop = trackBottom - (i + 1) * segH - i * segGap
                val isLit = if (isBipolar) {
                    val midIdx = segments / 2
                    val targetIdx = (clamped * (segments - 1)).roundToInt()
                    if (targetIdx >= midIdx) i in midIdx..targetIdx else i in targetIdx..midIdx
                } else {
                    i < litCount
                }
                val segColor = when {
                    !isLit -> VuOff
                    !isBipolar && i >= segments - 2 -> FilterAmber
                    else -> accentColor
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(ladderX, segTop),
                    size = Size(ladderW, segH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }

            // Metallic thumb cap
            val left = trackCenterX - capW / 2f
            val top = thumbY - capH / 2f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.7f),
                topLeft = Offset(left, top + 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(3.5f, 3.5f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(MetallicLight, MetallicMid, MetallicDark, MetallicLight.copy(alpha = 0.7f)),
                    startY = top,
                    endY = top + capH
                ),
                topLeft = Offset(left, top),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(3.5f, 3.5f)
            )
            drawLine(
                color = accentColor,
                start = Offset(left + 2.5f, thumbY),
                end = Offset(left + capW - 2.5f, thumbY),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Vertical Pitch/Tempo slider (-0.16f bottom -> +0.16f top) with 0% center detent and double-tap reset.
 */
@Composable
fun VerticalPitchSlider(
    pitchPercent: Float,
    onPitchChange: (Float) -> Unit,
    accentColor: Color,
    maxPercentLabel: String = "16%",
    accessibilityLabel: String = "Pitch Tempo Slider",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onPitchChange)
    val norm = ((pitchPercent.coerceIn(-0.16f, 0.16f) / 0.16f) + 1f) * 0.5f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PITCH",
            color = TextSecondary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp
        )
        Text(
            text = "+$maxPercentLabel",
            color = TextMuted,
            fontFamily = MonoFontFamily,
            fontSize = 6.5.sp
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
                        val pad = (size.height * 0.08f).coerceAtLeast(8f)
                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                        fun push(y: Float) {
                            val n = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
                            val p = (n * 2f - 1f) * 0.16f
                            latestOnChange(if (abs(p) < 0.004f) 0f else p)
                        }
                        down.consume()
                        push(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            push(change.position.y)
                        }
                    }
                }
        ) {
            val cx = size.width / 2f
            val h = size.height
            val capH = (h * 0.11f).coerceIn(11f, 18f)
            val capW = (size.width * 0.72f).coerceIn(16f, 28f)
            val topPad = capH * 0.6f
            val bottomPad = h - capH * 0.6f
            val trackH = (bottomPad - topPad).coerceAtLeast(8f)

            val ticks = 10
            for (i in 0..ticks) {
                val ty = topPad + trackH * i / ticks
                val isCenter = i == ticks / 2
                drawLine(
                    color = if (isCenter) accentColor else ConsoleBorder,
                    start = Offset(cx - capW * 0.55f, ty),
                    end = Offset(cx - 4f, ty),
                    strokeWidth = if (isCenter) 1.6f else 0.8f
                )
                drawLine(
                    color = if (isCenter) accentColor else ConsoleBorder,
                    start = Offset(cx + 4f, ty),
                    end = Offset(cx + capW * 0.55f, ty),
                    strokeWidth = if (isCenter) 1.6f else 0.8f
                )
            }

            drawRoundRect(
                color = ConsoleRecessedTrack,
                topLeft = Offset(cx - 2.5f, topPad),
                size = Size(5f, trackH),
                cornerRadius = CornerRadius(2.5f, 2.5f)
            )
            val midY = topPad + trackH * 0.5f
            val thumbY = bottomPad - norm * trackH
            if (abs(norm - 0.5f) > 0.02f) {
                drawLine(
                    color = accentColor,
                    start = Offset(cx, midY),
                    end = Offset(cx, thumbY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            val left = cx - capW / 2f
            val top = thumbY - capH / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(MetallicLight, MetallicMid, MetallicDark)),
                topLeft = Offset(left, top),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(3.5f, 3.5f)
            )
            drawLine(
                color = if (abs(pitchPercent) < 0.005f) TextPrimary else accentColor,
                start = Offset(left + 3f, thumbY),
                end = Offset(left + capW - 3f, thumbY),
                strokeWidth = 1.6f
            )
        }
        val pctVal = (pitchPercent * 100f).roundToInt()
        Text(
            text = if (pctVal > 0) "+$pctVal%" else "$pctVal%",
            color = if (pctVal == 0) TextMuted else accentColor,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp
        )
    }
}

/**
 * Dual-layer pro-DJ waveform + live FFT spectrum analyzer bar strip.
 * Touch-seekable horizontally across track duration.
 */
@Composable
fun DualLayerSpectrumWaveform(
    waveform: List<Float>,
    hasTrack: Boolean,
    progressFraction: Float,
    isPlaying: Boolean,
    vuLevel: Float,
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
    var pulsePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    pulsePhase = (pulsePhase + dt * 6.2f) % (2f * PI.toFloat())
                }
                lastNs = ns
            }
        }
    }

    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(ConsoleBackgroundDeep)
            .border(1.dp, ConsoleBorder, shape)
            .semantics { contentDescription = "$deckLabel spectrum and waveform" }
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
                        latestOnSeek((x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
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
            val waveBottom = h * 0.60f
            val waveMidY = waveBottom * 0.50f
            val specTop = h * 0.64f
            val specBottom = h - 2f
            val specH = (specBottom - specTop).coerceAtLeast(4f)

            // Studio grid
            drawLine(ConsoleBorderSubtle, Offset(0f, waveBottom), Offset(w, waveBottom), strokeWidth = 0.8f)
            for (i in 1..15) {
                val gx = w * i / 16f
                drawLine(ConsoleBorderSubtle.copy(alpha = 0.35f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 0.6f)
            }

            if (hasTrack && waveform.isNotEmpty()) {
                val progress = progressFraction.coerceIn(0f, 1f)
                val playheadX = progress * w
                if (isLoopActive && loopEndFraction > loopStartFraction) {
                    val lx1 = loopStartFraction * w
                    val lx2 = loopEndFraction * w
                    drawRect(FilterAmber.copy(alpha = 0.2f), Offset(lx1, 0f), Size((lx2 - lx1).coerceAtLeast(2f), waveBottom))
                }

                val barCount = waveform.size
                val slotW = w / barCount
                val barW = (slotW * 0.65f).coerceAtLeast(1.4f)
                val maxHalf = waveBottom * 0.42f
                for (i in 0 until barCount) {
                    val amp = waveform[i].coerceIn(0.08f, 1f)
                    val halfH = (amp * maxHalf).coerceAtLeast(1.8f)
                    val bx = i * slotW
                    val played = bx <= playheadX
                    drawRoundRect(
                        color = if (played) accentColor else WaveformUnplayed.copy(alpha = 0.72f),
                        topLeft = Offset(bx, waveMidY - halfH),
                        size = Size(barW, halfH * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Bottom FFT spectrum analyzer bars reacting live to track + VU
                val bins = 36
                val binSlot = w / bins
                val binW = (binSlot * 0.68f).coerceAtLeast(2f)
                val energy = if (isPlaying) (0.35f + vuLevel * 0.75f).coerceIn(0.25f, 1.15f) else 0.18f
                for (b in 0 until bins) {
                    val wfIdx = ((b.toFloat() / bins) * waveform.size).toInt().coerceIn(0, waveform.lastIndex)
                    val waveSample = waveform[wfIdx]
                    val mod = 0.55f + 0.45f * abs(sin(pulsePhase + b * 0.48f))
                    val barAmp = (waveSample * mod * energy).coerceIn(0.08f, 1f)
                    val bh = (barAmp * specH).coerceAtLeast(2f)
                    drawRoundRect(
                        color = accentColor.copy(alpha = if (isPlaying) 0.88f else 0.38f),
                        topLeft = Offset(b * binSlot + (binSlot - binW) * 0.5f, specBottom - bh),
                        size = Size(binW, bh),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }

                drawLine(Color.White, Offset(playheadX, 0f), Offset(playheadX, h), strokeWidth = 1.8f)
            }
        }

        if (!hasTrack) {
            Text(
                text = stringResource(R.string.swipe_track_hint),
                color = TextMuted,
                fontFamily = UiFontFamily,
                fontSize = 9.5.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

/**
 * Flowing multi-strand neon sine wave banner for Skin 5 (Cyber Wave Dual-Deck).
 */
@Composable
fun GlowingSineWaveBanner(
    isPlayingA: Boolean,
    isPlayingB: Boolean,
    vuA: Float,
    vuB: Float,
    waveformA: List<Float>,
    waveformB: List<Float>,
    progressA: Float,
    progressB: Float,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlayingA, isPlayingB) {
        if (!isPlayingA && !isPlayingB) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    phase = (phase + dt * 3.8f) % (2f * PI.toFloat())
                }
                lastNs = ns
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .background(ConsoleBackgroundDeep)
    ) {
        val w = size.width
        val h = size.height
        val halfW = w * 0.5f
        val sineHeight = h * 0.48f
        val sineCenterY = sineHeight * 0.5f
        val waveTop = h * 0.52f
        val waveMidY = waveTop + (h - waveTop) * 0.5f

        fun drawSineStrands(startX: Float, endX: Float, color: Color, ampScale: Float, dir: Float) {
            val steps = 42
            val span = endX - startX
            for (strand in 0..3) {
                val path = Path()
                val alpha = 0.92f - strand * 0.20f
                val freq = 3.2f + strand * 0.55f
                val amp = (sineHeight * 0.36f * ampScale) * (1f - strand * 0.16f)
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = startX + t * span
                    val envelope = sin(t * PI).toFloat()
                    val y = sineCenterY + sin(t * freq * PI.toFloat() + phase * dir + strand * 0.6f) * amp * envelope
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color.copy(alpha = alpha),
                    style = Stroke(width = if (strand == 0) 2.2f else 1.1f, cap = StrokeCap.Round)
                )
            }
        }

        drawSineStrands(4f, halfW - 6f, DeckACyan, (0.35f + vuA * 0.85f).coerceIn(0.35f, 1.15f), -1f)
        drawSineStrands(halfW + 6f, w - 4f, DeckBCrimson, (0.35f + vuB * 0.85f).coerceIn(0.35f, 1.15f), 1f)

        // Detailed parallel waveforms below sine strands
        fun drawSideWave(startX: Float, endX: Float, wf: List<Float>, prog: Float, color: Color) {
            val span = endX - startX
            val playX = startX + prog.coerceIn(0f, 1f) * span
            val count = if (wf.isNotEmpty()) wf.size else 48
            val slot = span / count
            val bw = (slot * 0.62f).coerceAtLeast(1.2f)
            val maxHalf = (h - waveTop) * 0.42f
            for (i in 0 until count) {
                val amp = if (wf.isNotEmpty()) wf[i].coerceIn(0.08f, 1f) else 0.16f
                val bx = startX + i * slot
                val hh = (amp * maxHalf).coerceAtLeast(1.5f)
                drawRoundRect(
                    color = if (bx <= playX) color else WaveformUnplayed.copy(alpha = 0.65f),
                    topLeft = Offset(bx, waveMidY - hh),
                    size = Size(bw, hh * 2f),
                    cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                )
            }
            drawLine(Color.White, Offset(playX, waveTop), Offset(playX, h), strokeWidth = 1.6f)
        }

        drawSideWave(4f, halfW - 4f, waveformA, progressA, DeckACyan)
        drawSideWave(halfW + 4f, w - 4f, waveformB, progressB, DeckBCrimson)
        drawLine(ConsoleBorder, Offset(halfW, 0f), Offset(halfW, h), strokeWidth = 1f)
    }
}

/**
 * Glowing neon digital jog wheel with rotating arc, inner pulse/BPM ring, and scratch gestures.
 */
@Composable
fun GlowingNeonJogWheel(
    deckId: DeckId,
    isPlaying: Boolean,
    isScratching: Boolean,
    progressFraction: Float,
    effectiveBpm: Float,
    accentColor: Color,
    centerPrimaryText: String,
    centerSecondaryText: String,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    val latestOnStart by rememberUpdatedState(onScratchStart)
    val latestOnDelta by rememberUpdatedState(onScratchDelta)
    val latestOnEnd by rememberUpdatedState(onScratchEnd)

    LaunchedEffect(isPlaying, isScratching, effectiveBpm) {
        if (!isPlaying || isScratching) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    val degPerSec = 200f * (effectiveBpm / 128f).coerceIn(0.5f, 1.8f)
                    rotationDeg = (rotationDeg + degPerSec * dt) % 360f
                }
                lastNs = ns
            }
        }
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = "Deck ${deckId.name} glowing neon jog wheel" }
            .pointerInput(deckId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var prevAngle = atan2(down.position.y - cy, down.position.x - cx) * (180f / PI.toFloat())
                    latestOnStart()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val angle = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                            var delta = angle - prevAngle
                            if (delta > 180f) delta -= 360f
                            if (delta < -180f) delta += 360f
                            prevAngle = angle
                            rotationDeg = (rotationDeg + delta) % 360f
                            latestOnDelta(delta)
                        }
                    } finally {
                        latestOnEnd()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = side * 0.46f
            val midR = side * 0.36f
            val innerR = side * 0.25f

            // Ambient glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = if (isPlaying) 0.24f else 0.12f), Color.Transparent),
                    center = center,
                    radius = side * 0.50f
                ),
                radius = side * 0.50f,
                center = center
            )

            // Outer recessed metallic ring
            drawCircle(color = ConsoleBackgroundDeep, radius = outerR, center = center)
            drawCircle(
                color = if (isScratching) FilterAmber else accentColor.copy(alpha = 0.65f),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.4f)
            )

            // Progress arc
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = progressFraction.coerceIn(0f, 1f) * 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerR * 0.90f, center.y - outerR * 0.90f),
                size = Size(outerR * 1.80f, outerR * 1.80f),
                style = Stroke(width = (side * 0.038f).coerceAtLeast(3f), cap = StrokeCap.Round)
            )

            // Rotating radial spokes & platter marker
            rotate(degrees = rotationDeg, pivot = center) {
                for (i in 0 until 24) {
                    val rad = (i * 15.0 * PI / 180.0).toFloat()
                    val r1 = midR * 0.92f
                    val r2 = outerR * 0.82f
                    drawLine(
                        color = if (i % 6 == 0) accentColor else ConsoleBorder,
                        start = Offset(center.x + cos(rad) * r1, center.y + sin(rad) * r1),
                        end = Offset(center.x + cos(rad) * r2, center.y + sin(rad) * r2),
                        strokeWidth = if (i % 6 == 0) 2.2f else 1f
                    )
                }
                // Bright strobe needle on top of platter
                drawLine(
                    color = Color.White,
                    start = Offset(center.x, center.y - innerR * 1.05f),
                    end = Offset(center.x, center.y - outerR * 0.84f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }

            // Inner hub screen
            drawCircle(color = ConsoleDeckSurface, radius = innerR, center = center)
            drawCircle(color = accentColor.copy(alpha = 0.55f), radius = innerR, center = center, style = Stroke(width = 1.4f))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerPrimaryText,
                color = accentColor,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
            Text(
                text = centerSecondaryText,
                color = TextSecondary,
                fontFamily = MonoFontFamily,
                fontSize = 7.5.sp
            )
        }
    }
}

/**
 * Curved concave horizontal crossfader (-1f Deck A left .. +1f Deck B right) used in Skins 5 & 6.
 */
@Composable
fun CurvedArcCrossfader(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(-1f, 1f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("A", color = DeckACyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics { contentDescription = "Curved arc crossfader" }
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
                        val capHalf = 14f
                        val usable = (size.width - capHalf * 2f).coerceAtLeast(1f)
                        fun push(x: Float) {
                            val norm = ((x - capHalf) / usable).coerceIn(0f, 1f)
                            latestOnChange(norm * 2f - 1f)
                        }
                        down.consume()
                        push(down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            push(change.position.x)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padX = 16f
            val startX = padX
            val endX = w - padX
            val baseY = h * 0.34f
            val sagY = h * 0.78f

            fun arcY(t: Float): Float {
                val u = 1f - t
                return u * u * baseY + 2f * u * t * sagY + t * t * baseY
            }

            fun arcX(t: Float): Float = startX + t * (endX - startX)

            // Calibration radial ticks along arc
            for (i in 0..12) {
                val t = i / 12f
                val x = arcX(t)
                val y = arcY(t)
                val isCenter = i == 6
                drawLine(
                    color = when {
                        isCenter -> TextPrimary
                        i == 0 -> DeckACyan
                        i == 12 -> DeckBCrimson
                        else -> ConsoleBorder
                    },
                    start = Offset(x, y - if (isCenter) 9f else 5f),
                    end = Offset(x, y + if (isCenter) 9f else 5f),
                    strokeWidth = if (isCenter) 1.8f else 1f
                )
            }

            // Curved track path
            val trackPath = Path().apply {
                moveTo(startX, baseY)
                quadraticTo(w * 0.5f, sagY, endX, baseY)
            }
            drawPath(trackPath, color = ConsoleRecessedTrack, style = Stroke(width = 7f, cap = StrokeCap.Round))

            val tNorm = ((clamped + 1f) * 0.5f).coerceIn(0f, 1f)
            val thumbX = arcX(tNorm)
            val thumbY = arcY(tNorm)
            val midX = arcX(0.5f)
            val midY = arcY(0.5f)

            if (abs(clamped) > 0.03f) {
                val glowColor = if (clamped < 0f) DeckACyan else DeckBCrimson
                val subPath = Path().apply {
                    moveTo(midX, midY)
                    val steps = 12
                    for (s in 1..steps) {
                        val st = 0.5f + (tNorm - 0.5f) * (s.toFloat() / steps)
                        lineTo(arcX(st), arcY(st))
                    }
                }
                drawPath(subPath, color = glowColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            }

            // Metallic thumb cap along curve
            val capW = 16f
            val capH = (h * 0.62f).coerceIn(18f, 28f)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(MetallicMid, MetallicLight, MetallicDark, MetallicLight, MetallicMid)),
                topLeft = Offset(thumbX - capW * 0.5f, thumbY - capH * 0.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawLine(
                color = ConsoleBackgroundDeep,
                start = Offset(thumbX, thumbY - capH * 0.36f),
                end = Offset(thumbX, thumbY + capH * 0.36f),
                strokeWidth = 2f
            )
        }
        Text("B", color = DeckBCrimson, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

/**
 * Tactile glowing performance pad button (`HOT CUE`, `LOOP`, `ROLL`, `SAMPLER`, `FX1..4`, etc.).
 */
@Composable
fun TactilePerformancePad(
    label: String,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (active) accentColor.copy(alpha = 0.25f) else ConsoleControlSurface.copy(alpha = 0.85f)
            )
            .border(
                width = 1.dp,
                color = if (active) accentColor else accentColor.copy(alpha = 0.42f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.White else accentColor.copy(alpha = 0.92f),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared Play/Pause, CUE, SYNC, and Loop - N + compact buttons for Skins 2–6.
 */
@Composable
fun SkinTransportRow(
    isPlaying: Boolean,
    isSynced: Boolean,
    loopBeats: Int,
    isLoopActive: Boolean,
    accentColor: Color,
    deckTag: String,
    showLoopControls: Boolean,
    onPlayPause: () -> Unit,
    onCue: () -> Unit,
    onSync: () -> Unit,
    onStepLoop: (Int) -> Unit,
    onToggleLoop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val playShape = RoundedCornerShape(7.dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(playShape)
                .background(
                    if (isPlaying) Brush.verticalGradient(listOf(accentColor, accentColor.copy(alpha = 0.78f)))
                    else Brush.verticalGradient(listOf(ConsoleControlSurface, ConsoleBackgroundDeep))
                )
                .border(1.1.dp, accentColor.copy(alpha = 0.8f), playShape)
                .clickable(onClick = onPlayPause)
                .testTag("${deckTag}_play_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.pause_desc else R.string.play_desc),
                tint = if (isPlaying) ConsoleBackgroundDeep else accentColor,
                modifier = Modifier.size(19.dp)
            )
        }

        val cueShape = RoundedCornerShape(7.dp)
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(cueShape)
                .background(FilterAmber.copy(alpha = 0.16f))
                .border(1.dp, FilterAmber.copy(alpha = 0.8f), cueShape)
                .clickable(onClick = onCue)
                .testTag("${deckTag}_cue_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "CUE",
                color = FilterAmber,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }

        val syncShape = RoundedCornerShape(7.dp)
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(syncShape)
                .background(if (isSynced) accentColor.copy(alpha = 0.24f) else ConsoleControlSurface)
                .border(1.dp, if (isSynced) accentColor else ConsoleBorder, syncShape)
                .clickable(onClick = onSync)
                .testTag("${deckTag}_sync_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SYNC",
                color = if (isSynced) accentColor else TextSecondary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp
            )
        }

        if (showLoopControls) {
            val loopShape = RoundedCornerShape(7.dp)
            Row(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
                    .clip(loopShape)
                    .background(if (isLoopActive) accentColor.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(1.dp, if (isLoopActive) accentColor else ConsoleBorder, loopShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onStepLoop(-1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.loop_decrease_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onToggleLoop),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$loopBeats",
                        color = if (isLoopActive) accentColor else TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onStepLoop(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.loop_increase_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

/**
 * Dual stereo tall LED VU meters with optional center dB calibration scale (`CLIP` to `-inf`).
 */
@Composable
fun ProDualVuMeterBlock(
    levelA: Float,
    peakA: Float,
    levelB: Float,
    peakB: Float,
    showDbScale: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LedVuMeter(level = levelA, peak = peakA, segments = 16, modifier = Modifier.width(6.dp).fillMaxHeight())
        if (showDbScale) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf("CLIP", "+12", "+4", "0", "-8", "-18", "-inf").forEach { db ->
                    Text(
                        text = db,
                        color = if (db == "CLIP") VuRed else TextMuted,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        lineHeight = 7.sp
                    )
                }
            }
        }
        LedVuMeter(level = levelB, peak = peakB, segments = 16, modifier = Modifier.width(6.dp).fillMaxHeight())
    }
}
