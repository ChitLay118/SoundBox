package com.example.ui.skins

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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.FxType
import com.example.model.MediaPickerTab
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.model.PadAction
import com.example.model.formatTimeMs
import com.example.ui.components.CurvedArcCrossfader
import com.example.ui.components.EmbeddedDeckVideoPlayer
import com.example.ui.components.VerticalChannelFader
import com.example.ui.components.XyFxPad
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.ConsoleRecessedTrack
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MetallicDark
import com.example.ui.theme.MetallicLight
import com.example.ui.theme.MetallicMid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.VuOff
import com.example.ui.theme.WaveformUnplayed
import com.example.viewmodel.MixerViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val HexagonShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.25f)
    lineTo(w, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.75f)
    lineTo(0f, h * 0.25f)
    close()
}

/**
 * Skin 7: Vortex Arc & Hex-Pad Console (Matches reference 661352.jpg).
 * Features miniature outer spinning rings, central glowing BPM ring flanked by curved arc LED VU
 * meters, slanted EQ fader banks, dual-ring Vortex Jog & EQ Arc wheels, honeycomb hexagonal pads,
 * dual central volume faders, and curved bottom crossfader.
 */
@Composable
fun VortexArcMixerUi(
    uiState: MixerUiState,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ConsoleDeckSurface, ConsoleBackgroundDeep)))
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("skin_vortex_arc_hexpad"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Top Header: Deck A Mini-Disc + Info/Wave | Curved Arc VU + Center BPM Ring + Curved Arc VU | Deck B Info/Wave + Mini-Disc
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.27f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VortexTopDeckSection(
                deck = uiState.deckA,
                libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
                keyLockEnabled = uiState.keyLockEnabled,
                isLeft = true,
                onOpenPicker = { viewModel.setTrackPickerDeck(DeckId.A) },
                onOpenVideoPicker = {
                    viewModel.openDeckMediaPicker(
                        DeckId.A,
                        if (uiState.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                        else MediaPickerTab.PHONE_VIDEOS
                    )
                },
                onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.A) },
                onSwipeTrack = { viewModel.switchTrack(DeckId.A, it) },
                onSeekFraction = { viewModel.seekDeckFraction(DeckId.A, it) },
                onToggleKeyLock = { viewModel.toggleKeyLock() },
                modifier = Modifier.weight(0.39f).fillMaxHeight()
            )

            VortexCenterBpmCluster(
                masterBpm = uiState.masterBpm,
                beatStep = uiState.beatStep,
                vuA = uiState.deckA.vuLevel,
                vuB = uiState.deckB.vuLevel,
                isAnyPlaying = uiState.deckA.isPlaying || uiState.deckB.isPlaying,
                bothSynced = uiState.deckA.isSynced && uiState.deckB.isSynced,
                onTapTempo = { viewModel.tapTempo() },
                onMasterSync = {
                    val bothSyncedNow = uiState.deckA.isSynced && uiState.deckB.isSynced
                    if (bothSyncedNow) {
                        viewModel.toggleSync(DeckId.A)
                        viewModel.toggleSync(DeckId.B)
                    } else {
                        if (!uiState.deckA.isSynced) viewModel.toggleSync(DeckId.A)
                        if (!uiState.deckB.isSynced) viewModel.toggleSync(DeckId.B)
                    }
                },
                modifier = Modifier.weight(0.22f).fillMaxHeight()
            )

            VortexTopDeckSection(
                deck = uiState.deckB,
                libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                    uiState.remoteCatalogTracks.isNotEmpty()
                ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
                keyLockEnabled = uiState.keyLockEnabled,
                isLeft = false,
                onOpenPicker = { viewModel.setTrackPickerDeck(DeckId.B) },
                onOpenVideoPicker = {
                    viewModel.openDeckMediaPicker(
                        DeckId.B,
                        if (uiState.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                        else MediaPickerTab.PHONE_VIDEOS
                    )
                },
                onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.B) },
                onSwipeTrack = { viewModel.switchTrack(DeckId.B, it) },
                onSeekFraction = { viewModel.seekDeckFraction(DeckId.B, it) },
                onToggleKeyLock = { viewModel.toggleKeyLock() },
                modifier = Modifier.weight(0.39f).fillMaxHeight()
            )
        }

        // Main Mixing Surface: Deck A Controls | Center Faders & Crossfader | Deck B Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.73f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VortexDeckConsole(
                deck = uiState.deckA,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
                isLeft = true,
                viewModel = viewModel,
                modifier = Modifier.weight(0.415f).fillMaxHeight()
            )

            // Center Volume Faders + Curved Crossfader
            Column(
                modifier = Modifier
                    .weight(0.17f)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VerticalChannelFader(
                        value = uiState.deckA.volume,
                        onValueChange = { viewModel.setDeckVolume(DeckId.A, it) },
                        accentColor = DeckACyan,
                        isMuted = false,
                        accessibilityLabel = "Vortex Deck A volume fader",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    VerticalChannelFader(
                        value = uiState.deckB.volume,
                        onValueChange = { viewModel.setDeckVolume(DeckId.B, it) },
                        accentColor = DeckBCrimson,
                        isMuted = false,
                        accessibilityLabel = "Vortex Deck B volume fader",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CROSSFADER",
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        letterSpacing = 0.6.sp
                    )
                    CurvedArcCrossfader(
                        value = uiState.crossfader,
                        onValueChange = { viewModel.setCrossfader(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("vortex_crossfader")
                    )
                }
            }

            VortexDeckConsole(
                deck = uiState.deckB,
                effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
                isLeft = false,
                viewModel = viewModel,
                modifier = Modifier.weight(0.415f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun VortexTopDeckSection(
    deck: DeckUiState,
    libraryCount: Int,
    effectiveBpm: Float,
    keyLockEnabled: Boolean,
    isLeft: Boolean,
    onOpenPicker: () -> Unit,
    onOpenVideoPicker: () -> Unit,
    onToggleVideoViewport: () -> Unit,
    onSwipeTrack: (Int) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleKeyLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isLeft) DeckACyan else DeckBCrimson
    val deckTag = if (isLeft) "deck_a" else "deck_b"
    var dragAccum = 0f

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ConsoleElevatedCard.copy(alpha = 0.55f))
            .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isLeft) {
            MiniVortexDiscRing(
                isPlaying = deck.isPlaying,
                effectiveBpm = effectiveBpm,
                accentColor = accent,
                modifier = Modifier.size(56.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(deck.deckId, libraryCount) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                        onDragEnd = {
                            if (dragAccum <= -42f) onSwipeTrack(1)
                            else if (dragAccum >= 42f) onSwipeTrack(-1)
                            dragAccum = 0f
                        }
                    )
                },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPicker),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deck.track?.title ?: stringResource(R.string.no_song_loaded),
                        color = TextPrimary,
                        fontFamily = UiFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val idxTxt = if (deck.trackIndex >= 0 && libraryCount > 0) "${deck.trackIndex + 1}/$libraryCount" else "--/--"
                    Text(
                        text = "$idxTxt  ${formatTimeMs(deck.positionMs)} / ${formatTimeMs(deck.durationMs)}",
                        color = TextSecondary,
                        fontFamily = MonoFontFamily,
                        fontSize = 8.5.sp,
                        maxLines = 1
                    )
                }

                if (deck.hasVideoLoaded) {
                    Row(
                        modifier = Modifier
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (deck.showEmbeddedVideo) accent.copy(alpha = 0.22f) else ConsoleControlSurface)
                            .border(0.7.dp, if (deck.showEmbeddedVideo) accent else ConsoleBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleVideoViewport)
                            .padding(horizontal = 4.dp)
                            .testTag("${deckTag}_header_mode_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (deck.showEmbeddedVideo) Icons.Filled.Audiotrack else Icons.Filled.Videocam,
                            contentDescription = stringResource(
                                if (deck.showEmbeddedVideo) R.string.switch_to_audio_mode_desc else R.string.switch_to_video_view_desc
                            ),
                            tint = accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = stringResource(if (deck.showEmbeddedVideo) R.string.audio_mode_short else R.string.video_mode_short),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ConsoleControlSurface)
                        .border(0.7.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenVideoPicker)
                        .testTag("${deckTag}_header_video_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.OndemandVideo,
                        contentDescription = stringResource(R.string.pick_video_youtube_desc),
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }

                if (isLeft) {
                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (keyLockEnabled) accent.copy(alpha = 0.2f) else ConsoleControlSurface)
                                .border(1.dp, if (keyLockEnabled) accent else ConsoleBorder, RoundedCornerShape(5.dp))
                                .clickable(onClick = onToggleKeyLock)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "🔒 ${stringResource(R.string.key_lock_label)}",
                                color = if (keyLockEnabled) accent else TextSecondary,
                                fontFamily = UiFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            )
                        }
                        Text(
                            text = "BPM ${effectiveBpm.roundToInt()}",
                            color = TextSecondary,
                            fontFamily = MonoFontFamily,
                            fontSize = 8.sp
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = stringResource(R.string.swipe_track_hint),
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Glowing contoured envelope waveform strip
            val waveform = deck.track?.waveform.orEmpty()
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ConsoleBackgroundDeep)
                    .pointerInput(deck.track?.stableKey) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
            ) {
                val midY = size.height * 0.5f
                drawLine(
                    color = accent.copy(alpha = 0.35f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1f
                )
                val bars = 68
                val step = size.width / bars
                val progX = deck.progressFraction * size.width
                for (i in 0 until bars) {
                    val x = i * step + step * 0.4f
                    val amp = if (waveform.isEmpty()) {
                        0.18f + 0.22f * abs(sin(i * 0.35f))
                    } else {
                        val wIdx = ((i.toFloat() / bars) * waveform.size).toInt().coerceIn(0, waveform.lastIndex)
                        waveform[wIdx]
                    }
                    val halfH = (amp * size.height * 0.46f).coerceAtLeast(2f)
                    val played = x <= progX
                    drawLine(
                        color = if (played) accent else accent.copy(alpha = 0.32f),
                        start = Offset(x, midY - halfH),
                        end = Offset(x, midY + halfH),
                        strokeWidth = (step * 0.55f).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = Color.White,
                    start = Offset(progX, 2f),
                    end = Offset(progX, size.height - 2f),
                    strokeWidth = 1.6f
                )
            }
        }

        if (!isLeft) {
            MiniVortexDiscRing(
                isPlaying = deck.isPlaying,
                effectiveBpm = effectiveBpm,
                accentColor = accent,
                modifier = Modifier.size(56.dp)
            )
        }
    }
}

@Composable
private fun MiniVortexDiscRing(
    isPlaying: Boolean,
    effectiveBpm: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var rot by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, effectiveBpm) {
        if (!isPlaying) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { ns ->
                if (last != 0L) {
                    val dt = (ns - last) / 1_000_000_000f
                    rot = (rot + dt * 160f * (effectiveBpm / 128f)) % 360f
                }
                last = ns
            }
        }
    }
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.46f
        drawCircle(
            brush = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.25f), Color.Transparent), c, r * 1.1f),
            radius = r * 1.1f,
            center = c
        )
        rotate(rot, pivot = c) {
            for (ring in 1..4) {
                val rr = r * (ring / 4f)
                drawArc(
                    color = accentColor.copy(alpha = 0.35f + ring * 0.14f),
                    startAngle = ring * 45f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(c.x - rr, c.y - rr),
                    size = Size(rr * 2f, rr * 2f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun VortexCenterBpmCluster(
    masterBpm: Float,
    beatStep: Int,
    vuA: Float,
    vuB: Float,
    isAnyPlaying: Boolean,
    bothSynced: Boolean,
    onTapTempo: () -> Unit,
    onMasterSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Curved arc VU meters flanking the circular center BPM ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val arcR = size.minDimension * 0.47f
            val segs = 12
            for (i in 0 until segs) {
                val t = i.toFloat() / (segs - 1)
                val litA = vuA > t * 0.92f
                val litB = vuB > t * 0.92f
                val angleA = 135f + i * (90f / segs)
                val angleB = 45f - i * (90f / segs)
                drawArc(
                    color = if (litA) DeckACyan else VuOff,
                    startAngle = angleA,
                    sweepAngle = 5f,
                    useCenter = false,
                    topLeft = Offset(c.x - arcR * 1.38f, c.y - arcR),
                    size = Size(arcR * 2.76f, arcR * 2f),
                    style = Stroke(width = 8f, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = if (litB) DeckBCrimson else VuOff,
                    startAngle = angleB - 5f,
                    sweepAngle = 5f,
                    useCenter = false,
                    topLeft = Offset(c.x - arcR * 1.38f, c.y - arcR),
                    size = Size(arcR * 2.76f, arcR * 2f),
                    style = Stroke(width = 8f, cap = StrokeCap.Butt)
                )
            }
        }

        // Center neon ring
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(DeckACyan.copy(alpha = 0.22f), ConsoleBackgroundDeep)))
                .border(2.dp, DeckACyan, CircleShape)
                .clickable(onClick = onTapTempo)
                .testTag("vortex_center_bpm_ring"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "${masterBpm.roundToInt()}",
                    color = DeckACyan,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 20.sp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TAP",
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp
                    )
                    Text(
                        text = "BPM",
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 7.5.sp
                    )
                }
                Text(
                    text = "Master SYNC",
                    color = if (bothSynced) DeckACyan else TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onMasterSync)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
                // Mini spectrum bars inside ring
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(10.dp)
                ) {
                    val bars = 9
                    for (i in 0 until bars) {
                        val pulse = if (isAnyPlaying) (0.35f + 0.65f * abs(sin((beatStep * 0.9f + i * 0.7f)))).coerceIn(0.25f, 1f) else 0.25f
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight(pulse)
                                .background(if (i < 5) DeckACyan else DeckBCrimson, RoundedCornerShape(1.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VortexDeckConsole(
    deck: DeckUiState,
    effectiveBpm: Float,
    isLeft: Boolean,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val accent = if (isLeft) DeckACyan else DeckBCrimson
    val deckTag = if (isLeft) "deck_a" else "deck_b"

    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Upper section: Tempo + Slanted EQ faders + Vortex Jog Wheel + Hex Pad Cluster
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLeft) {
                VortexTempoArcSlider(
                    pitchPercent = deck.pitchPercent,
                    accentColor = accent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    onStepPitch = { viewModel.stepDeckPitchPercent(deck.deckId, it) },
                    modifier = Modifier.width(40.dp).fillMaxHeight()
                )

                Column(
                    modifier = Modifier.weight(0.56f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    VortexSlantedEqBank(
                        deck = deck,
                        accentColor = accent,
                        tiltDegrees = 11f,
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.50f).fillMaxWidth()
                    )
                    VortexHoneycombPadCluster(
                        deck = deck,
                        accentColor = accent,
                        deckTag = deckTag,
                        isLeft = true,
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.50f).fillMaxWidth()
                    )
                }

                if (deck.showEmbeddedVideo) {
                    EmbeddedDeckVideoPlayer(
                        deck = deck,
                        exoPlayer = viewModel.exoPlayerFor(deck.deckId),
                        onOpenVideoPicker = {
                            viewModel.openDeckMediaPicker(
                                deck.deckId,
                                if (deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                else MediaPickerTab.PHONE_VIDEOS
                            )
                        },
                        onSwitchToAudioMode = { viewModel.toggleDeckVideoViewport(deck.deckId) },
                        onTogglePlayPause = { viewModel.togglePlayPause(deck.deckId) },
                        compactOverlay = true,
                        modifier = Modifier.weight(0.44f).fillMaxHeight()
                    )
                } else {
                    VortexDualRingJogWheel(
                        deck = deck,
                        effectiveBpm = effectiveBpm,
                        accentColor = accent,
                        isLeft = true,
                        onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                        onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                        onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                        modifier = Modifier.weight(0.44f).fillMaxHeight()
                    )
                }
            } else {
                if (deck.showEmbeddedVideo) {
                    EmbeddedDeckVideoPlayer(
                        deck = deck,
                        exoPlayer = viewModel.exoPlayerFor(deck.deckId),
                        onOpenVideoPicker = {
                            viewModel.openDeckMediaPicker(
                                deck.deckId,
                                if (deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                else MediaPickerTab.PHONE_VIDEOS
                            )
                        },
                        onSwitchToAudioMode = { viewModel.toggleDeckVideoViewport(deck.deckId) },
                        onTogglePlayPause = { viewModel.togglePlayPause(deck.deckId) },
                        compactOverlay = true,
                        modifier = Modifier.weight(0.44f).fillMaxHeight()
                    )
                } else {
                    VortexDualRingJogWheel(
                        deck = deck,
                        effectiveBpm = effectiveBpm,
                        accentColor = accent,
                        isLeft = false,
                        onScratchStart = { viewModel.onScratchStart(deck.deckId) },
                        onScratchDelta = { viewModel.onScratchDelta(deck.deckId, it) },
                        onScratchEnd = { viewModel.onScratchEnd(deck.deckId) },
                        modifier = Modifier.weight(0.44f).fillMaxHeight()
                    )
                }

                Column(
                    modifier = Modifier.weight(0.56f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    VortexSlantedEqBank(
                        deck = deck,
                        accentColor = accent,
                        tiltDegrees = -11f,
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.50f).fillMaxWidth()
                    )
                    VortexHoneycombPadCluster(
                        deck = deck,
                        accentColor = accent,
                        deckTag = deckTag,
                        isLeft = false,
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.50f).fillMaxWidth()
                    )
                }

                VortexTempoArcSlider(
                    pitchPercent = deck.pitchPercent,
                    accentColor = accent,
                    onPitchChange = { viewModel.setDeckPitchPercent(deck.deckId, it) },
                    onStepPitch = { viewModel.stepDeckPitchPercent(deck.deckId, it) },
                    modifier = Modifier.width(40.dp).fillMaxHeight()
                )
            }
        }

        // Bottom Transport Row: Play, CUE, SYNC, Loop - N +, Lock/Loop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play/Pause
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isPlaying) accent.copy(alpha = 0.28f) else ConsoleControlSurface)
                    .border(1.2.dp, accent, RoundedCornerShape(7.dp))
                    .clickable { viewModel.togglePlayPause(deck.deckId) }
                    .testTag("${deckTag}_vortex_play"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (deck.isPlaying) R.string.pause_desc else R.string.play_desc),
                    tint = if (deck.isPlaying) Color.White else accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            // CUE
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(FilterAmber.copy(alpha = 0.16f))
                    .border(1.dp, FilterAmber.copy(alpha = 0.85f), RoundedCornerShape(7.dp))
                    .clickable { viewModel.triggerCue(deck.deckId) }
                    .testTag("${deckTag}_vortex_cue"),
                contentAlignment = Alignment.Center
            ) {
                Text("CUE", color = FilterAmber, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }

            // SYNC
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isSynced) accent.copy(alpha = 0.25f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isSynced) accent else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleSync(deck.deckId) }
                    .testTag("${deckTag}_vortex_sync"),
                contentAlignment = Alignment.Center
            ) {
                Text("SYNC", color = if (deck.isSynced) accent else TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
            }

            // LOOP - N +
            Row(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isLoopActive) accent.copy(alpha = 0.22f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isLoopActive) accent else ConsoleBorder, RoundedCornerShape(7.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { viewModel.stepLoopBeats(deck.deckId, -1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.loop_decrease_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { viewModel.toggleLoop(deck.deckId) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${deck.loopBeats}",
                        color = if (deck.isLoopActive) accent else TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { viewModel.stepLoopBeats(deck.deckId, 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.loop_increase_desc), tint = TextSecondary, modifier = Modifier.size(12.dp))
                }
            }

            // Shift Lock toggle
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (deck.isShiftLocked) FilterAmber.copy(alpha = 0.2f) else ConsoleControlSurface)
                    .border(1.dp, if (deck.isShiftLocked) FilterAmber else ConsoleBorder, RoundedCornerShape(7.dp))
                    .clickable { viewModel.toggleShiftLock(deck.deckId) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.isShiftLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = stringResource(R.string.shift_lock_desc),
                    tint = if (deck.isShiftLocked) FilterAmber else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun VortexTempoArcSlider(
    pitchPercent: Float,
    accentColor: Color,
    onPitchChange: (Float) -> Unit,
    onStepPitch: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestChange by rememberUpdatedState(onPitchChange)
    val norm = ((pitchPercent + 0.16f) / 0.32f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleElevatedCard.copy(alpha = 0.55f))
            .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("TEMPO", color = TextSecondary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp)
        Box(
            modifier = Modifier
                .size(20.dp)
                .clickable { onStepPitch(0.01f) },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestChange(0f)
                    })
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val padY = 12f
                        val usable = (size.height - padY * 2f).coerceAtLeast(1f)
                        fun push(y: Float) {
                            val t = 1f - ((y - padY) / usable).coerceIn(0f, 1f)
                            latestChange((t * 0.32f - 0.16f).coerceIn(-0.16f, 0.16f))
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
            val padY = 12f
            val trackTop = padY
            val trackBottom = h - padY
            val trackH = (trackBottom - trackTop).coerceAtLeast(1f)
            val cx = w * 0.5f

            for (i in 0..10) {
                val ty = trackTop + trackH * (i / 10f)
                val mid = i == 5
                drawLine(
                    color = if (mid) accentColor else ConsoleBorder,
                    start = Offset(cx - 10f, ty),
                    end = Offset(cx + 10f, ty),
                    strokeWidth = if (mid) 1.6f else 0.9f
                )
            }
            drawLine(color = ConsoleRecessedTrack, start = Offset(cx, trackTop), end = Offset(cx, trackBottom), strokeWidth = 5f, cap = StrokeCap.Round)
            val thumbY = trackBottom - norm * trackH
            val midY = trackBottom - 0.5f * trackH
            drawLine(color = accentColor, start = Offset(cx, midY), end = Offset(cx, thumbY), strokeWidth = 2.6f, cap = StrokeCap.Round)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(MetallicLight, MetallicDark, MetallicMid)),
                topLeft = Offset(cx - 12f, thumbY - 6f),
                size = Size(24f, 12f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        val pctLabel = "${if (pitchPercent >= 0f) "+" else ""}${(pitchPercent * 100f).roundToInt()}%"
        Text(pctLabel, color = accentColor, fontFamily = MonoFontFamily, fontSize = 7.sp)
        Box(
            modifier = Modifier
                .size(20.dp)
                .clickable { onStepPitch(-0.01f) },
            contentAlignment = Alignment.Center
        ) {
            Text("-", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun VortexSlantedEqBank(
    deck: DeckUiState,
    accentColor: Color,
    tiltDegrees: Float,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    val bands = if (tiltDegrees > 0f) {
        listOf(
            Triple("GAIN", "", deck.gain) to { v: Float -> viewModel.setDeckGain(deck.deckId, v) },
            Triple("HIGH", stringResource(R.string.eq_high_mm), deck.eqHigh) to { v: Float -> viewModel.setDeckEqHigh(deck.deckId, v) },
            Triple("MID", stringResource(R.string.eq_mid_mm), deck.eqMid) to { v: Float -> viewModel.setDeckEqMid(deck.deckId, v) },
            Triple("SUB", stringResource(R.string.eq_filter_mm), deck.eqSubBass) to { v: Float -> viewModel.setDeckEqSubBass(deck.deckId, v) }
        )
    } else {
        listOf(
            Triple("SUB", stringResource(R.string.eq_filter_mm), deck.eqSubBass) to { v: Float -> viewModel.setDeckEqSubBass(deck.deckId, v) },
            Triple("HIGH", stringResource(R.string.eq_high_mm), deck.eqHigh) to { v: Float -> viewModel.setDeckEqHigh(deck.deckId, v) },
            Triple("MID", stringResource(R.string.eq_mid_mm), deck.eqMid) to { v: Float -> viewModel.setDeckEqMid(deck.deckId, v) },
            Triple("GAIN", "", deck.gain) to { v: Float -> viewModel.setDeckGain(deck.deckId, v) }
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        bands.forEach { (labels, onChange) ->
            val (en, mm, valNorm) = labels
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(en, color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp, maxLines = 1)
                if (mm.isNotEmpty()) {
                    Text(mm, color = TextMuted, fontFamily = UiFontFamily, fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Spacer(Modifier.height(7.dp))
                }
                SlantedLedFader(
                    value = valNorm,
                    onValueChange = onChange,
                    accentColor = accentColor,
                    tiltDegrees = tiltDegrees,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SlantedLedFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(0f, 1f)
    val rad = Math.toRadians(tiltDegrees.toDouble())
    val dx = sin(rad).toFloat()
    val dy = cos(rad).toFloat()

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnChange(0.5f)
                })
            }
            .pointerInput(tiltDegrees) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val halfLen = (size.height * 0.40f).coerceAtLeast(16f)
                    fun push(pos: Offset) {
                        val proj = (pos.x - cx) * dx - (pos.y - cy) * dy
                        val norm = ((proj + halfLen) / (halfLen * 2f)).coerceIn(0f, 1f)
                        latestOnChange(norm)
                    }
                    down.consume()
                    push(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        push(change.position)
                    }
                }
            }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val halfLen = (size.height * 0.40f).coerceAtLeast(16f)

        rotate(degrees = tiltDegrees, pivot = Offset(cx, cy)) {
            val top = cy - halfLen
            val bot = cy + halfLen
            val h = halfLen * 2f
            for (i in 0..8) {
                val ty = top + h * (i / 8f)
                drawLine(color = ConsoleBorder, start = Offset(cx - 10f, ty), end = Offset(cx - 4f, ty), strokeWidth = 1f)
                val segLit = (1f - i / 8f) <= clamped + 0.02f
                drawRoundRect(
                    color = if (segLit) accentColor else VuOff,
                    topLeft = Offset(cx + 5f, ty - 2f),
                    size = Size(6f, 3.5f),
                    cornerRadius = CornerRadius(1f, 1f)
                )
            }
            drawLine(color = ConsoleRecessedTrack, start = Offset(cx, top), end = Offset(cx, bot), strokeWidth = 4.5f, cap = StrokeCap.Round)
            val thumbY = bot - clamped * h
            drawLine(color = accentColor, start = Offset(cx, bot), end = Offset(cx, thumbY), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(MetallicLight, MetallicDark, MetallicMid)),
                topLeft = Offset(cx - 9f, thumbY - 4.5f),
                size = Size(18f, 9f),
                cornerRadius = CornerRadius(2.5f, 2.5f)
            )
        }
    }
}

@Composable
private fun VortexDualRingJogWheel(
    deck: DeckUiState,
    effectiveBpm: Float,
    accentColor: Color,
    isLeft: Boolean,
    onScratchStart: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rot by remember { mutableFloatStateOf(0f) }
    val latestStart by rememberUpdatedState(onScratchStart)
    val latestDelta by rememberUpdatedState(onScratchDelta)
    val latestEnd by rememberUpdatedState(onScratchEnd)

    LaunchedEffect(deck.isPlaying, deck.isScratching, effectiveBpm) {
        if (!deck.isPlaying || deck.isScratching) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { ns ->
                if (last != 0L) {
                    val dt = (ns - last) / 1_000_000_000f
                    rot = (rot + dt * 195f * (effectiveBpm / 128f)) % 360f
                }
                last = ns
            }
        }
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = "Deck ${deck.deckId.name} vortex jog wheel" }
            .pointerInput(deck.deckId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var prevAngle = atan2(down.position.y - cy, down.position.x - cx) * (180f / PI.toFloat())
                    latestStart()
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
                            rot = (rot + delta) % 360f
                            latestDelta(delta)
                        }
                    } finally {
                        latestEnd()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val outerR = side * 0.47f
            val midR = side * 0.34f
            val innerR = side * 0.18f

            drawCircle(
                brush = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.25f), Color.Transparent), c, side * 0.52f),
                radius = side * 0.52f,
                center = c
            )
            drawCircle(color = ConsoleBackgroundDeep, radius = outerR, center = c)
            drawCircle(
                color = if (deck.isScratching) FilterAmber else accentColor,
                radius = outerR,
                center = c,
                style = Stroke(width = 3f)
            )
            // Segmented outer EQ arc pills
            for (k in 0 until 6) {
                drawArc(
                    color = if (k % 2 == 0) accentColor else MetallicMid,
                    startAngle = k * 60f + 12f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR * 0.87f, c.y - outerR * 0.87f),
                    size = Size(outerR * 1.74f, outerR * 1.74f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }

            rotate(rot, pivot = c) {
                for (g in 1..4) {
                    val rr = innerR + (midR - innerR) * (g / 4f)
                    drawCircle(color = ConsoleBorder, radius = rr, center = c, style = Stroke(width = 1f))
                }
                // Circular waveform spikes
                val wf = deck.track?.waveform.orEmpty()
                val rays = 48
                for (i in 0 until rays) {
                    val rad = (i * 2.0 * PI / rays).toFloat()
                    val amp = if (wf.isEmpty()) 0.3f else wf[(i * wf.size / rays).coerceIn(0, wf.lastIndex)]
                    val rStart = innerR * 1.08f
                    val rEnd = rStart + amp * (midR - innerR) * 0.95f
                    drawLine(
                        color = accentColor.copy(alpha = 0.85f),
                        start = Offset(c.x + cos(rad) * rStart, c.y + sin(rad) * rStart),
                        end = Offset(c.x + cos(rad) * rEnd, c.y + sin(rad) * rEnd),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Center glowing disc label
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = if (isLeft) listOf(DeckACyan, NeonViolet, NeonMagenta, DeckACyan)
                    else listOf(DeckBCrimson, FilterAmber, NeonMagenta, DeckBCrimson),
                    center = c
                ),
                radius = innerR,
                center = c
            )
            drawCircle(color = ConsoleBackgroundDeep, radius = innerR * 0.35f, center = c)
        }
    }
}

@Composable
private fun VortexHoneycombPadCluster(
    deck: DeckUiState,
    accentColor: Color,
    deckTag: String,
    isLeft: Boolean,
    viewModel: MixerViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLeft) {
            Column(
                modifier = Modifier.weight(0.68f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.HOT_CUE.label, deck.activePadIndex == 0, accentColor, "${deckTag}_hex_0", { viewModel.triggerPerformancePad(deck.deckId, PadAction.HOT_CUE, 0) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.ROLL.label, deck.activePadIndex == 2, accentColor, "${deckTag}_hex_2", { viewModel.triggerPerformancePad(deck.deckId, PadAction.ROLL, 2) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.LOOP.label, deck.isLoopActive, accentColor, "${deckTag}_hex_1", { viewModel.triggerPerformancePad(deck.deckId, PadAction.LOOP, 1) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.SAMPLER.label, deck.activePadIndex == 3, accentColor, "${deckTag}_hex_3", { viewModel.triggerPerformancePad(deck.deckId, PadAction.SAMPLER, 3) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.BEAT_JUMP.label, deck.activePadIndex == 5, accentColor, "${deckTag}_hex_5", { viewModel.triggerPerformancePad(deck.deckId, PadAction.BEAT_JUMP, 5) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.SLICER.label, deck.activePadIndex == 4, accentColor, "${deckTag}_hex_4", { viewModel.triggerPerformancePad(deck.deckId, PadAction.SLICER, 4) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.FX_1.label, deck.selectedFx == FxType.LOW_PASS && deck.fxWetDry > 0.05f, accentColor, "${deckTag}_hex_fx1", { viewModel.triggerPerformancePad(deck.deckId, PadAction.FX_1, 6) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
            Column(
                modifier = Modifier.weight(0.32f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                XyFxPad(
                    x = deck.xyX,
                    y = deck.xyY,
                    selectedFx = deck.selectedFx,
                    isShiftLocked = deck.isShiftLocked,
                    accentColor = accentColor,
                    deckLabel = "Deck ${deck.deckId.name}",
                    onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
                    onRelease = { viewModel.onXyPadRelease(deck.deckId) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (deck.selectedFx == FxType.ECHO && deck.fxWetDry > 0.05f) accentColor.copy(alpha = 0.28f) else ConsoleControlSurface)
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .clickable { viewModel.triggerPerformancePad(deck.deckId, PadAction.FX_2, 7) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("FX 2", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp)
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(0.32f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                XyFxPad(
                    x = deck.xyX,
                    y = deck.xyY,
                    selectedFx = deck.selectedFx,
                    isShiftLocked = deck.isShiftLocked,
                    accentColor = accentColor,
                    deckLabel = "Deck ${deck.deckId.name}",
                    onMove = { x, y -> viewModel.onXyPadMove(deck.deckId, x, y) },
                    onRelease = { viewModel.onXyPadRelease(deck.deckId) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (deck.selectedFx == FxType.ECHO && deck.fxWetDry > 0.05f) accentColor.copy(alpha = 0.28f) else ConsoleControlSurface)
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .clickable { viewModel.triggerPerformancePad(deck.deckId, PadAction.FX_2, 7) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("FX 2", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp)
                }
            }
            Column(
                modifier = Modifier.weight(0.68f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.HOT_CUE.label, deck.activePadIndex == 0, accentColor, "${deckTag}_hex_0", { viewModel.triggerPerformancePad(deck.deckId, PadAction.HOT_CUE, 0) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.ROLL.label, deck.activePadIndex == 2, accentColor, "${deckTag}_hex_2", { viewModel.triggerPerformancePad(deck.deckId, PadAction.ROLL, 2) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.LOOP.label, deck.isLoopActive, accentColor, "${deckTag}_hex_1", { viewModel.triggerPerformancePad(deck.deckId, PadAction.LOOP, 1) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.SAMPLER.label, deck.activePadIndex == 3, accentColor, "${deckTag}_hex_3", { viewModel.triggerPerformancePad(deck.deckId, PadAction.SAMPLER, 3) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.BEAT_JUMP.label, deck.activePadIndex == 5, accentColor, "${deckTag}_hex_5", { viewModel.triggerPerformancePad(deck.deckId, PadAction.BEAT_JUMP, 5) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HexPad(PadAction.SLICER.label, deck.activePadIndex == 4, accentColor, "${deckTag}_hex_4", { viewModel.triggerPerformancePad(deck.deckId, PadAction.SLICER, 4) }, Modifier.weight(1f).fillMaxHeight())
                    HexPad(PadAction.FX_1.label, deck.selectedFx == FxType.LOW_PASS && deck.fxWetDry > 0.05f, accentColor, "${deckTag}_hex_fx1", { viewModel.triggerPerformancePad(deck.deckId, PadAction.FX_1, 6) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun HexPad(
    label: String,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(HexagonShape)
            .background(if (active) accentColor.copy(alpha = 0.28f) else ConsoleControlSurface.copy(alpha = 0.88f))
            .border(1.1.dp, if (active) accentColor else accentColor.copy(alpha = 0.58f), HexagonShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.White else accentColor.copy(alpha = 0.94f),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.2.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 7.sp
        )
    }
}
