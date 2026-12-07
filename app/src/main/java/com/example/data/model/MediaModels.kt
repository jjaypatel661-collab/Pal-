package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class MediaKind {
    VIDEO,
    AUDIO
}

enum class MediaSourceType {
    LOCAL,
    STREAM,
    OFFLINE_DOWNLOAD
}

enum class DownloadStatus {
    IDLE,
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

enum class EqPreset(val displayName: String) {
    NORMAL("Flat Studio"),
    CINEMA_SURROUND("Cinema HD"),
    BASS_BOOST("Deep Bass"),
    CRYSTAL_VOCAL("Clear Dialogue"),
    NIGHT_MODE("Night Theater"),
    CUSTOM("Custom")
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill Screen"),
    ZOOM("Zoom Crop"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

@Serializable
@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val uri: String,
    val localFilePath: String? = null,
    val artworkUrl: String? = null,
    val kind: MediaKind = MediaKind.VIDEO,
    val sourceType: MediaSourceType = MediaSourceType.STREAM,
    val mimeType: String = "video/mp4",
    val qualityBadge: String = "HD",
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val downloadStatus: DownloadStatus = DownloadStatus.IDLE,
    val isFavorite: Boolean = false,
    val isFeaturedCatalog: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L
) {
    val playableUri: String
        get() = if (downloadStatus == DownloadStatus.COMPLETED && !localFilePath.isNullOrBlank()) {
            "file://$localFilePath"
        } else {
            uri
        }

    val isOfflineAvailable: Boolean
        get() = sourceType == MediaSourceType.LOCAL ||
            (downloadStatus == DownloadStatus.COMPLETED && !localFilePath.isNullOrBlank())

    val downloadProgress: Float
        get() = if (fileSizeBytes > 0L) {
            (downloadedBytes.toFloat() / fileSizeBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class AudioFxState(
    val volumeBoostPercent: Int = 100, // 100 = 0dB normal, up to 200 = +15dB boost
    val eqPreset: EqPreset = EqPreset.CINEMA_SURROUND,
    val bandLevelsMb: List<Int> = listOf(200, 100, 0, 150, 300),
    val bassBoostStrength: Int = 250, // 0..1000
    val screenBrightness: Float = -1f, // -1f = system auto, 0.02f..1.0f manual
    val playbackSpeed: Float = 1.0f,
    val backgroundAudioPlay: Boolean = true,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT
)
