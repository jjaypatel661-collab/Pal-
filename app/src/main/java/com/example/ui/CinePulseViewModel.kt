package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.CinePulseApp
import com.example.data.MediaRepository
import com.example.data.download.DownloadSpeedInfo
import com.example.data.download.MediaDownloadManager
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AudioFxState
import com.example.data.model.DownloadStatus
import com.example.data.model.EqPreset
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.MediaSourceType
import com.example.data.model.VideoAspectMode
import com.example.player.MediaEngine
import com.example.player.PlayerUiState
import com.example.player.TrackOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All Media"),
    MOVIES("Movies & Video"),
    AUDIO("MP3 & Audio"),
    FAVORITES("Favorites")
}

class CinePulseViewModel(
    private val mediaRepository: MediaRepository,
    private val downloadManager: MediaDownloadManager,
    private val preferencesRepository: UserPreferencesRepository,
    val mediaEngine: MediaEngine
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val allMedia: StateFlow<List<MediaItemEntity>> = mediaRepository.allMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLibrary: StateFlow<List<MediaItemEntity>> = combine(
        allMedia,
        _searchQuery,
        _libraryFilter
    ) { items, query, filter ->
        items.filter { item ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.MOVIES -> item.kind == MediaKind.VIDEO
                LibraryFilter.AUDIO -> item.kind == MediaKind.AUDIO
                LibraryFilter.FAVORITES -> item.isFavorite
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subtitle.contains(q, ignoreCase = true) ||
                item.qualityBadge.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localLibraryItems: StateFlow<List<MediaItemEntity>> = combine(
        filteredLibrary
    ) { arr ->
        arr[0].filter { it.sourceType == MediaSourceType.LOCAL || it.downloadStatus == DownloadStatus.COMPLETED }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamItems: StateFlow<List<MediaItemEntity>> = combine(
        allMedia,
        _searchQuery
    ) { items, query ->
        val q = query.trim()
        items.filter { item ->
            item.sourceType == MediaSourceType.STREAM &&
                (q.isEmpty() || item.title.contains(q, ignoreCase = true) || item.subtitle.contains(q, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val offlineItems: StateFlow<List<MediaItemEntity>> = combine(allMedia) { arr ->
        arr[0].filter {
            it.downloadStatus == DownloadStatus.DOWNLOADING ||
                it.downloadStatus == DownloadStatus.PAUSED ||
                it.downloadStatus == DownloadStatus.QUEUED ||
                it.downloadStatus == DownloadStatus.COMPLETED ||
                it.downloadStatus == DownloadStatus.FAILED
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioFxState: StateFlow<AudioFxState> = preferencesRepository.audioFxState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioFxState())

    val playerState: StateFlow<PlayerUiState> = mediaEngine.playerState
    val downloadSpeeds: StateFlow<Map<String, DownloadSpeedInfo>> = downloadManager.speedMap

    init {
        viewModelScope.launch {
            mediaRepository.ensureSeeded()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun importLocalUris(uris: List<Uri>, onFirstImported: ((MediaItemEntity) -> Unit)? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var first: MediaItemEntity? = null
            uris.forEach { uri ->
                val imported = mediaRepository.importLocalUri(uri, takePersistable = true)
                if (first == null && imported != null) {
                    first = imported
                }
            }
            if (first != null) {
                _statusBanner.value = "Added ${uris.size} media file(s) to Library"
                onFirstImported?.invoke(first!!)
            }
        }
    }

    fun addCustomStream(title: String, url: String, playImmediately: Boolean, onReadyToPlay: (MediaItemEntity) -> Unit) {
        if (url.isBlank()) return
        viewModelScope.launch {
            val item = mediaRepository.addCustomStream(title, url)
            if (playImmediately) {
                playMedia(item)
                onReadyToPlay(item)
            } else {
                _statusBanner.value = "Saved stream: ${item.title}"
            }
        }
    }

    fun playMedia(item: MediaItemEntity, queue: List<MediaItemEntity> = filteredLibrary.value.ifEmpty { allMedia.value }) {
        val sameKindQueue = queue.filter { it.kind == item.kind }.ifEmpty { listOf(item) }
        mediaEngine.playItem(item, sameKindQueue)
    }

    fun togglePlayPause() = mediaEngine.togglePlayPause()
    fun seekTo(positionMs: Long) = mediaEngine.seekTo(positionMs)
    fun seekBy(deltaMs: Long) = mediaEngine.seekBy(deltaMs)
    fun skipNext() = mediaEngine.skipNext()
    fun skipPrevious() = mediaEngine.skipPrevious()
    fun toggleRepeatOne() = mediaEngine.toggleRepeatOne()
    fun toggleAbLoop() = mediaEngine.toggleAbLoopPoint()
    fun setSleepTimer(minutes: Int?) = mediaEngine.setSleepTimer(minutes)
    fun selectAudioTrack(option: TrackOption) = mediaEngine.selectAudioTrack(option)
    fun selectSubtitleTrack(option: TrackOption?) = mediaEngine.selectSubtitleTrack(option)
    fun stopMiniPlayer() = mediaEngine.stopAndClear()

    fun setVolumeBoostPercent(percent: Int) {
        viewModelScope.launch {
            preferencesRepository.setVolumeBoostPercent(percent)
        }
    }

    fun getSystemVolumePercent(): Int = mediaEngine.audioFxController.getSystemVolumePercent()

    fun setSystemVolumePercent(percent: Int) = mediaEngine.audioFxController.setSystemVolumePercent(percent)

    fun setScreenBrightness(brightness: Float) {
        viewModelScope.launch {
            preferencesRepository.setScreenBrightness(brightness)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setPlaybackSpeed(speed)
        }
    }

    fun setAspectMode(mode: VideoAspectMode) {
        viewModelScope.launch {
            preferencesRepository.setAspectMode(mode)
        }
    }

    fun cycleAspectMode() {
        val values = VideoAspectMode.entries
        val nextIndex = (values.indexOf(audioFxState.value.aspectMode) + 1) % values.size
        setAspectMode(values[nextIndex])
    }

    fun selectEqPreset(preset: EqPreset) {
        val (bands, bass) = mediaEngine.audioFxController.presetBandsAndBass(preset)
        viewModelScope.launch {
            preferencesRepository.setEqPreset(preset, bands, bass)
        }
    }

    fun updateCustomEqBand(index: Int, levelMb: Int) {
        val current = audioFxState.value.bandLevelsMb.toMutableList()
        if (index in current.indices) {
            current[index] = levelMb.coerceIn(-1500, 1500)
            viewModelScope.launch {
                preferencesRepository.setCustomBands(current)
            }
        }
    }

    fun setBassBoostStrength(strength: Int) {
        viewModelScope.launch {
            preferencesRepository.setBassBoostStrength(strength)
        }
    }

    fun setBackgroundAudioPlay(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBackgroundAudioPlay(enabled)
        }
    }

    fun getBandFrequenciesHz(): List<Int> = mediaEngine.audioFxController.getBandFrequenciesHz()

    fun startOrResumeDownload(item: MediaItemEntity) {
        downloadManager.startOrResumeDownload(item)
    }

    fun pauseDownload(id: String) {
        downloadManager.pauseDownload(id)
    }

    fun deleteOfflineDownload(item: MediaItemEntity) {
        downloadManager.deleteOfflineFile(item)
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            mediaRepository.toggleFavorite(item)
        }
    }

    fun removeItem(item: MediaItemEntity) {
        viewModelScope.launch {
            mediaRepository.removeItem(item)
        }
    }

    fun totalOfflineStorageBytes(): Long = downloadManager.getTotalOfflineStorageBytes()

    class Factory(private val app: CinePulseApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CinePulseViewModel(
                mediaRepository = app.mediaRepository,
                downloadManager = app.downloadManager,
                preferencesRepository = app.preferencesRepository,
                mediaEngine = app.mediaEngine
            ) as T
        }
    }
}
