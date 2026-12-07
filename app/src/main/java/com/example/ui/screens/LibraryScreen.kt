package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.DownloadSpeedInfo
import com.example.data.model.MediaItemEntity
import com.example.ui.LibraryFilter
import com.example.ui.components.MediaItemCard
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.QualityBadgeChip
import com.example.ui.theme.AmberCinema
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun LibraryScreen(
    items: List<MediaItemEntity>,
    allMedia: List<MediaItemEntity>,
    downloadSpeeds: Map<String, DownloadSpeedInfo>,
    searchQuery: String,
    selectedFilter: LibraryFilter,
    volumeBoostPercent: Int,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onPickVideoOrPhoto: () -> Unit,
    onPickAnyMediaFile: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onPlayMedia: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onDownloadClick: (MediaItemEntity) -> Unit,
    onPauseDownload: (String) -> Unit,
    onDeleteItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val continueItems = allMedia.filter { it.lastPositionMs > 3_000L }.take(6)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CinemaHeroBanner(
                volumeBoostPercent = volumeBoostPercent,
                onPickVideoOrPhoto = onPickVideoOrPhoto,
                onPickAnyMediaFile = onPickAnyMediaFile,
                onOpenStreamDialog = onOpenStreamDialog
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search movies, MP3s, MKV, streams...", color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = CyanPulse)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPulse,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberCinema,
                            selectedLabelColor = ObsidianBg,
                            containerColor = ObsidianCard,
                            labelColor = TextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = OutlineSubtle,
                            selectedBorderColor = AmberCinema
                        ),
                        modifier = Modifier.testTag("filter_chip_${filter.name}")
                    )
                }
            }
        }

        if (continueItems.isNotEmpty() && searchQuery.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Continue Watching & Listening",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(continueItems, key = { "cont_${it.id}" }) { item ->
                            ContinueCard(
                                item = item,
                                onClick = { onPlayMedia(item) }
                            )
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
                    text = "${selectedFilter.label} (${items.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "MP4 • MKV • HLS • MP3 • FLAC",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPulse
                )
            }
        }

        if (items.isEmpty()) {
            item {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AudioFile,
                            contentDescription = null,
                            tint = AmberCinema,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No matching movies or audio tracks",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Pick any MP4, MKV, AVI, or MP3 file from your device or open a stream URL.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        Button(
                            onClick = onPickAnyMediaFile,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberCinema,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("empty_pick_file_btn")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Browse Device Media")
                        }
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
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
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun CinemaHeroBanner(
    volumeBoostPercent: Int,
    onPickVideoOrPhoto: () -> Unit,
    onPickAnyMediaFile: () -> Unit,
    onOpenStreamDialog: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(218.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cinema_hero),
                contentDescription = "CinePulse Cinema Studio",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.88f),
                                ObsidianBg.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QualityBadgeChip(label = "4K HDR ENGINE", accentColor = CyanPulse)
                    QualityBadgeChip(
                        label = "BOOST $volumeBoostPercent%",
                        accentColor = AmberCinema
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CinePulse Theater",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Run ultra-HD movies, MP4, MKV, and MP3 with 200% audio boost & gesture brightness.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 2
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onPickAnyMediaFile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberCinema,
                            contentColor = ObsidianBg
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_any_media_btn")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Files", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onPickVideoOrPhoto,
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanPulse),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_gallery_video_btn")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1)
                    }

                    Surface(
                        color = ObsidianCardHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenStreamDialog)
                            .testTag("quick_add_stream_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddLink,
                                contentDescription = "Open Stream URL",
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: MediaItemEntity,
    onClick: () -> Unit
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier
            .width(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
            ) {
                MediaThumbnail(item = item, modifier = Modifier.fillMaxSize())
                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume ${item.title}",
                            tint = AmberCinema
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                val progress = if (item.durationMs > 0L) {
                    (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0.1f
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
        }
    }
}
