package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.MediaRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AudioFxState
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean
)

data class PlayerUiState(
    val currentItem: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoCodecLabel: String = "",
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val repeatOne: Boolean = false,
    val sleepTimerRemainingMinutes: Int? = null,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class MediaEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val mediaRepository: MediaRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val audioFxController = AudioFxController(context)

    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private var latestFxState = AudioFxState()

    init {
        scope.launch {
            preferencesRepository.audioFxState.collect { fx ->
                latestFxState = fx
                exoPlayer?.let { player ->
                    if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                        audioFxController.attachToSession(player.audioSessionId, fx)
                    }
                    if (player.playbackParameters.speed != fx.playbackSpeed) {
                        player.playbackParameters = PlaybackParameters(fx.playbackSpeed)
                    }
                }
            }
        }
    }

    fun getOrCreatePlayer(): ExoPlayer {
        exoPlayer?.let { return it }

        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            setEnableDecoderFallback(true)
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_500, 3_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playerState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startProgressLoop() else persistCurrentPosition()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _playerState.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = player.duration.coerceAtLeast(0L)
                    )
                }
                if (playbackState == Player.STATE_READY) {
                    val sid = player.audioSessionId
                    if (sid != C.AUDIO_SESSION_ID_UNSET) {
                        audioFxController.attachToSession(sid, latestFxState)
                    }
                    extractVideoFormatInfo(player)
                }
                if (playbackState == Player.STATE_ENDED) {
                    persistCurrentPosition()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    audioFxController.attachToSession(audioSessionId, latestFxState)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                updateTracks(tracks)
                extractVideoFormatInfo(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val mediaId = mediaItem?.mediaId ?: return
                val matched = _playerState.value.queue.firstOrNull { it.id == mediaId }
                if (matched != null) {
                    _playerState.update {
                        it.copy(
                            currentItem = matched,
                            abLoopStartMs = null,
                            abLoopEndMs = null,
                            errorMessage = null
                        )
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _playerState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Unable to decode or reach stream."
                    )
                }
            }
        })

        exoPlayer = player
        ensureSessionServiceBound()
        return player
    }

    private fun ensureSessionServiceBound() {
        runCatching {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            future.addListener({}, ContextCompat.getMainExecutor(context))
        }
    }

    fun playItem(item: MediaItemEntity, queue: List<MediaItemEntity> = listOf(item), startFromSaved: Boolean = true) {
        val player = getOrCreatePlayer()
        val effectiveQueue = if (queue.any { it.id == item.id }) queue else listOf(item) + queue
        val startIndex = effectiveQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)

        val mediaItems = effectiveQueue.map { entry ->
            MediaItem.Builder()
                .setMediaId(entry.id)
                .setUri(Uri.parse(entry.playableUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.title)
                        .setSubtitle(entry.subtitle)
                        .setArtworkUri(entry.artworkUrl?.let { Uri.parse(it) })
                        .build()
                )
                .build()
        }

        val resumeMs = if (startFromSaved && item.lastPositionMs > 3_000L &&
            (item.durationMs <= 0L || item.lastPositionMs < item.durationMs - 5_000L)
        ) {
            item.lastPositionMs
        } else 0L

        _playerState.update {
            it.copy(
                currentItem = item,
                queue = effectiveQueue,
                errorMessage = null,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
        }

        player.setMediaItems(mediaItems, startIndex, resumeMs)
        player.playbackParameters = PlaybackParameters(latestFxState.playbackSpeed)
        player.prepare()
        player.play()
        startProgressLoop()
    }

    fun togglePlayPause() {
        val player = getOrCreatePlayer()
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        val clamped = positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L))
        player.seekTo(clamped)
        _playerState.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    fun skipNext() {
        exoPlayer?.let {
            if (it.hasNextMediaItem()) it.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        exoPlayer?.let {
            if (it.currentPosition > 4_000L) {
                it.seekTo(0L)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPreviousMediaItem()
            } else {
                it.seekTo(0L)
            }
        }
    }

    fun toggleRepeatOne() {
        val player = exoPlayer ?: return
        val nextRepeat = !_playerState.value.repeatOne
        player.repeatMode = if (nextRepeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _playerState.update { it.copy(repeatOne = nextRepeat) }
    }

    fun selectAudioTrack(option: TrackOption) {
        val player = exoPlayer ?: return
        val audioGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val group = audioGroups.getOrNull(option.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
    }

    fun selectSubtitleTrack(option: TrackOption?) {
        val player = exoPlayer ?: return
        val builder = player.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val textGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
            val group = textGroups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        player.trackSelectionParameters = builder.build()
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _playerState.update { it.copy(sleepTimerRemainingMinutes = null) }
            return
        }
        _playerState.update { it.copy(sleepTimerRemainingMinutes = minutes) }
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0 && isActive) {
                delay(60_000L)
                remaining -= 1
                _playerState.update { it.copy(sleepTimerRemainingMinutes = remaining.takeIf { m -> m > 0 }) }
            }
            exoPlayer?.pause()
        }
    }

    fun toggleAbLoopPoint() {
        val player = exoPlayer ?: return
        val current = player.currentPosition
        val state = _playerState.value
        when {
            state.abLoopStartMs == null -> _playerState.update { it.copy(abLoopStartMs = current, abLoopEndMs = null) }
            state.abLoopEndMs == null -> {
                if (current > state.abLoopStartMs + 500L) {
                    _playerState.update { it.copy(abLoopEndMs = current) }
                } else {
                    _playerState.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
                }
            }
            else -> _playerState.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
        }
    }

    fun stopAndClear() {
        persistCurrentPosition()
        progressJob?.cancel()
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        _playerState.update { PlayerUiState() }
    }

    fun onAppBackgrounded() {
        val item = _playerState.value.currentItem ?: return
        val player = exoPlayer ?: return
        val allowBg = item.kind == MediaKind.AUDIO || latestFxState.backgroundAudioPlay
        if (!allowBg && player.isPlaying) {
            player.pause()
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive) {
                val player = exoPlayer
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    val buf = player.bufferedPosition.coerceAtLeast(0L)

                    val loopStart = _playerState.value.abLoopStartMs
                    val loopEnd = _playerState.value.abLoopEndMs
                    if (loopStart != null && loopEnd != null && pos >= loopEnd) {
                        player.seekTo(loopStart)
                    }

                    _playerState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf,
                            isPlaying = player.isPlaying
                        )
                    }

                    tick++
                    if (tick % 10 == 0 && player.isPlaying) {
                        persistCurrentPosition()
                    }
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val current = _playerState.value.currentItem ?: return
        val player = exoPlayer ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(0L)
        scope.launch(Dispatchers.IO) {
            mediaRepository.updatePlaybackProgress(current.id, pos, dur)
        }
    }

    private fun extractVideoFormatInfo(player: ExoPlayer) {
        val format = player.videoFormat
        if (format != null) {
            val codec = format.sampleMimeType?.substringAfter('/')?.uppercase() ?: ""
            val fps = if (format.frameRate > 0f) " ${format.frameRate.toInt()}fps" else ""
            _playerState.update {
                it.copy(
                    videoWidth = format.width.coerceAtLeast(0),
                    videoHeight = format.height.coerceAtLeast(0),
                    videoCodecLabel = listOfNotNull(
                        if (format.height > 0) "${format.height}p" else null,
                        codec.ifBlank { null },
                        fps.ifBlank { null }
                    ).joinToString(" • ")
                )
            }
        }
    }

    private fun updateTracks(tracks: Tracks) {
        val audioList = mutableListOf<TrackOption>()
        val subList = mutableListOf<TrackOption>()

        val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        audioGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val label = fmt.label ?: fmt.language?.uppercase() ?: "Audio Track ${audioList.size + 1}"
                audioList += TrackOption(
                    groupIndex = gIdx,
                    trackIndex = tIdx,
                    label = "$label (${fmt.channelCount}ch)",
                    language = fmt.language,
                    isSelected = group.isTrackSelected(tIdx)
                )
            }
        }

        val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
        textGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${subList.size + 1}"
                subList += TrackOption(
                    groupIndex = gIdx,
                    trackIndex = tIdx,
                    label = label,
                    language = fmt.language,
                    isSelected = group.isTrackSelected(tIdx)
                )
            }
        }

        _playerState.update {
            it.copy(audioTracks = audioList, subtitleTracks = subList)
        }
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        audioFxController.release()
        exoPlayer?.release()
        exoPlayer = null
    }
}
