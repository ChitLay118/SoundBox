package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.MASTER_EQ_LABELS
import com.example.model.MASTER_EQ_PRESETS
import com.example.model.MasterDspState
import com.example.model.MasterEqPreset
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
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
import kotlin.math.roundToInt

/**
 * Landscape-optimized Master 5-band Equalizer and Audio DSP settings dialog
 * (Bass Boost, Stereo Virtualizer, Master Reverb, and Soft Limiter).
 */
@Composable
fun MasterSettingsDialog(
    dspState: MasterDspState,
    onApplyPreset: (MasterEqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onReverbChange: (Float) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onResetFlat: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 680.dp)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(14.dp))
                .background(ConsoleElevatedCard)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("master_settings_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Equalizer,
                        contentDescription = null,
                        tint = DeckACyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.master_eq_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onResetFlat,
                        modifier = Modifier.testTag("master_eq_reset_button")
                    ) {
                        Text(
                            text = stringResource(R.string.reset_flat),
                            color = TextSecondary,
                            fontFamily = UiFontFamily,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("master_eq_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close_dialog_desc),
                            tint = TextSecondary
                        )
                    }
                }
            }

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MASTER_EQ_PRESETS.forEach { preset ->
                    val selected = dspState.selectedPreset == preset.name
                    val chipShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(if (selected) DeckACyan.copy(alpha = 0.22f) else ConsoleControlSurface)
                            .border(1.dp, if (selected) DeckACyan else ConsoleBorder, chipShape)
                            .clickable { onApplyPreset(preset) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("eq_preset_${preset.name.lowercase()}")
                    ) {
                        Text(
                            text = preset.name,
                            color = if (selected) DeckACyan else TextSecondary,
                            fontFamily = UiFontFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = ConsoleBorder)

            // Two-column landscape DSP controls
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left: 5-band Equalizer
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ConsoleBackgroundDeep)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MASTER_EQ_LABELS.forEachIndexed { index, label ->
                        val bandValue = dspState.eqBands.getOrElse(index) { 0f }
                        val db = (bandValue * 12f).roundToInt()
                        val dbText = if (db > 0) "+${db}dB" else "${db}dB"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = TextSecondary,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                modifier = Modifier.width(46.dp)
                            )
                            Slider(
                                value = bandValue,
                                onValueChange = { onBandChange(index, it) },
                                valueRange = -1f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = DeckACyan,
                                    activeTrackColor = DeckACyan,
                                    inactiveTrackColor = ConsoleControlSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .testTag("master_eq_band_$index")
                            )
                            Text(
                                text = dbText,
                                color = if (db == 0) TextMuted else DeckACyan,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.5.sp,
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }
                }

                // Right: Bass Boost, Virtualizer, Reverb, Soft Limiter
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ConsoleBackgroundDeep)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DspSliderRow(
                        label = stringResource(R.string.bass_boost_label),
                        value = dspState.bassBoost,
                        accent = DeckBCrimson,
                        tag = "master_bass_boost_slider",
                        onValueChange = onBassBoostChange
                    )
                    DspSliderRow(
                        label = stringResource(R.string.virtualizer_label),
                        value = dspState.virtualizer,
                        accent = DeckACyan,
                        tag = "master_virtualizer_slider",
                        onValueChange = onVirtualizerChange
                    )
                    DspSliderRow(
                        label = stringResource(R.string.master_reverb_label),
                        value = dspState.reverbLevel,
                        accent = FilterAmber,
                        tag = "master_reverb_slider",
                        onValueChange = onReverbChange
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(color = ConsoleBorder)
                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.limiter_label),
                                color = TextPrimary,
                                fontFamily = UiFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = stringResource(R.string.limiter_subtitle),
                                color = TextMuted,
                                fontFamily = UiFontFamily,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                        Switch(
                            checked = dspState.limiterEnabled,
                            onCheckedChange = onLimiterToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ConsoleBackgroundDeep,
                                checkedTrackColor = DeckACyan,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ConsoleControlSurface
                            ),
                            modifier = Modifier.testTag("master_limiter_switch")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeckACyan,
                        contentColor = ConsoleBackgroundDeep
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("master_eq_done_button")
                ) {
                    Text(
                        text = stringResource(R.string.done_label),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DspSliderRow(
    label: String,
    value: Float,
    accent: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontFamily = UiFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp
            )
            Text(
                text = "${(value * 100f).roundToInt()}%",
                color = accent,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ConsoleControlSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag(tag)
        )
    }
}
