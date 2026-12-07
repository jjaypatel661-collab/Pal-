package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioFxState
import com.example.data.model.EqPreset
import com.example.ui.components.QualityBadgeChip
import com.example.ui.theme.AmberCinema
import com.example.ui.theme.BoostCrimson
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun AudioFxScreen(
    fxState: AudioFxState,
    bandFrequenciesHz: List<Int>,
    onVolumeBoostChange: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onBackgroundPlayChange: (Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Volume Boost Card (100% - 200%)
        item {
            val isHighBoost = fxState.volumeBoostPercent > 160
            val boostAccent = if (isHighBoost) BoostCrimson else AmberCinema
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, boostAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = boostAccent)
                            Text(
                                text = "Volume Boost Amplifier",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        QualityBadgeChip(
                            label = "${fxState.volumeBoostPercent}%",
                            accentColor = boostAccent
                        )
                    }

                    Text(
                        text = if (fxState.volumeBoostPercent == 100) {
                            "Standard studio loudness (0 dB). Slide right to amplify quiet movies & MP3s up to 200%."
                        } else {
                            val db = ((fxState.volumeBoostPercent - 100) * 0.15f)
                            String.format("+%.1f dB Loudness Boost active", db) +
                                if (isHighBoost) " • High gain" else ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isHighBoost) BoostCrimson else TextMuted
                    )

                    Slider(
                        value = fxState.volumeBoostPercent.toFloat(),
                        onValueChange = { onVolumeBoostChange(it.toInt()) },
                        valueRange = 100f..200f,
                        colors = SliderDefaults.colors(
                            thumbColor = boostAccent,
                            activeTrackColor = boostAccent,
                            inactiveTrackColor = ObsidianCardHigh
                        ),
                        modifier = Modifier.testTag("fx_volume_boost_slider")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(100, 125, 150, 175, 200).forEach { level ->
                            val selected = fxState.volumeBoostPercent == level
                            FilterChip(
                                selected = selected,
                                onClick = { onVolumeBoostChange(level) },
                                label = { Text("${level}%", style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = boostAccent,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianCardHigh,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("boost_preset_$level")
                            )
                        }
                    }
                }
            }
        }

        // 2. Display Brightness ("Roshni") Card
        item {
            val isAuto = fxState.screenBrightness < 0f
            val brightnessPercent = if (isAuto) 50 else (fxState.screenBrightness * 100).toInt().coerceIn(2, 100)
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.BrightnessHigh, contentDescription = null, tint = CyanPulse)
                            Text(
                                text = "Cinema Brightness",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        QualityBadgeChip(
                            label = if (isAuto) "SYSTEM AUTO" else "$brightnessPercent%",
                            accentColor = CyanPulse
                        )
                    }

                    Slider(
                        value = if (isAuto) 0.5f else fxState.screenBrightness.coerceIn(0.02f, 1f),
                        onValueChange = { onBrightnessChange(it) },
                        valueRange = 0.02f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanPulse,
                            activeTrackColor = CyanPulse,
                            inactiveTrackColor = ObsidianCardHigh
                        ),
                        modifier = Modifier.testTag("fx_brightness_slider")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = isAuto,
                            onClick = { onBrightnessChange(-1f) },
                            label = { Text("Auto") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanPulse,
                                selectedLabelColor = ObsidianBg,
                                containerColor = ObsidianCardHigh,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("brightness_auto_chip")
                        )
                        listOf(0.25f to "25%", 0.50f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (value, label) ->
                            val selected = !isAuto && kotlin.math.abs(fxState.screenBrightness - value) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = { onBrightnessChange(value) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanPulse,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianCardHigh,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. 5-Band Studio Equalizer & Bass Boost
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = AmberCinema)
                        Text(
                            text = "5-Band Studio Equalizer",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EqPreset.entries.filter { it != EqPreset.CUSTOM }) { preset ->
                            val selected = fxState.eqPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectEqPreset(preset) },
                                label = { Text(preset.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberCinema,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianCardHigh,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name}")
                            )
                        }
                    }

                    fxState.bandLevelsMb.forEachIndexed { idx, levelMb ->
                        val freqHz = bandFrequenciesHz.getOrElse(idx) { 1000 }
                        val freqLabel = if (freqHz >= 1000) "${freqHz / 1000}kHz" else "${freqHz}Hz"
                        val db = levelMb / 100f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPulse,
                                modifier = Modifier.width(54.dp)
                            )
                            Slider(
                                value = levelMb.toFloat(),
                                onValueChange = { onUpdateEqBand(idx, it.toInt()) },
                                valueRange = -1500f..1500f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberCinema,
                                    activeTrackColor = AmberCinema,
                                    inactiveTrackColor = ObsidianCardHigh
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format("%+.1fdB", db),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.width(54.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanPulse)
                            Text(
                                text = "Sub-Bass Punch",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${fxState.bassBoostStrength / 10}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPulse,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = fxState.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanPulse,
                            activeTrackColor = CyanPulse,
                            inactiveTrackColor = ObsidianCardHigh
                        ),
                        modifier = Modifier.testTag("fx_bass_slider")
                    )
                }
            }
        }

        // 4. Playback Engine Settings
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Headphones, contentDescription = null, tint = AmberCinema)
                            Column {
                                Text(
                                    text = "Background Audio Playback",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Keep movies & MP3s playing when minimizing app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                        Switch(
                            checked = fxState.backgroundAudioPlay,
                            onCheckedChange = onBackgroundPlayChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = AmberCinema
                            ),
                            modifier = Modifier.testTag("bg_play_switch")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = CyanPulse)
                        Text(
                            text = "Playback Speed",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f)) { spd ->
                            val selected = kotlin.math.abs(fxState.playbackSpeed - spd) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = { onPlaybackSpeedChange(spd) },
                                label = { Text("${spd}x") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanPulse,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianCardHigh,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}
