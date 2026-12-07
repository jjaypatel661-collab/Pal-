package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.DownloadSpeedInfo
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.QualityBadgeChip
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
fun DownloadsScreen(
    offlineItems: List<MediaItemEntity>,
    downloadSpeeds: Map<String, DownloadSpeedInfo>,
    totalStorageBytes: Long,
    onPlayMedia: (MediaItemEntity) -> Unit,
    onResumeDownload: (MediaItemEntity) -> Unit,
    onPauseDownload: (String) -> Unit,
    onDeleteOffline: (MediaItemEntity) -> Unit,
    onGoToStreams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = offlineItems.count { it.downloadStatus == DownloadStatus.COMPLETED }
    val activeCount = offlineItems.count { it.downloadStatus == DownloadStatus.DOWNLOADING }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, EmeraldOffline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = EmeraldOffline)
                            Text(
                                text = "Offline Vault",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "$completedCount ready offline • $activeCount downloading",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Surface(
                        color = ObsidianCardHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineSubtle)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "STORAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = FormatUtils.formatBytes(totalStorageBytes),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldOffline
                            )
                        }
                    }
                }
            }
        }

        if (offlineItems.isEmpty()) {
            item {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_downloads),
                            contentDescription = "No offline downloads yet",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 180.dp, height = 135.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Text(
                            text = "Watch Movies Without Internet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap the download icon on any movie or MP3 stream to save it securely for offline playback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        Button(
                            onClick = onGoToStreams,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPulse,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("browse_streams_cta")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Browse Streams")
                        }
                    }
                }
            }
        } else {
            items(offlineItems, key = { it.id }) { item ->
                DownloadManagerCard(
                    item = item,
                    speedInfo = downloadSpeeds[item.id],
                    onPlay = { onPlayMedia(item) },
                    onResume = { onResumeDownload(item) },
                    onPause = { onPauseDownload(item.id) },
                    onDelete = { onDeleteOffline(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun DownloadManagerCard(
    item: MediaItemEntity,
    speedInfo: DownloadSpeedInfo?,
    onPlay: () -> Unit,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaThumbnail(
                    item = item,
                    modifier = Modifier.size(width = 88.dp, height = 62.dp)
                )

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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (statusLabel, statusColor) = when (item.downloadStatus) {
                            DownloadStatus.COMPLETED -> "SAVED OFFLINE" to EmeraldOffline
                            DownloadStatus.DOWNLOADING -> "DOWNLOADING" to CyanPulse
                            DownloadStatus.PAUSED -> "PAUSED" to AmberCinema
                            DownloadStatus.FAILED -> "FAILED" to BoostCrimson
                            else -> "QUEUED" to TextMuted
                        }
                        QualityBadgeChip(label = statusLabel, accentColor = statusColor)
                        if (item.fileSizeBytes > 0L) {
                            Text(
                                text = FormatUtils.formatBytes(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                when (item.downloadStatus) {
                    DownloadStatus.COMPLETED -> {
                        IconButton(
                            onClick = onPlay,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("offline_play_${item.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play offline", tint = EmeraldOffline)
                        }
                    }
                    DownloadStatus.DOWNLOADING -> {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = CyanPulse)
                        }
                    }
                    else -> {
                        IconButton(
                            onClick = onResume,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Resume", tint = AmberCinema)
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("offline_delete_${item.id}")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete offline file", tint = TextMuted)
                }
            }

            if (item.downloadStatus == DownloadStatus.DOWNLOADING || item.downloadStatus == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(8.dp))
                val spd = speedInfo?.bytesPerSecond?.let { FormatUtils.formatSpeed(it) }.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${FormatUtils.formatBytes(item.downloadedBytes)} / ${FormatUtils.formatBytes(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                    Text(
                        text = if (spd.isNotBlank()) spd else "${(item.downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberCinema
                    )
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
            } else if (item.downloadStatus == DownloadStatus.FAILED && speedInfo?.errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = speedInfo.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = BoostCrimson
                )
            }
        }
    }
}
