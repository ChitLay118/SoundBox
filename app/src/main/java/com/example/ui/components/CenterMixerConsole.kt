package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckUiState
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCenterBottom
import com.example.ui.theme.ConsoleCenterTop
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.FilterCoral
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.VuOff
import kotlin.math.roundToInt

/**
 * Elevated center DJ console with digital Tap-Tempo BPM display, deck sync & key lock controls,
 * dual 3-band EQ + bipolar Filter rotary knob rails, dual vertical channel faders paired with
 * real-time LED VU level meters, and bottom equal-power horizontal crossfader.
 */
@Composable
fun CenterMixerConsole(
    deckA: DeckUiState,
    deckB: DeckUiState,
    masterBpm: Float,
    beatStep: Int,
    keyLockEnabled: Boolean,
    crossfader: Float,
    onTapTempo: () -> Unit,
    onNudgeBpm: (Float) -> Unit,
    onToggleSyncA: () -> Unit,
    onToggleSyncB: () -> Unit,
    onToggleKeyLock: () -> Unit,
    onEqHighA: (Float) -> Unit,
    onEqMidA: (Float) -> Unit,
    onEqLowA: (Float) -> Unit,
    onFilterA: (Float) -> Unit,
    onEqHighB: (Float) -> Unit,
    onEqMidB: (Float) -> Unit,
    onEqLowB: (Float) -> Unit,
    onFilterB: (Float) -> Unit,
    onVolumeA: (Float) -> Unit,
    onVolumeB: (Float) -> Unit,
    onCrossfaderChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxHeight()) {
        // Left raised bezel divider separating Deck A
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ConsoleBorder)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ConsoleCenterTop, ConsoleCenterBottom)
                    )
                )
                .padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 1. Top Digital BPM, Tap-Tempo, Sync A/B & Key Lock Module
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ConsoleBackgroundDeep.copy(alpha = 0.85f))
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SyncMiniButton(
                        label = "A",
                        synced = deckA.isSynced,
                        accentColor = DeckACyan,
                        contentDesc = stringResource(R.string.sync_deck_a_desc),
                        tag = "sync_deck_a_button",
                        onClick = onToggleSyncA
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { onNudgeBpm(-1f) }
                                .testTag("bpm_minus_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = stringResource(R.string.bpm_decrease_desc),
                                tint = TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onTapTempo)
                                .padding(horizontal = 4.dp)
                                .testTag("tap_tempo_button"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${masterBpm.roundToInt()}",
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                lineHeight = 19.sp
                            )
                            Text(
                                text = "BPM · TAP",
                                color = FilterAmber,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 6.5.sp,
                                lineHeight = 8.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { onNudgeBpm(1f) }
                                .testTag("bpm_plus_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.bpm_increase_desc),
                                tint = TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    SyncMiniButton(
                        label = "B",
                        synced = deckB.isSynced,
                        accentColor = DeckBCrimson,
                        contentDesc = stringResource(R.string.sync_deck_b_desc),
                        tag = "sync_deck_b_button",
                        onClick = onToggleSyncB
                    )
                }

                // Inline 4-beat live clock LED strip + Key Lock (ကီးပိတ်) chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (step in 0..3) {
                            val active = beatStep == step
                            val dotColor = when {
                                active && step == 0 -> DeckBCrimson
                                active -> DeckACyan
                                else -> VuOff
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (step == 0) 12.dp else 9.dp)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(dotColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (keyLockEnabled) DeckACyan.copy(alpha = 0.22f)
                                else ConsoleControlSurface
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (keyLockEnabled) DeckACyan else ConsoleBorder,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable(onClick = onToggleKeyLock)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("key_lock_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (keyLockEnabled) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(R.string.key_lock_desc),
                            tint = if (keyLockEnabled) DeckACyan else TextMuted,
                            modifier = Modifier.size(9.dp)
                        )
                        Text(
                            text = stringResource(R.string.key_lock_label),
                            color = if (keyLockEnabled) DeckACyan else TextSecondary,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // 2. Dual 3-Band EQ + Filter Knobs flanking Vertical Volume Faders & LED VU Meters
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val slotHeight = maxHeight / 4f
                val compactLabels = slotHeight < 56.dp
                val knobSize = (slotHeight - if (compactLabels) 13.dp else 21.dp).coerceIn(25.dp, 40.dp)

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left EQ Rail: Deck A (Cyan LED arcs)
                    EqKnobRail(
                        eqHigh = deckA.eqHigh,
                        eqMid = deckA.eqMid,
                        eqLow = deckA.eqLow,
                        filter = deckA.filter,
                        accentColor = DeckACyan,
                        filterColor = FilterAmber,
                        deckName = "Deck A",
                        tagPrefix = "deck_a",
                        compactSingleLine = compactLabels,
                        knobSize = knobSize,
                        onHigh = onEqHighA,
                        onMid = onEqMidA,
                        onLow = onEqLowA,
                        onFilter = onFilterA,
                        modifier = Modifier
                            .weight(0.31f)
                            .fillMaxHeight()
                    )

                    // Center Vertical Volume Faders + Adjacent Real-Time LED VU Meters
                    Row(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LedVuMeter(
                            level = deckA.vuLevel,
                            peak = deckA.vuPeak,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        VerticalChannelFader(
                            value = deckA.volume,
                            onValueChange = onVolumeA,
                            accentColor = DeckACyan,
                            isMuted = deckA.volume <= 0.001f,
                            accessibilityLabel = "Deck A volume fader",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("deck_a_volume_fader")
                        )
                        VerticalChannelFader(
                            value = deckB.volume,
                            onValueChange = onVolumeB,
                            accentColor = DeckBCrimson,
                            isMuted = deckB.volume <= 0.001f,
                            accessibilityLabel = "Deck B volume fader",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("deck_b_volume_fader")
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        LedVuMeter(
                            level = deckB.vuLevel,
                            peak = deckB.vuPeak,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }

                    // Right EQ Rail: Deck B (Crimson LED arcs)
                    EqKnobRail(
                        eqHigh = deckB.eqHigh,
                        eqMid = deckB.eqMid,
                        eqLow = deckB.eqLow,
                        filter = deckB.filter,
                        accentColor = DeckBCrimson,
                        filterColor = FilterCoral,
                        deckName = "Deck B",
                        tagPrefix = "deck_b",
                        compactSingleLine = compactLabels,
                        knobSize = knobSize,
                        onHigh = onEqHighB,
                        onMid = onEqMidB,
                        onLow = onEqLowB,
                        onFilter = onFilterB,
                        modifier = Modifier
                            .weight(0.31f)
                            .fillMaxHeight()
                    )
                }
            }

            // 3. Bottom Equal-Power Horizontal Crossfader
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "A",
                    color = DeckACyan,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                HorizontalCrossfader(
                    value = crossfader,
                    onValueChange = onCrossfaderChange,
                    accessibilityLabel = "Equal power horizontal crossfader",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("master_crossfader")
                )
                Text(
                    text = "B",
                    color = DeckBCrimson,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        // Right raised bezel divider separating Deck B
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ConsoleBorder)
        )
    }
}

@Composable
private fun EqKnobRail(
    eqHigh: Float,
    eqMid: Float,
    eqLow: Float,
    filter: Float,
    accentColor: Color,
    filterColor: Color,
    deckName: String,
    tagPrefix: String,
    compactSingleLine: Boolean,
    knobSize: androidx.compose.ui.unit.Dp,
    onHigh: (Float) -> Unit,
    onMid: (Float) -> Unit,
    onLow: (Float) -> Unit,
    onFilter: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        RotaryKnob(
            value = eqHigh,
            onValueChange = onHigh,
            accentColor = accentColor,
            primaryLabel = stringResource(if (compactSingleLine) R.string.eq_high_compact else R.string.eq_high_en),
            secondaryLabel = if (compactSingleLine) null else stringResource(R.string.eq_high_mm),
            compactSingleLine = compactSingleLine,
            knobDiameter = knobSize,
            accessibilityLabel = "$deckName High EQ knob",
            modifier = Modifier.testTag("${tagPrefix}_eq_high_knob")
        )
        RotaryKnob(
            value = eqMid,
            onValueChange = onMid,
            accentColor = accentColor,
            primaryLabel = stringResource(if (compactSingleLine) R.string.eq_mid_compact else R.string.eq_mid_en),
            secondaryLabel = if (compactSingleLine) null else stringResource(R.string.eq_mid_mm),
            compactSingleLine = compactSingleLine,
            knobDiameter = knobSize,
            accessibilityLabel = "$deckName Mid EQ knob",
            modifier = Modifier.testTag("${tagPrefix}_eq_mid_knob")
        )
        RotaryKnob(
            value = eqLow,
            onValueChange = onLow,
            accentColor = accentColor,
            primaryLabel = stringResource(if (compactSingleLine) R.string.eq_low_compact else R.string.eq_low_en),
            secondaryLabel = if (compactSingleLine) null else stringResource(R.string.eq_low_mm),
            compactSingleLine = compactSingleLine,
            knobDiameter = knobSize,
            accessibilityLabel = "$deckName Low Bass EQ knob",
            modifier = Modifier.testTag("${tagPrefix}_eq_low_knob")
        )
        RotaryKnob(
            value = filter,
            onValueChange = onFilter,
            accentColor = filterColor,
            labelColor = filterColor.copy(alpha = 0.9f),
            primaryLabel = stringResource(if (compactSingleLine) R.string.eq_filter_compact else R.string.eq_filter_en),
            secondaryLabel = if (compactSingleLine) null else stringResource(R.string.eq_filter_mm),
            compactSingleLine = compactSingleLine,
            knobDiameter = knobSize,
            accessibilityLabel = "$deckName Filter knob",
            modifier = Modifier.testTag("${tagPrefix}_filter_knob")
        )
    }
}

@Composable
private fun SyncMiniButton(
    label: String,
    synced: Boolean,
    accentColor: Color,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(if (synced) accentColor.copy(alpha = 0.22f) else ConsoleControlSurface)
            .border(0.8.dp, if (synced) accentColor else ConsoleBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Sync,
            contentDescription = contentDesc,
            tint = if (synced) accentColor else TextSecondary,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = label,
            color = if (synced) accentColor else TextMuted,
            fontFamily = UiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            lineHeight = 8.sp
        )
    }
}
