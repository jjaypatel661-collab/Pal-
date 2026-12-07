package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AudioFxState
import com.example.data.model.VideoAspectMode
import com.example.player.PlayerUiState
import com.example.player.TrackOption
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
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class ActiveGestureHud { NONE, BRIGHTNESS, VOLUME, SEEK }

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    player: Player,
    playerState: PlayerUiState,
    fxState: AudioFxState,
    isInPipMode: Boolean,
    initialSystemVolumePercent: Int,
    onSystemVolumeChange: (Int) -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onCycleAspectMode: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleRepeatOne: () -> Unit,
    onToggleAbLoop: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var showQuickEnhancePanel by remember { mutableStateOf(false) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    var activeHud by remember { mutableStateOf(ActiveGestureHud.NONE) }
    var hudBrightness by remember {
        mutableFloatStateOf(if (fxState.screenBrightness < 0f) 0.55f else fxState.screenBrightness)
    }
    var hudTotalVolumePercent by remember {
        mutableIntStateOf(
            if (fxState.volumeBoostPercent > 100) fxState.volumeBoostPercent
            else initialSystemVolumePercent
        )
    }
    var gestureSeekMs by remember { mutableStateOf<Long?>(null) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    // Apply immersive full-screen system bars and restore on leave
    DisposableEffect(activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Apply manual brightness ("rosni") to window
    LaunchedEffect(fxState.screenBrightness, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val params = window.attributes
        params.screenBrightness = if (fxState.screenBrightness < 0f) -1f else fxState.screenBrightness.coerceIn(0.02f, 1f)
        window.attributes = params
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, playerState.isPlaying, showQuickEnhancePanel) {
        if (controlsVisible && playerState.isPlaying && !showQuickEnhancePanel) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Auto-clear double tap indicator
    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(850L)
            doubleTapHint = null
        }
    }

    BackHandler {
        if (isLocked) {
            controlsVisible = true
        } else {
            onBack()
        }
    }

    val item = playerState.currentItem

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val boxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Video Surface
        val videoContainerModifier = when (fxState.aspectMode) {
            VideoAspectMode.RATIO_16_9 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
            VideoAspectMode.RATIO_4_3 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
            else -> Modifier.fillMaxSize()
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
                view.resizeMode = when (fxState.aspectMode) {
                    VideoAspectMode.FIT, VideoAspectMode.RATIO_16_9, VideoAspectMode.RATIO_4_3 ->
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            },
            modifier = videoContainerModifier
        )

        // Gesture interaction layer (disabled when in PiP mode)
        if (!isInPipMode) {
            var dragMode by remember { mutableStateOf(ActiveGestureHud.NONE) }
            var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
            var dragStartVolume by remember { mutableIntStateOf(100) }
            var dragStartSeekMs by remember { mutableStateOf(0L) }
            var accumulatedDragX by remember { mutableFloatStateOf(0f) }
            var accumulatedDragY by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                if (showQuickEnhancePanel) {
                                    showQuickEnhancePanel = false
                                } else {
                                    controlsVisible = !controlsVisible
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                val leftZone = offset.x < boxWidthPx * 0.42f
                                val rightZone = offset.x > boxWidthPx * 0.58f
                                when {
                                    leftZone -> {
                                        onSeekBy(-10_000L)
                                        doubleTapHint = "-10s"
                                    }
                                    rightZone -> {
                                        onSeekBy(10_000L)
                                        doubleTapHint = "+10s"
                                    }
                                    else -> onTogglePlayPause()
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked, playerState.durationMs, fxState.screenBrightness, fxState.volumeBoostPercent) {
                        if (isLocked) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                dragMode = ActiveGestureHud.NONE
                                accumulatedDragX = 0f
                                accumulatedDragY = 0f
                                dragStartBrightness =
                                    if (fxState.screenBrightness < 0f) 0.5f else fxState.screenBrightness
                                dragStartVolume = if (fxState.volumeBoostPercent > 100) {
                                    fxState.volumeBoostPercent
                                } else {
                                    initialSystemVolumePercent
                                }
                                dragStartSeekMs = playerState.positionMs
                                // Decide vertical side if vertical drag starts
                                if (startOffset.x < boxWidthPx * 0.5f) {
                                    hudBrightness = dragStartBrightness
                                } else {
                                    hudTotalVolumePercent = dragStartVolume
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedDragX += dragAmount.x
                                accumulatedDragY += dragAmount.y

                                if (dragMode == ActiveGestureHud.NONE) {
                                    if (abs(accumulatedDragX) > 24f && abs(accumulatedDragX) > abs(accumulatedDragY)) {
                                        dragMode = ActiveGestureHud.SEEK
                                        activeHud = ActiveGestureHud.SEEK
                                    } else if (abs(accumulatedDragY) > 24f) {
                                        dragMode = if (change.position.x < boxWidthPx * 0.5f) {
                                            ActiveGestureHud.BRIGHTNESS
                                        } else {
                                            ActiveGestureHud.VOLUME
                                        }
                                        activeHud = dragMode
                                    }
                                }

                                when (dragMode) {
                                    ActiveGestureHud.BRIGHTNESS -> {
                                        val delta = -accumulatedDragY / (boxHeightPx * 0.65f)
                                        val nextB = (dragStartBrightness + delta).coerceIn(0.02f, 1.0f)
                                        hudBrightness = nextB
                                        onBrightnessChange(nextB)
                                    }
                                    ActiveGestureHud.VOLUME -> {
                                        val deltaPct = ((-accumulatedDragY / (boxHeightPx * 0.65f)) * 200f).toInt()
                                        val nextVol = (dragStartVolume + deltaPct).coerceIn(0, 200)
                                        hudTotalVolumePercent = nextVol
                                        if (nextVol <= 100) {
                                            onSystemVolumeChange(nextVol)
                                            if (fxState.volumeBoostPercent != 100) {
                                                onVolumeBoostChange(100)
                                            }
                                        } else {
                                            onSystemVolumeChange(100)
                                            onVolumeBoostChange(nextVol)
                                        }
                                    }
                                    ActiveGestureHud.SEEK -> {
                                        val dur = playerState.durationMs
                                        if (dur > 0L) {
                                            val deltaMs = ((accumulatedDragX / boxWidthPx) * 90_000f).toLong()
                                            gestureSeekMs = (dragStartSeekMs + deltaMs).coerceIn(0L, dur)
                                        }
                                    }
                                    ActiveGestureHud.NONE -> Unit
                                }
                            },
                            onDragEnd = {
                                if (dragMode == ActiveGestureHud.SEEK) {
                                    gestureSeekMs?.let { onSeekTo(it) }
                                }
                                gestureSeekMs = null
                                activeHud = ActiveGestureHud.NONE
                                dragMode = ActiveGestureHud.NONE
                            },
                            onDragCancel = {
                                gestureSeekMs = null
                                activeHud = ActiveGestureHud.NONE
                                dragMode = ActiveGestureHud.NONE
                            }
                        )
                    }
            )
        }

        // Buffering Indicator
        if (playerState.isBuffering) {
            CircularProgressIndicator(
                color = AmberCinema,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Double Tap Indicator
        AnimatedVisibility(
            visible = doubleTapHint != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberCinema)
            ) {
                Text(
                    text = doubleTapHint.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AmberCinema,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        // Gesture HUD Pill (Brightness / Volume+Boost / Seek)
        AnimatedVisibility(
            visible = activeHud != ActiveGestureHud.NONE && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 80.dp)
        ) {
            when (activeHud) {
                ActiveGestureHud.BRIGHTNESS -> {
                    val pct = (hudBrightness * 100).toInt().coerceIn(2, 100)
                    GestureHudPill(
                        icon = if (pct < 35) Icons.Filled.BrightnessLow else Icons.Filled.BrightnessHigh,
                        title = "Brightness",
                        valueText = "$pct%",
                        progress = hudBrightness,
                        accent = CyanPulse
                    )
                }
                ActiveGestureHud.VOLUME -> {
                    val isBoosted = hudTotalVolumePercent > 100
                    val accent = when {
                        hudTotalVolumePercent > 160 -> BoostCrimson
                        isBoosted -> AmberCinema
                        else -> CyanPulse
                    }
                    GestureHudPill(
                        icon = Icons.Filled.VolumeUp,
                        title = if (isBoosted) "Volume Boost" else "Volume",
                        valueText = "${hudTotalVolumePercent}%",
                        progress = (hudTotalVolumePercent / 200f).coerceIn(0f, 1f),
                        accent = accent
                    )
                }
                ActiveGestureHud.SEEK -> {
                    val target = gestureSeekMs ?: playerState.positionMs
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${FormatUtils.formatDuration(target)} / ${FormatUtils.formatDuration(playerState.durationMs)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
                ActiveGestureHud.NONE -> Unit
            }
        }

        // Error Banner
        if (playerState.errorMessage != null && !isInPipMode) {
            Surface(
                color = BoostCrimson.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp, start = 20.dp, end = 20.dp)
            ) {
                Text(
                    text = playerState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp)
                ) {
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.82f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AmberCinema),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { isLocked = false }
                            .testTag("unlock_player_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Unlock screen", tint = AmberCinema)
                            Spacer(Modifier.width(6.dp))
                            Text("Locked", style = MaterialTheme.typography.labelLarge, color = AmberCinema)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.78f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    ObsidianBg.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .safeDrawingPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // TOP BAR
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item?.title ?: "CinePulse Video",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (playerState.videoCodecLabel.isNotBlank()) {
                                    QualityBadgeChip(label = playerState.videoCodecLabel, accentColor = CyanPulse)
                                }
                                if (fxState.volumeBoostPercent > 100) {
                                    QualityBadgeChip(
                                        label = "BOOST ${fxState.volumeBoostPercent}%",
                                        accentColor = if (fxState.volumeBoostPercent > 160) BoostCrimson else AmberCinema
                                    )
                                }
                                if (playerState.sleepTimerRemainingMinutes != null) {
                                    QualityBadgeChip(
                                        label = "${playerState.sleepTimerRemainingMinutes}m SLEEP",
                                        accentColor = AmberCinema
                                    )
                                }
                            }
                        }

                        // Boost & Brightness Quick Drawer Toggle
                        IconButton(
                            onClick = { showQuickEnhancePanel = !showQuickEnhancePanel },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_boost_brightness_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Boost and Brightness",
                                tint = if (showQuickEnhancePanel || fxState.volumeBoostPercent > 100) AmberCinema else CyanPulse
                            )
                        }

                        // Tracks / Subtitles
                        IconButton(
                            onClick = { showTrackDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_tracks_btn")
                        ) {
                            Icon(Icons.Filled.Subtitles, contentDescription = "Audio and Subtitles", tint = TextPrimary)
                        }

                        // Picture-in-Picture (Android 8+)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(
                                onClick = {
                                    val aspectRatio = if (playerState.videoWidth > 0 && playerState.videoHeight > 0) {
                                        Rational(playerState.videoWidth, playerState.videoHeight)
                                    } else {
                                        Rational(16, 9)
                                    }
                                    runCatching {
                                        activity.enterPictureInPictureMode(
                                            PictureInPictureParams.Builder()
                                                .setAspectRatio(aspectRatio)
                                                .build()
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_pip_btn")
                            ) {
                                Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = TextPrimary)
                            }
                        }
                    }

                    // CENTER TRANSPORT CONTROLS
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("player_prev_btn")
                        ) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(34.dp))
                        }

                        IconButton(
                            onClick = { onSeekBy(-10_000L) },
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("player_rewind10_btn")
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = TextPrimary, modifier = Modifier.size(36.dp))
                        }

                        Surface(
                            color = AmberCinema,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("player_play_pause_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onSeekBy(10_000L) },
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("player_forward10_btn")
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10s", tint = TextPrimary, modifier = Modifier.size(36.dp))
                        }

                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("player_next_btn")
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(34.dp))
                        }
                    }

                    // QUICK BOOST & BRIGHTNESS FLOATING PANEL
                    if (showQuickEnhancePanel) {
                        Surface(
                            color = ObsidianCard.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, AmberCinema.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 56.dp, end = 8.dp)
                                .width(300.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Volume Boost", style = MaterialTheme.typography.titleSmall, color = AmberCinema)
                                    Text("${fxState.volumeBoostPercent}%", style = MaterialTheme.typography.labelMedium, color = AmberCinema)
                                }
                                Slider(
                                    value = fxState.volumeBoostPercent.toFloat(),
                                    onValueChange = { onVolumeBoostChange(it.toInt()) },
                                    valueRange = 100f..200f,
                                    colors = SliderDefaults.colors(thumbColor = AmberCinema, activeTrackColor = AmberCinema),
                                    modifier = Modifier.testTag("player_quick_boost_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Brightness (Roshni)", style = MaterialTheme.typography.titleSmall, color = CyanPulse)
                                    val bPct = if (fxState.screenBrightness < 0f) "Auto" else "${(fxState.screenBrightness * 100).toInt()}%"
                                    Text(bPct, style = MaterialTheme.typography.labelMedium, color = CyanPulse)
                                }
                                Slider(
                                    value = if (fxState.screenBrightness < 0f) 0.5f else fxState.screenBrightness.coerceIn(0.02f, 1f),
                                    onValueChange = { onBrightnessChange(it) },
                                    valueRange = 0.02f..1.0f,
                                    colors = SliderDefaults.colors(thumbColor = CyanPulse, activeTrackColor = CyanPulse),
                                    modifier = Modifier.testTag("player_quick_brightness_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = { onBrightnessChange(-1f) }) {
                                        Text("Auto Brightness", color = CyanPulse)
                                    }
                                    TextButton(onClick = { showQuickEnhancePanel = false }) {
                                        Text("Done", color = AmberCinema)
                                    }
                                }
                            }
                        }
                    }

                    // BOTTOM SEEKBAR & UTILITY CONTROLS
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                    ) {
                        val duration = playerState.durationMs.coerceAtLeast(1L)
                        var sliderPos by remember(playerState.positionMs) {
                            mutableFloatStateOf(playerState.positionMs.toFloat())
                        }
                        var isScrubbing by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FormatUtils.formatDuration(if (isScrubbing) sliderPos.toLong() else playerState.positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Swipe L: Brightness • Swipe R: Volume+Boost",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = FormatUtils.formatDuration(playerState.durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }

                        Slider(
                            value = (if (isScrubbing) sliderPos else playerState.positionMs.toFloat()).coerceIn(0f, duration.toFloat()),
                            onValueChange = {
                                isScrubbing = true
                                sliderPos = it
                            },
                            onValueChangeFinished = {
                                onSeekTo(sliderPos.toLong())
                                isScrubbing = false
                            },
                            valueRange = 0f..duration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = AmberCinema,
                                activeTrackColor = AmberCinema,
                                inactiveTrackColor = TextMuted.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_seek_slider")
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                PlayerActionPill(
                                    icon = Icons.Filled.LockOpen,
                                    label = "Lock",
                                    onClick = { isLocked = true }
                                )
                            }
                            item {
                                PlayerActionPill(
                                    icon = Icons.Filled.Speed,
                                    label = "${fxState.playbackSpeed}x",
                                    isActive = fxState.playbackSpeed != 1.0f,
                                    onClick = { showSpeedDialog = true }
                                )
                            }
                            item {
                                PlayerActionPill(
                                    icon = Icons.Filled.AspectRatio,
                                    label = fxState.aspectMode.label,
                                    onClick = onCycleAspectMode
                                )
                            }
                            item {
                                val abLabel = when {
                                    playerState.abLoopEndMs != null -> "A-B Active"
                                    playerState.abLoopStartMs != null -> "Set B"
                                    else -> "A-B Loop"
                                }
                                PlayerActionPill(
                                    icon = Icons.Filled.Repeat,
                                    label = abLabel,
                                    isActive = playerState.abLoopStartMs != null,
                                    onClick = onToggleAbLoop
                                )
                            }
                            item {
                                PlayerActionPill(
                                    icon = Icons.Filled.RepeatOne,
                                    label = if (playerState.repeatOne) "Repeat 1" else "Loop Off",
                                    isActive = playerState.repeatOne,
                                    onClick = onToggleRepeatOne
                                )
                            }
                            item {
                                PlayerActionPill(
                                    icon = Icons.Filled.Bedtime,
                                    label = playerState.sleepTimerRemainingMinutes?.let { "${it}m" } ?: "Timer",
                                    isActive = playerState.sleepTimerRemainingMinutes != null,
                                    onClick = { showSleepDialog = true }
                                )
                            }
                            item {
                                PlayerActionPill(
                                    icon = if (isLandscape) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    label = if (isLandscape) "Portrait" else "Rotate",
                                    onClick = {
                                        isLandscape = !isLandscape
                                        activity?.requestedOrientation = if (isLandscape) {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Track & Subtitle Selection Dialog
    if (showTrackDialog) {
        AlertDialog(
            onDismissRequest = { showTrackDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = TextPrimary,
            textContentColor = TextPrimary,
            title = { Text("Audio & Subtitles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = AmberCinema)
                    if (playerState.audioTracks.isEmpty()) {
                        Text("Default audio stream", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        playerState.audioTracks.forEach { track ->
                            FilterChip(
                                selected = track.isSelected,
                                onClick = {
                                    onSelectAudioTrack(track)
                                    showTrackDialog = false
                                },
                                label = { Text(track.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Subtitles / Captions", style = MaterialTheme.typography.titleSmall, color = CyanPulse)
                    FilterChip(
                        selected = playerState.subtitleTracks.none { it.isSelected },
                        onClick = {
                            onSelectSubtitleTrack(null)
                            showTrackDialog = false
                        },
                        label = { Text("Off") }
                    )
                    playerState.subtitleTracks.forEach { sub ->
                        FilterChip(
                            selected = sub.isSelected,
                            onClick = {
                                onSelectSubtitleTrack(sub)
                                showTrackDialog = false
                            },
                            label = { Text(sub.label) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackDialog = false }) { Text("Close", color = AmberCinema) }
            }
        )
    }

    // Speed Selection Dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = TextPrimary,
            title = { Text("Playback Speed") },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f)) { spd ->
                        FilterChip(
                            selected = abs(fxState.playbackSpeed - spd) < 0.05f,
                            onClick = {
                                onPlaybackSpeedChange(spd)
                                showSpeedDialog = false
                            },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberCinema,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Done", color = AmberCinema) }
            }
        )
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = TextPrimary,
            title = { Text("Sleep Timer") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                        FilterChip(
                            selected = playerState.sleepTimerRemainingMinutes == mins,
                            onClick = {
                                onSetSleepTimer(mins)
                                showSleepDialog = false
                            },
                            label = { Text(label) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = AmberCinema) }
            }
        )
    }
}

@Composable
private fun GestureHudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    valueText: String,
    progress: Float,
    accent: Color
) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.width(210.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = ObsidianCardHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (isActive) AmberCinema.copy(alpha = 0.22f) else ObsidianCardHigh.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isActive) AmberCinema else OutlineSubtle),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) AmberCinema else TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) AmberCinema else TextPrimary
            )
        }
    }
}
