package com.example.data.download

import android.content.Context
import com.example.data.local.MediaDao
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class DownloadSpeedInfo(
    val bytesPerSecond: Long = 0L,
    val errorMessage: String? = null
)

class MediaDownloadManager(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _speedMap = MutableStateFlow<Map<String, DownloadSpeedInfo>>(emptyMap())
    val speedMap: StateFlow<Map<String, DownloadSpeedInfo>> = _speedMap.asStateFlow()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    fun startOrResumeDownload(item: MediaItemEntity) {
        if (activeJobs[item.id]?.isActive == true) return
        val lowerUri = item.uri.lowercase()
        if (lowerUri.contains(".m3u8") || lowerUri.contains(".mpd") || lowerUri.startsWith("rtsp://")) {
            _speedMap.update {
                it + (item.id to DownloadSpeedInfo(errorMessage = "Adaptive live/HLS playlists stream online only. Use MP4/MKV/MP3 URLs for offline save."))
            }
            scope.launch {
                mediaDao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = 0L,
                    totalBytes = item.fileSizeBytes,
                    localFilePath = null
                )
            }
            return
        }

        val job = scope.launch {
            val ext = inferExtension(item)
            val tempFile = File(downloadsDir, "${item.id}.$ext.part")
            val finalFile = File(downloadsDir, "${item.id}.$ext")

            try {
                if (finalFile.exists() && finalFile.length() > 0L && item.downloadStatus == DownloadStatus.COMPLETED) {
                    mediaDao.updateDownloadState(
                        id = item.id,
                        status = DownloadStatus.COMPLETED,
                        downloadedBytes = finalFile.length(),
                        totalBytes = finalFile.length(),
                        localFilePath = finalFile.absolutePath
                    )
                    return@launch
                }

                val existingBytes = if (tempFile.exists()) tempFile.length() else 0L
                mediaDao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.DOWNLOADING,
                    downloadedBytes = existingBytes,
                    totalBytes = item.fileSizeBytes,
                    localFilePath = null
                )
                _speedMap.update { it + (item.id to DownloadSpeedInfo()) }

                val requestBuilder = Request.Builder().url(item.uri)
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("HTTP ${response.code}: ${response.message}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val isPartial = response.code == 206
                    val startOffset = if (isPartial) existingBytes else {
                        if (tempFile.exists()) tempFile.delete()
                        0L
                    }
                    val contentLength = body.contentLength()
                    val totalBytes = if (contentLength > 0L) startOffset + contentLength else item.fileSizeBytes

                    var downloaded = startOffset
                    var lastReportTime = System.currentTimeMillis()
                    var lastReportBytes = downloaded

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile, isPartial).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastReportTime
                                if (elapsed >= 300L) {
                                    val bps = ((downloaded - lastReportBytes) * 1000L) / elapsed.coerceAtLeast(1L)
                                    lastReportTime = now
                                    lastReportBytes = downloaded
                                    _speedMap.update { it + (item.id to DownloadSpeedInfo(bytesPerSecond = bps)) }
                                    mediaDao.updateDownloadState(
                                        id = item.id,
                                        status = DownloadStatus.DOWNLOADING,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        localFilePath = null
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) return@launch

                    if (finalFile.exists()) finalFile.delete()
                    val renamed = tempFile.renameTo(finalFile)
                    val targetPath = if (renamed) finalFile.absolutePath else tempFile.absolutePath
                    val finalSize = File(targetPath).length()

                    mediaDao.updateDownloadState(
                        id = item.id,
                        status = DownloadStatus.COMPLETED,
                        downloadedBytes = finalSize,
                        totalBytes = finalSize,
                        localFilePath = targetPath
                    )
                    _speedMap.update { it - item.id }
                }
            } catch (_: CancellationException) {
                val partialLen = if (tempFile.exists()) tempFile.length() else 0L
                mediaDao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.PAUSED,
                    downloadedBytes = partialLen,
                    totalBytes = item.fileSizeBytes,
                    localFilePath = null
                )
                _speedMap.update { it - item.id }
            } catch (e: Exception) {
                val partialLen = if (tempFile.exists()) tempFile.length() else 0L
                mediaDao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = partialLen,
                    totalBytes = item.fileSizeBytes,
                    localFilePath = null
                )
                _speedMap.update {
                    it + (item.id to DownloadSpeedInfo(errorMessage = e.localizedMessage ?: "Download failed"))
                }
            } finally {
                activeJobs.remove(item.id)
            }
        }
        activeJobs[item.id] = job
    }

    fun pauseDownload(id: String) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
    }

    fun deleteOfflineFile(item: MediaItemEntity) {
        activeJobs[item.id]?.cancel()
        activeJobs.remove(item.id)
        scope.launch {
            val ext = inferExtension(item)
            File(downloadsDir, "${item.id}.$ext.part").delete()
            File(downloadsDir, "${item.id}.$ext").delete()
            item.localFilePath?.let { File(it).delete() }
            mediaDao.updateDownloadState(
                id = item.id,
                status = DownloadStatus.IDLE,
                downloadedBytes = 0L,
                totalBytes = item.fileSizeBytes,
                localFilePath = null
            )
            _speedMap.update { it - item.id }
        }
    }

    fun getTotalOfflineStorageBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun inferExtension(item: MediaItemEntity): String {
        val path = item.uri.substringBefore('?').lowercase()
        return when {
            path.endsWith(".mp3") -> "mp3"
            path.endsWith(".flac") -> "flac"
            path.endsWith(".aac") -> "aac"
            path.endsWith(".m4a") -> "m4a"
            path.endsWith(".mkv") -> "mkv"
            path.endsWith(".webm") -> "webm"
            path.endsWith(".mov") -> "mov"
            item.kind == MediaKind.AUDIO -> "mp3"
            else -> "mp4"
        }
    }
}
