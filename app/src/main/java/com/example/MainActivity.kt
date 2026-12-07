package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.ui.CinePulseViewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.AudioFxRoute
import com.example.ui.navigation.AudioPlayerRoute
import com.example.ui.navigation.DownloadsRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.StreamRoute
import com.example.ui.navigation.VideoPlayerRoute
import com.example.ui.screens.AudioFxScreen
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StreamScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.AmberCinema
import com.example.ui.theme.CinePulseTheme
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private data class TopTab(
    val labelRes: Int,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private var isInPipState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as CinePulseApp

        setContent {
            CinePulseTheme {
                val viewModel: CinePulseViewModel = viewModel(factory = CinePulseViewModel.Factory(app))
                CinePulseRoot(
                    viewModel = viewModel,
                    isInPipMode = isInPipState
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val app = application as CinePulseApp
        val state = app.mediaEngine.playerState.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            state.isPlaying &&
            state.currentItem?.kind == MediaKind.VIDEO
        ) {
            val ratio = if (state.videoWidth > 0 && state.videoHeight > 0) {
                Rational(state.videoWidth, state.videoHeight)
            } else Rational(16, 9)
            runCatching {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder().setAspectRatio(ratio).build()
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode && !isChangingConfigurations) {
            (application as CinePulseApp).mediaEngine.onAppBackgrounded()
        }
    }
}

@Composable
private fun CinePulseRoot(
    viewModel: CinePulseViewModel,
    isInPipMode: Boolean
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val filteredLibrary by viewModel.filteredLibrary.collectAsStateWithLifecycle()
    val streamItems by viewModel.streamItems.collectAsStateWithLifecycle()
    val offlineItems by viewModel.offlineItems.collectAsStateWithLifecycle()
    val audioFxState by viewModel.audioFxState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val downloadSpeeds by viewModel.downloadSpeeds.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickStreamDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    fun openMediaPlayer(item: MediaItemEntity) {
        viewModel.playMedia(item)
        if (item.kind == MediaKind.VIDEO) {
            navController.navigate(VideoPlayerRoute) { launchSingleTop = true }
        } else {
            navController.navigate(AudioPlayerRoute) { launchSingleTop = true }
        }
    }

    // Zero-permission Photo/Video Picker
    val visualMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        viewModel.importLocalUris(uris) { first ->
            openMediaPlayer(first)
        }
    }

    // Zero-permission SAF Document Picker for all MP3, MP4, MKV, AVI, FLAC, MOV, WEBM files
    val anyMediaFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importLocalUris(uris) { first ->
            openMediaPlayer(first)
        }
    }

    val isFullPlayerScreen = currentDest?.hasRoute<VideoPlayerRoute>() == true ||
        currentDest?.hasRoute<AudioPlayerRoute>() == true

    val activeDownloadsCount = offlineItems.count { it.downloadStatus == DownloadStatus.DOWNLOADING }

    val tabs = remember {
        listOf(
            TopTab(
                labelRes = R.string.nav_library,
                route = LibraryRoute,
                selectedIcon = Icons.Filled.VideoLibrary,
                unselectedIcon = Icons.Outlined.VideoLibrary,
                testTag = "nav_library"
            ),
            TopTab(
                labelRes = R.string.nav_stream,
                route = StreamRoute,
                selectedIcon = Icons.Filled.CloudQueue,
                unselectedIcon = Icons.Outlined.CloudQueue,
                testTag = "nav_stream"
            ),
            TopTab(
                labelRes = R.string.nav_downloads,
                route = DownloadsRoute,
                selectedIcon = Icons.Filled.DownloadDone,
                unselectedIcon = Icons.Outlined.DownloadDone,
                testTag = "nav_downloads"
            ),
            TopTab(
                labelRes = R.string.nav_equalizer,
                route = AudioFxRoute,
                selectedIcon = Icons.Filled.Equalizer,
                unselectedIcon = Icons.Outlined.Equalizer,
                testTag = "nav_equalizer"
            )
        )
    }

    fun navigateTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isFullPlayerScreen && !useNavRail) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (playerState.currentItem != null) {
                            MiniPlayerBar(
                                playerState = playerState,
                                volumeBoostPercent = audioFxState.volumeBoostPercent,
                                onOpenPlayer = {
                                    val target = if (playerState.currentItem?.kind == MediaKind.VIDEO) {
                                        VideoPlayerRoute
                                    } else AudioPlayerRoute
                                    navController.navigate(target) { launchSingleTop = true }
                                },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onClose = viewModel::stopMiniPlayer
                            )
                        }
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    is LibraryRoute -> currentDest?.hasRoute<LibraryRoute>() == true
                                    is StreamRoute -> currentDest?.hasRoute<StreamRoute>() == true
                                    is DownloadsRoute -> currentDest?.hasRoute<DownloadsRoute>() == true
                                    is AudioFxRoute -> currentDest?.hasRoute<AudioFxRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab.route is DownloadsRoute && activeDownloadsCount > 0) {
                                            BadgedBox(badge = {
                                                Badge(containerColor = CyanPulse, contentColor = ObsidianBg) {
                                                    Text("$activeDownloadsCount")
                                                }
                                            }) {
                                                Icon(icon, contentDescription = stringResource(tab.labelRes))
                                            }
                                        } else {
                                            Icon(icon, contentDescription = stringResource(tab.labelRes))
                                        }
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AmberCinema,
                                        selectedTextColor = AmberCinema,
                                        indicatorColor = AmberCinema.copy(alpha = 0.16f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isFullPlayerScreen && useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is LibraryRoute -> currentDest?.hasRoute<LibraryRoute>() == true
                                is StreamRoute -> currentDest?.hasRoute<StreamRoute>() == true
                                is DownloadsRoute -> currentDest?.hasRoute<DownloadsRoute>() == true
                                is AudioFxRoute -> currentDest?.hasRoute<AudioFxRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AmberCinema,
                                    selectedTextColor = AmberCinema,
                                    indicatorColor = AmberCinema.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (isFullPlayerScreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxHeight()
                            .widthIn(max = 860.dp)
                            .fillMaxWidth()
                            .statusBarsPadding()
                    }

                    NavHost(
                        navController = navController,
                        startDestination = LibraryRoute,
                        modifier = contentModifier
                    ) {
                        composable<LibraryRoute> {
                            LibraryScreen(
                                items = filteredLibrary,
                                allMedia = allMedia,
                                downloadSpeeds = downloadSpeeds,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                volumeBoostPercent = audioFxState.volumeBoostPercent,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectLibraryFilter,
                                onPickVideoOrPhoto = {
                                    visualMediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickAnyMediaFile = {
                                    anyMediaFilePicker.launch(arrayOf("video/*", "audio/*"))
                                },
                                onOpenStreamDialog = { showQuickStreamDialog = true },
                                onPlayMedia = ::openMediaPlayer,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDownloadClick = viewModel::startOrResumeDownload,
                                onPauseDownload = viewModel::pauseDownload,
                                onDeleteItem = viewModel::removeItem
                            )
                        }

                        composable<StreamRoute> {
                            StreamScreen(
                                streams = streamItems,
                                downloadSpeeds = downloadSpeeds,
                                onStreamUrl = { title, url, playNow ->
                                    viewModel.addCustomStream(title, url, playNow) { added ->
                                        openMediaPlayer(added)
                                    }
                                },
                                onPlayMedia = ::openMediaPlayer,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDownloadClick = viewModel::startOrResumeDownload,
                                onPauseDownload = viewModel::pauseDownload,
                                onDeleteItem = viewModel::removeItem
                            )
                        }

                        composable<DownloadsRoute> {
                            DownloadsScreen(
                                offlineItems = offlineItems,
                                downloadSpeeds = downloadSpeeds,
                                totalStorageBytes = viewModel.totalOfflineStorageBytes(),
                                onPlayMedia = ::openMediaPlayer,
                                onResumeDownload = viewModel::startOrResumeDownload,
                                onPauseDownload = viewModel::pauseDownload,
                                onDeleteOffline = viewModel::deleteOfflineDownload,
                                onGoToStreams = { navigateTopTab(StreamRoute) }
                            )
                        }

                        composable<AudioFxRoute> {
                            AudioFxScreen(
                                fxState = audioFxState,
                                bandFrequenciesHz = viewModel.getBandFrequenciesHz(),
                                onVolumeBoostChange = viewModel::setVolumeBoostPercent,
                                onBrightnessChange = viewModel::setScreenBrightness,
                                onSelectEqPreset = viewModel::selectEqPreset,
                                onUpdateEqBand = viewModel::updateCustomEqBand,
                                onBassBoostChange = viewModel::setBassBoostStrength,
                                onBackgroundPlayChange = viewModel::setBackgroundAudioPlay,
                                onPlaybackSpeedChange = viewModel::setPlaybackSpeed
                            )
                        }

                        composable<VideoPlayerRoute> {
                            VideoPlayerScreen(
                                player = viewModel.mediaEngine.getOrCreatePlayer(),
                                playerState = playerState,
                                fxState = audioFxState,
                                isInPipMode = isInPipMode,
                                initialSystemVolumePercent = viewModel.getSystemVolumePercent(),
                                onSystemVolumeChange = viewModel::setSystemVolumePercent,
                                onVolumeBoostChange = viewModel::setVolumeBoostPercent,
                                onBrightnessChange = viewModel::setScreenBrightness,
                                onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                                onCycleAspectMode = viewModel::cycleAspectMode,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSeekTo = viewModel::seekTo,
                                onSeekBy = viewModel::seekBy,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onToggleRepeatOne = viewModel::toggleRepeatOne,
                                onToggleAbLoop = viewModel::toggleAbLoop,
                                onSetSleepTimer = viewModel::setSleepTimer,
                                onSelectAudioTrack = viewModel::selectAudioTrack,
                                onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<AudioPlayerRoute> {
                            AudioPlayerScreen(
                                playerState = playerState,
                                fxState = audioFxState,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSeekTo = viewModel::seekTo,
                                onSeekBy = viewModel::seekBy,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onToggleRepeatOne = viewModel::toggleRepeatOne,
                                onVolumeBoostChange = viewModel::setVolumeBoostPercent,
                                onSelectEqPreset = viewModel::selectEqPreset,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    if (!isFullPlayerScreen && useNavRail && playerState.currentItem != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 640.dp)
                                .padding(bottom = 12.dp)
                        ) {
                            MiniPlayerBar(
                                playerState = playerState,
                                volumeBoostPercent = audioFxState.volumeBoostPercent,
                                onOpenPlayer = {
                                    val target = if (playerState.currentItem?.kind == MediaKind.VIDEO) {
                                        VideoPlayerRoute
                                    } else AudioPlayerRoute
                                    navController.navigate(target) { launchSingleTop = true }
                                },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onClose = viewModel::stopMiniPlayer
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickStreamDialog) {
        var titleInput by rememberSaveable { mutableStateOf("") }
        var urlInput by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickStreamDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = TextPrimary,
            title = { Text("Open Movie / Audio URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("https://...mp4 / .m3u8 / .mp3") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = urlInput.trim()
                        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("rtsp://")) {
                            showQuickStreamDialog = false
                            viewModel.addCustomStream(titleInput, trimmed, true) { item ->
                                openMediaPlayer(item)
                            }
                        }
                    }
                ) {
                    Text("Stream Now", color = AmberCinema)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickStreamDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
