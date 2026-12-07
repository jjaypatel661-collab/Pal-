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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.download.DownloadSpeedInfo
import com.example.data.model.MediaItemEntity
import com.example.ui.components.MediaItemCard
import com.example.ui.components.QualityBadgeChip
import com.example.ui.theme.AmberCinema
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun StreamScreen(
    streams: List<MediaItemEntity>,
    downloadSpeeds: Map<String, DownloadSpeedInfo>,
    onStreamUrl: (title: String, url: String, playNow: Boolean) -> Unit,
    onPlayMedia: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onDownloadClick: (MediaItemEntity) -> Unit,
    onPauseDownload: (String) -> Unit,
    onDeleteItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var customTitle by rememberSaveable { mutableStateOf("") }
    var customUrl by rememberSaveable { mutableStateOf("") }
    var urlError by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = CyanPulse)
                        Text(
                            text = "Direct Network Streamer",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Paste any MP4, MKV, HLS (.m3u8), DASH (.mpd), RTSP, or MP3 URL to stream or download offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Title (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPulse,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_title_input")
                    )

                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = {
                            customUrl = it
                            urlError = null
                        },
                        label = { Text("Stream URL (https://...)") },
                        leadingIcon = {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = AmberCinema)
                        },
                        isError = urlError != null,
                        supportingText = urlError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPulse,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_url_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val trimmed = customUrl.trim()
                                if (!trimmed.startsWith("http://") &&
                                    !trimmed.startsWith("https://") &&
                                    !trimmed.startsWith("rtsp://")
                                ) {
                                    urlError = "Enter a valid http://, https://, or rtsp:// URL"
                                } else {
                                    onStreamUrl(customTitle, trimmed, true)
                                    customTitle = ""
                                    customUrl = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPulse,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("stream_play_now_btn")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Stream Now")
                        }

                        OutlinedButton(
                            onClick = {
                                val trimmed = customUrl.trim()
                                if (!trimmed.startsWith("http://") &&
                                    !trimmed.startsWith("https://") &&
                                    !trimmed.startsWith("rtsp://")
                                ) {
                                    urlError = "Enter a valid http://, https://, or rtsp:// URL"
                                } else {
                                    onStreamUrl(customTitle, trimmed, false)
                                    customTitle = ""
                                    customUrl = ""
                                }
                            },
                            border = BorderStroke(1.dp, AmberCinema.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberCinema),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stream_save_btn")
                        ) {
                            Icon(Icons.Filled.PlaylistAdd, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HD Movies & Audio Streams",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                QualityBadgeChip(label = "TAP ↓ TO SAVE OFFLINE", accentColor = AmberCinema)
            }
        }

        items(streams, key = { it.id }) { item ->
            MediaItemCard(
                item = item,
                speedInfo = downloadSpeeds[item.id],
                onPlay = { onPlayMedia(item) },
                onToggleFavorite = { onToggleFavorite(item) },
                onDownloadClick = { onDownloadClick(item) },
                onPauseDownload = { onPauseDownload(item.id) },
                onDeleteClick = { onDeleteItem(item) }
            )
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}
