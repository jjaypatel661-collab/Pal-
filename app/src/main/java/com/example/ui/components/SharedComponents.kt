package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.DownloadSpeedInfo
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.MediaSourceType
import com.example.player.PlayerUiState
import com.example.ui.theme.AmberCinema
import com.example.ui.theme.BoostCrimson
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.util.FormatUtils

@Composable
fun MediaThumbnail(
    item: MediaItemEntity,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCardHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            !item.artworkUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = item.artworkUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            item.kind == MediaKind.AUDIO -> {
                Image(
                    painter = painterResource(id = R.drawable.img_audio_vinyl_art),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cinema_hero),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = AmberCinema.copy(alpha = 0.85f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.55f))
                    )
                )
        )

        if (item.durationMs > 0L) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.82f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Text(
                    text = FormatUtils.formatDuration(item.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun QualityBadgeChip(
    label: String,
    accentColor: Color = CyanPulse,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun MediaItemCard(
    item: MediaItemEntity,
    speedInfo: DownloadSpeedInfo? = null,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    onPauseDownload: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .testTag("media_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(width = 108.dp, height = 74.dp)) {
                    MediaThumbnail(item = item, modifier = Modifier.fillMaxSize())
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.7f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play ${item.title}",
                                tint = AmberCinema,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QualityBadgeChip(
                            label = item.qualityBadge,
                            accentColor = if (item.kind == MediaKind.AUDIO) AmberCinema else CyanPulse
                        )
                        if (item.downloadStatus == DownloadStatus.COMPLETED) {
                            QualityBadgeChip(
                                label = "OFFLINE",
                                accentColor = EmeraldOffline
                            )
                        } else if (item.sourceType == MediaSourceType.LOCAL) {
                            QualityBadgeChip(
                                label = "LOCAL",
                                accentColor = EmeraldOffline
                            )
                        }
                        if (item.fileSizeBytes > 0L) {
                            Text(
                                text = FormatUtils.formatBytes(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fav_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite ${item.title}",
                            tint = if (item.isFavorite) BoostCrimson else TextMuted
                        )
                    }

                    if (item.sourceType == MediaSourceType.STREAM && onDownloadClick != null) {
                        when (item.downloadStatus) {
                            DownloadStatus.DOWNLOADING -> {
                                IconButton(
                                    onClick = { onPauseDownload?.invoke() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pause_dl_${item.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { item.downloadProgress },
                                            color = CyanPulse,
                                            trackColor = OutlineSubtle,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.Pause,
                                            contentDescription = "Pause download",
                                            tint = CyanPulse,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            DownloadStatus.COMPLETED -> {
                                IconButton(
                                    onClick = onPlay,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Downloaded offline",
                                        tint = EmeraldOffline
                                    )
                                }
                            }
                            DownloadStatus.FAILED, DownloadStatus.PAUSED -> {
                                IconButton(
                                    onClick = onDownloadClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("retry_dl_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Resume download",
                                        tint = AmberCinema
                                    )
                                }
                            }
                            else -> {
                                IconButton(
                                    onClick = onDownloadClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("start_dl_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = "Download offline",
                                        tint = CyanPulse
                                    )
                                }
                            }
                        }
                    } else if (onDeleteClick != null && !item.isFeaturedCatalog) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove ${item.title}",
                                tint = TextMuted
                            )
                        }
                    }
                }
            }

            if (item.lastPositionMs > 3_000L && item.durationMs > 0L) {
                Spacer(modifier = Modifier.height(8.dp))
                val progress = (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = AmberCinema,
                    trackColor = ObsidianCardHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            if (item.downloadStatus == DownloadStatus.DOWNLOADING ||
                (item.downloadStatus == DownloadStatus.FAILED && speedInfo?.errorMessage != null)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                if (item.downloadStatus == DownloadStatus.DOWNLOADING) {
                    val spd = speedInfo?.bytesPerSecond?.let { FormatUtils.formatSpeed(it) }.orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Downloading ${FormatUtils.formatBytes(item.downloadedBytes)}" +
                                if (item.fileSizeBytes > 0L) " / ${FormatUtils.formatBytes(item.fileSizeBytes)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse
                        )
                        if (spd.isNotBlank()) {
                            Text(
                                text = spd,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberCinema
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { item.downloadProgress },
                        color = CyanPulse,
                        trackColor = ObsidianCardHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                } else if (speedInfo?.errorMessage != null) {
                    Text(
                        text = speedInfo.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = BoostCrimson,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    volumeBoostPercent: Int,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = playerState.currentItem ?: return
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Surface(
        color = ObsidianCardHigh,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AmberCinema.copy(alpha = 0.35f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar")
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(if (item.kind == MediaKind.AUDIO) CircleShape else RoundedCornerShape(10.dp))
                        .rotate(if (item.kind == MediaKind.AUDIO && playerState.isPlaying) spinAngle else 0f)
                        .background(ObsidianBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.kind == MediaKind.AUDIO) {
                        Image(
                            painter = painterResource(id = R.drawable.img_audio_vinyl_art),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = item.title,
                            tint = AmberCinema
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${FormatUtils.formatDuration(playerState.positionMs)} / ${FormatUtils.formatDuration(playerState.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        if (volumeBoostPercent > 100) {
                            Text(
                                text = "BOOST $volumeBoostPercent%",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberCinema,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = AmberCinema
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next track",
                        tint = TextPrimary
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close player",
                        tint = TextMuted
                    )
                }
            }

            if (playerState.durationMs > 0L) {
                val progress = (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = AmberCinema,
                    trackColor = ObsidianBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }
        }
    }
}
