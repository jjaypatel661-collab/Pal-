package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.MediaCatalogSeeder
import com.example.data.local.MediaDao
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.MediaSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MediaRepository(
    private val context: Context,
    private val mediaDao: MediaDao
) {
    val allMedia: Flow<List<MediaItemEntity>> = mediaDao.observeAllMedia()

    fun observeItem(id: String): Flow<MediaItemEntity?> = mediaDao.observeById(id)

    suspend fun getById(id: String): MediaItemEntity? = mediaDao.getById(id)

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            if (mediaDao.countAll() == 0) {
                mediaDao.insertAllIfAbsent(MediaCatalogSeeder.initialStreams())
            }
        }
    }

    suspend fun importLocalUri(uri: Uri, takePersistable: Boolean = true): MediaItemEntity? {
        return withContext(Dispatchers.IO) {
            if (takePersistable) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }

            val resolver = context.contentResolver
            val rawMime = resolver.getType(uri) ?: guessMimeFromUri(uri.toString())
            var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Media"
            var fileSize = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx) ?: displayName
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            fileSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            var durationMs = 0L
            var width = 0
            var height = 0
            var artist: String? = null
            var hasVideo = rawMime.startsWith("video/")

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                val hasVideoMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                if (hasVideoMeta == "yes" || width > 0) hasVideo = true
            } catch (_: Exception) {
                // Fallback to extension/MIME inference if metadata retriever cannot inspect container
            } finally {
                runCatching { retriever.release() }
            }

            val ext = displayName.substringAfterLast('.', "").uppercase().ifBlank {
                if (hasVideo) "MP4" else "MP3"
            }
            val kind = if (hasVideo || isVideoExtension(ext)) MediaKind.VIDEO else MediaKind.AUDIO
            val qualityBadge = when {
                kind == MediaKind.AUDIO -> ext
                height >= 2160 || width >= 3840 -> "4K UHD"
                height >= 1440 -> "2K QHD"
                height >= 1080 -> "1080p HD"
                height >= 720 -> "720p HD"
                else -> ext
            }
            val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
            val subtitle = buildString {
                if (!artist.isNullOrBlank()) {
                    append(artist).append(" • ")
                }
                append("Device ").append(ext)
                if (width > 0 && height > 0) {
                    append(" • ${width}×${height}")
                }
            }

            val entity = MediaItemEntity(
                id = "local_${uri.toString().hashCode().toUInt()}",
                title = cleanTitle,
                subtitle = subtitle,
                uri = uri.toString(),
                kind = kind,
                sourceType = MediaSourceType.LOCAL,
                mimeType = rawMime,
                qualityBadge = qualityBadge,
                durationMs = durationMs,
                fileSizeBytes = fileSize,
                downloadStatus = DownloadStatus.IDLE,
                addedAt = System.currentTimeMillis()
            )
            mediaDao.upsert(entity)
            entity
        }
    }

    suspend fun addCustomStream(title: String, url: String, isAudioOnly: Boolean? = null): MediaItemEntity {
        return withContext(Dispatchers.IO) {
            val trimmedUrl = url.trim()
            val lower = trimmedUrl.lowercase()
            val inferredAudio = isAudioOnly ?: (
                lower.endsWith(".mp3") || lower.endsWith(".aac") ||
                    lower.endsWith(".flac") || lower.endsWith(".wav") ||
                    lower.endsWith(".ogg") || lower.endsWith(".m4a")
                )
            val kind = if (inferredAudio) MediaKind.AUDIO else MediaKind.VIDEO
            val badge = when {
                lower.contains(".m3u8") -> "HLS STREAM"
                lower.contains(".mpd") -> "DASH STREAM"
                lower.contains("rtsp://") -> "RTSP"
                lower.endsWith(".mkv") -> "MKV"
                lower.endsWith(".mp3") -> "MP3"
                lower.endsWith(".flac") -> "FLAC"
                else -> "HD STREAM"
            }
            val cleanTitle = title.trim().ifBlank {
                Uri.parse(trimmedUrl).lastPathSegment?.substringBeforeLast('.')?.ifBlank { "Custom Stream" }
                    ?: "Custom Stream"
            }
            val entity = MediaItemEntity(
                id = "stream_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                subtitle = "Network Stream • $badge",
                uri = trimmedUrl,
                kind = kind,
                sourceType = MediaSourceType.STREAM,
                mimeType = guessMimeFromUri(trimmedUrl),
                qualityBadge = badge,
                isFeaturedCatalog = false,
                addedAt = System.currentTimeMillis()
            )
            mediaDao.upsert(entity)
            entity
        }
    }

    suspend fun updatePlaybackProgress(id: String, positionMs: Long, durationMs: Long) {
        mediaDao.updatePlaybackProgress(id, positionMs, durationMs, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(item: MediaItemEntity) {
        mediaDao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun removeItem(item: MediaItemEntity) {
        withContext(Dispatchers.IO) {
            item.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            mediaDao.deleteById(item.id)
        }
    }

    private fun isVideoExtension(ext: String): Boolean {
        return ext.uppercase() in setOf("MP4", "MKV", "WEBM", "AVI", "MOV", "M4V", "3GP", "TS", "FLV", "WMV")
    }

    private fun guessMimeFromUri(uri: String): String {
        val lower = uri.lowercase()
        return when {
            lower.contains(".m3u8") -> "application/x-mpegURL"
            lower.contains(".mpd") -> "application/dash+xml"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".flac") -> "audio/flac"
            lower.endsWith(".aac") || lower.endsWith(".m4a") -> "audio/mp4"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".ogg") -> "audio/ogg"
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            else -> "video/mp4"
        }
    }
}
