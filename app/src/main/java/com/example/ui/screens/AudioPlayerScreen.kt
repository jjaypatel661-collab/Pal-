package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioFxState
import com.example.data.model.EqPreset
import com.example.player.PlayerUiState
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
import com.example.ui.util.FormatUtils
import kotlin.math.sin

@Composable
fun AudioPlayerScreen(
    playerState: PlayerUiState,
    fxState: AudioFxState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleRepeatOne: () -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val item = playerState.currentItem
    val infinite = rememberInfiniteTransition(label = "audio_studio")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinyl_rotation"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianCardHigh, ObsidianBg, ObsidianBg)
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("audio_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            QualityBadgeChip(
                label = item?.qualityBadge ?: "HI-FI MP3",
                accentColor = AmberCinema
            )
            IconButton(
                onClick = onToggleRepeatOne,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.RepeatOne,
                    contentDescription = "Repeat one",
                    tint = if (playerState.repeatOne) AmberCinema else TextMuted
                )
            }
        }

        // Vinyl Disc + Animated Spectrum
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                border = BorderStroke(2.dp, AmberCinema.copy(alpha = 0.45f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .size(220.dp)
                    .rotate(if (playerState.isPlaying) spin else 0f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_audio_vinyl_art),
                    contentDescription = item?.title ?: "Audio artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Reactive Waveform Bars
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(32.dp)
            ) {
                val barCount = 24
                val gap = 6.dp.toPx()
                val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                for (i in 0 until barCount) {
                    val amplitude = if (playerState.isPlaying) {
                        0.25f + 0.75f * ((sin(wavePhase + i * 0.6f) + 1f) * 0.5f)
                    } else {
                        0.18f
                    }
                    val barHeight = size.height * amplitude
                    val x = i * (barWidth + gap)
                    val color = if (i % 2 == 0) AmberCinema else CyanPulse
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, (size.height - barHeight) / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item?.title ?: "No Track Loaded",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item?.subtitle ?: "MP3 / FLAC Studio Deck",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Inline Volume Boost & EQ Preset Strip
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val boostColor = if (fxState.volumeBoostPercent > 160) BoostCrimson else AmberCinema
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = boostColor, modifier = Modifier.size(18.dp))
                        Text("Volume Boost", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    QualityBadgeChip(label = "${fxState.volumeBoostPercent}%", accentColor = boostColor)
                }
                Slider(
                    value = fxState.volumeBoostPercent.toFloat(),
                    onValueChange = { onVolumeBoostChange(it.toInt()) },
                    valueRange = 100f..200f,
                    colors = SliderDefaults.colors(
                        thumbColor = boostColor,
                        activeTrackColor = boostColor,
                        inactiveTrackColor = ObsidianCardHigh
                    ),
                    modifier = Modifier.testTag("audio_boost_slider")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EqPreset.entries.filter { it != EqPreset.CUSTOM }) { preset ->
                        FilterChip(
                            selected = fxState.eqPreset == preset,
                            onClick = { onSelectEqPreset(preset) },
                            label = { Text(preset.displayName, style = MaterialTheme.typography.labelSmall) },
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

        // Seekbar & Main Transport Controls
        Column(modifier = Modifier.fillMaxWidth()) {
            val duration = playerState.durationMs.coerceAtLeast(1L)
            var scrubbing by remember { mutableStateOf(false) }
            var scrubVal by remember(playerState.positionMs) { mutableFloatStateOf(playerState.positionMs.toFloat()) }

            Slider(
                value = (if (scrubbing) scrubVal else playerState.positionMs.toFloat()).coerceIn(0f, duration.toFloat()),
                onValueChange = {
                    scrubbing = true
                    scrubVal = it
                },
                onValueChangeFinished = {
                    onSeekTo(scrubVal.toLong())
                    scrubbing = false
                },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AmberCinema,
                    activeTrackColor = AmberCinema,
                    inactiveTrackColor = ObsidianCardHigh
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(FormatUtils.formatDuration(playerState.positionMs), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Text(FormatUtils.formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelMedium, color = TextMuted)
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { onSeekBy(-10_000L) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = TextPrimary, modifier = Modifier.size(30.dp))
                }
                Surface(
                    color = AmberCinema,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("audio_play_pause_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = ObsidianBg,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                IconButton(onClick = { onSeekBy(10_000L) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Forward10, contentDescription = "Forward 10s", tint = TextPrimary, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}
