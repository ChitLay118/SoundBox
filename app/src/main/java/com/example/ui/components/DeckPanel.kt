package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckUiState
import com.example.model.FxType
import com.example.model.formatTimeMs
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure local-audio DJ Deck panel (mirrored layout for Deck A cyan and Deck B orange-red).
 * Supports horizontal swipe left/right across the top track header to jump Next/Previous in
 * the device music library, tap-to-open song picker, waveform seeking, 2D XY FX pad, rotating
 * scratchable vinyl turntable, FX selector dropdown, beat-loop controls, and Play/Pause.
 */
@Composable
fun DeckPanel(
    deck: DeckUiState,
    exoPlayer: ExoPlayer,
    libraryCount: Int,
    effectiveBpm: Float,
    onOpenTrackPicker: () -> Unit,
    onOpenVideoPicker: () -> Unit,
    onToggleVideoViewport: () -> Unit,
    onSwipeTrack: (Int) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    onXyMove: (Float, Float) -> Unit,
    onXyRelease: () -> Unit,
    onToggleShiftLock: () -> Unit,
    onSelectFx: (FxType) -> Unit,
    onStepLoopBeats: (Int) -> Unit,
    onToggleLoop: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDeckA = deck.deckId == DeckId.A
    val accent = if (isDeckA) DeckACyan else DeckBCrimson
    val deckTag = if (isDeckA) "deck_a" else "deck_b"
    val deckLabel = if (isDeckA) "Deck A" else "Deck B"

    val panelShape = RoundedCornerShape(10.dp)
    val panelBorder = if (deck.isPlaying) accent.copy(alpha = 0.58f) else ConsoleBorder

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(panelShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(ConsoleElevatedCard, ConsoleDeckSurface)
                )
            )
            .border(1.dp, panelBorder, panelShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Swipeable Track Header (Left = Song title, Right = Elapsed / Total time)
        SwipeableTrackHeader(
            deckId = deck.deckId,
            title = deck.track?.title,
            isRemoteTrack = deck.track?.isRemote == true,
            isDownloadedOffline = deck.track?.isDownloadedOffline == true,
            hasVideoLoaded = deck.hasVideoLoaded,
            isVideoViewportVisible = deck.showEmbeddedVideo,
            trackIndex = deck.trackIndex,
            libraryCount = libraryCount,
            positionMs = deck.positionMs,
            durationMs = deck.durationMs,
            accent = accent,
            deckTag = deckTag,
            onTapHeader = onOpenTrackPicker,
            onOpenVideoPicker = onOpenVideoPicker,
            onToggleVideoViewport = onToggleVideoViewport,
            onSwipeTrack = onSwipeTrack
        )

        // 2. Interactive Horizontal Waveform Seek Bar
        val loopStartFrac = if (deck.durationMs > 0L) {
            (deck.loopStartMs.toFloat() / deck.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val loopEndFrac = if (deck.durationMs > 0L) {
            (deck.loopEndMs.toFloat() / deck.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        WaveformBar(
            waveform = deck.track?.waveform.orEmpty(),
            hasTrack = deck.track != null,
            progressFraction = deck.progressFraction,
            isLoopActive = deck.isLoopActive,
            loopStartFraction = loopStartFrac,
            loopEndFraction = loopEndFrac,
            accentColor = accent,
            deckLabel = deckLabel,
            onSeekFraction = onSeekFraction,
            onEmptyTap = onOpenTrackPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("${deckTag}_waveform_bar")
        )

        // 3. Main Symmetrical Deck Body: Outer 2D XY FX Pad + Inner Rotating Vinyl Turntable
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDeckA) {
                XyFxPad(
                    x = deck.xyX,
                    y = deck.xyY,
                    selectedFx = deck.selectedFx,
                    isShiftLocked = deck.isShiftLocked,
                    accentColor = accent,
                    deckLabel = deckLabel,
                    onMove = onXyMove,
                    onRelease = onXyRelease,
                    modifier = Modifier
                        .weight(0.41f)
                        .fillMaxHeight()
                        .testTag("${deckTag}_xy_pad")
                )
                Box(
                    modifier = Modifier
                        .weight(0.59f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    if (deck.showEmbeddedVideo) {
                        EmbeddedDeckVideoPlayer(
                            deck = deck,
                            exoPlayer = exoPlayer,
                            onOpenVideoPicker = onOpenVideoPicker,
                            onSwitchToAudioMode = onToggleVideoViewport,
                            onTogglePlayPause = onTogglePlayPause,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        VinylTurntable(
                            deckId = deck.deckId,
                            isPlaying = deck.isPlaying,
                            isScratching = deck.isScratching,
                            progressFraction = deck.progressFraction,
                            effectiveBpm = effectiveBpm,
                            accentColor = accent,
                            onScratchStart = onScratchStart,
                            onScratchDelta = onScratchDelta,
                            onScratchEnd = onScratchEnd,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("${deckTag}_turntable")
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(0.59f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    if (deck.showEmbeddedVideo) {
                        EmbeddedDeckVideoPlayer(
                            deck = deck,
                            exoPlayer = exoPlayer,
                            onOpenVideoPicker = onOpenVideoPicker,
                            onSwitchToAudioMode = onToggleVideoViewport,
                            onTogglePlayPause = onTogglePlayPause,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        VinylTurntable(
                            deckId = deck.deckId,
                            isPlaying = deck.isPlaying,
                            isScratching = deck.isScratching,
                            progressFraction = deck.progressFraction,
                            effectiveBpm = effectiveBpm,
                            accentColor = accent,
                            onScratchStart = onScratchStart,
                            onScratchDelta = onScratchDelta,
                            onScratchEnd = onScratchEnd,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("${deckTag}_turntable")
                        )
                    }
                }
                XyFxPad(
                    x = deck.xyX,
                    y = deck.xyY,
                    selectedFx = deck.selectedFx,
                    isShiftLocked = deck.isShiftLocked,
                    accentColor = accent,
                    deckLabel = deckLabel,
                    onMove = onXyMove,
                    onRelease = onXyRelease,
                    modifier = Modifier
                        .weight(0.41f)
                        .fillMaxHeight()
                        .testTag("${deckTag}_xy_pad")
                )
            }
        }

        // 4. Bottom Mirrored Transport & FX Control Bar
        DeckTransportBar(
            isDeckA = isDeckA,
            isPlaying = deck.isPlaying,
            isShiftLocked = deck.isShiftLocked,
            selectedFx = deck.selectedFx,
            loopBeats = deck.loopBeats,
            isLoopActive = deck.isLoopActive,
            accent = accent,
            deckTag = deckTag,
            onToggleShiftLock = onToggleShiftLock,
            onSelectFx = onSelectFx,
            onStepLoopBeats = onStepLoopBeats,
            onToggleLoop = onToggleLoop,
            onTogglePlayPause = onTogglePlayPause
        )
    }
}

@Composable
private fun SwipeableTrackHeader(
    deckId: DeckId,
    title: String?,
    isRemoteTrack: Boolean,
    isDownloadedOffline: Boolean,
    hasVideoLoaded: Boolean,
    isVideoViewportVisible: Boolean,
    trackIndex: Int,
    libraryCount: Int,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    deckTag: String,
    onTapHeader: () -> Unit,
    onOpenVideoPicker: () -> Unit,
    onToggleVideoViewport: () -> Unit,
    onSwipeTrack: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 44.dp.toPx() }
    val maxOffsetPx = with(density) { 26.dp.toPx() }

    val latestOnSwipe by rememberUpdatedState(onSwipeTrack)
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val visualOffsetX by animateFloatAsState(
        targetValue = (rawDragX * 0.35f).coerceIn(-maxOffsetPx, maxOffsetPx),
        label = "deck_header_swipe_offset"
    )

    val swipingNext = rawDragX <= -thresholdPx * 0.55f
    val swipingPrev = rawDragX >= thresholdPx * 0.55f
    val headerShape = RoundedCornerShape(7.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(headerShape)
            .background(ConsoleBackgroundDeep.copy(alpha = 0.78f))
            .border(
                width = 1.dp,
                color = if (abs(rawDragX) >= thresholdPx) accent else ConsoleBorder,
                shape = headerShape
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
                        if (drag <= -thresholdPx) {
                            latestOnSwipe(1) // Swipe left -> Next song
                        } else if (drag >= thresholdPx) {
                            latestOnSwipe(-1) // Swipe right -> Previous song
                        }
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
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.20f))
                    .border(0.8.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = deckId.name,
                    color = accent,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            if (libraryCount > 1) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = null,
                    tint = if (swipingPrev) accent else TextMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp)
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
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (libraryCount > 1) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = if (swipingNext) accent else TextMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp)
                )
            }

            if (isRemoteTrack && !swipingNext && !swipingPrev) {
                val badgeColor = if (isDownloadedOffline) com.example.ui.theme.VuGreen else FilterAmber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(0.7.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isDownloadedOffline) R.string.source_offline_badge
                            else R.string.source_stream_badge
                        ),
                        color = badgeColor,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        maxLines = 1
                    )
                }
            }

            if (trackIndex >= 0 && libraryCount > 1 && !hasVideoLoaded) {
                Text(
                    text = "${trackIndex + 1}/$libraryCount",
                    color = TextMuted,
                    fontFamily = MonoFontFamily,
                    fontSize = 8.5.sp,
                    maxLines = 1
                )
            }

            if (hasVideoLoaded) {
                Box(
                    modifier = Modifier
                        .height(21.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isVideoViewportVisible) accent.copy(alpha = 0.24f) else ConsoleControlSurface)
                        .border(0.8.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .clickable(onClick = onToggleVideoViewport)
                        .padding(horizontal = 4.dp)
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
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isVideoViewportVisible) R.string.audio_mode_short
                                else R.string.video_mode_short
                            ),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (hasVideoLoaded) accent.copy(alpha = 0.16f) else ConsoleControlSurface)
                    .border(0.8.dp, if (hasVideoLoaded) accent else ConsoleBorder, RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenVideoPicker)
                    .testTag("${deckTag}_header_video_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.OndemandVideo,
                    contentDescription = stringResource(R.string.pick_video_youtube_desc),
                    tint = if (hasVideoLoaded) accent else TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }

            Text(
                text = "${formatTimeMs(positionMs)} / ${formatTimeMs(durationMs)}",
                color = if (title != null) TextSecondary else TextMuted,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 9.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DeckTransportBar(
    isDeckA: Boolean,
    isPlaying: Boolean,
    isShiftLocked: Boolean,
    selectedFx: FxType,
    loopBeats: Int,
    isLoopActive: Boolean,
    accent: Color,
    deckTag: String,
    onToggleShiftLock: () -> Unit,
    onSelectFx: (FxType) -> Unit,
    onStepLoopBeats: (Int) -> Unit,
    onToggleLoop: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isDeckA) {
            ShiftLockButton(
                locked = isShiftLocked,
                tag = "${deckTag}_shift_lock_button",
                onClick = onToggleShiftLock
            )
            FxDropdownButton(
                selectedFx = selectedFx,
                accent = accent,
                tag = "${deckTag}_fx_dropdown",
                onSelectFx = onSelectFx,
                modifier = Modifier.weight(1f)
            )
            LoopControlGroup(
                beats = loopBeats,
                active = isLoopActive,
                accent = accent,
                deckTag = deckTag,
                onDecrease = { onStepLoopBeats(-1) },
                onToggle = onToggleLoop,
                onIncrease = { onStepLoopBeats(1) }
            )
            PlayPauseButton(
                isPlaying = isPlaying,
                accent = accent,
                tag = "${deckTag}_play_button",
                onClick = onTogglePlayPause
            )
        } else {
            PlayPauseButton(
                isPlaying = isPlaying,
                accent = accent,
                tag = "${deckTag}_play_button",
                onClick = onTogglePlayPause
            )
            LoopControlGroup(
                beats = loopBeats,
                active = isLoopActive,
                accent = accent,
                deckTag = deckTag,
                onDecrease = { onStepLoopBeats(-1) },
                onToggle = onToggleLoop,
                onIncrease = { onStepLoopBeats(1) }
            )
            FxDropdownButton(
                selectedFx = selectedFx,
                accent = accent,
                tag = "${deckTag}_fx_dropdown",
                onSelectFx = onSelectFx,
                modifier = Modifier.weight(1f)
            )
            ShiftLockButton(
                locked = isShiftLocked,
                tag = "${deckTag}_shift_lock_button",
                onClick = onToggleShiftLock
            )
        }
    }
}

@Composable
private fun ShiftLockButton(
    locked: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .width(34.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(if (locked) FilterAmber.copy(alpha = 0.24f) else ConsoleControlSurface)
            .border(1.dp, if (locked) FilterAmber else ConsoleBorder, shape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (locked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
            contentDescription = stringResource(R.string.shift_lock_desc),
            tint = if (locked) FilterAmber else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun FxDropdownButton(
    selectedFx: FxType,
    accent: Color,
    tag: String,
    onSelectFx: (FxType) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(7.dp)

    Box(modifier = modifier.fillMaxHeight()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(ConsoleControlSurface)
                .border(1.dp, if (expanded) accent else ConsoleBorder, shape)
                .clickable { expanded = true }
                .padding(horizontal = 6.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedFx.shortLabel,
                color = TextPrimary,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = stringResource(R.string.fx_selector_desc),
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }

        if (expanded) {
            Dialog(onDismissRequest = { expanded = false }) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 200.dp, max = 250.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ConsoleElevatedCard)
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(vertical = 8.dp)
                ) {
                    FxType.entries.forEach { fx ->
                        val isSelected = fx == selectedFx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expanded = false
                                    onSelectFx(fx)
                                }
                                .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fx.displayName,
                                color = if (isSelected) accent else TextPrimary,
                                fontFamily = UiFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoopControlGroup(
    beats: Int,
    active: Boolean,
    accent: Color,
    deckTag: String,
    onDecrease: () -> Unit,
    onToggle: () -> Unit,
    onIncrease: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clip(shape)
            .background(if (active) accent.copy(alpha = 0.20f) else ConsoleControlSurface)
            .border(1.dp, if (active) accent else ConsoleBorder, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
                .clickable(onClick = onDecrease)
                .testTag("${deckTag}_loop_minus"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = stringResource(R.string.loop_decrease_desc),
                tint = TextSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(if (active) accent.copy(alpha = 0.45f) else ConsoleBorder)
        )
        Box(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .clickable(onClick = onToggle)
                .testTag("${deckTag}_loop_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$beats",
                color = if (active) accent else TextPrimary,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
        Spacer(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(if (active) accent.copy(alpha = 0.45f) else ConsoleBorder)
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
                .clickable(onClick = onIncrease)
                .testTag("${deckTag}_loop_plus"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.loop_increase_desc),
                tint = TextSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .width(50.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(
                if (isPlaying) {
                    Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.78f)))
                } else {
                    Brush.verticalGradient(listOf(ConsoleControlSurface, ConsoleBackgroundDeep))
                }
            )
            .border(1.2.dp, if (isPlaying) accent else accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(if (isPlaying) R.string.pause_desc else R.string.play_desc),
            tint = if (isPlaying) ConsoleBackgroundDeep else accent,
            modifier = Modifier.size(24.dp)
        )
    }
}
