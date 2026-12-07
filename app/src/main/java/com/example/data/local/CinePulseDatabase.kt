package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.MediaSourceType
import kotlinx.coroutines.flow.Flow

class MediaConverters {
    @TypeConverter
    fun fromMediaKind(value: MediaKind): String = value.name

    @TypeConverter
    fun toMediaKind(value: String): MediaKind = MediaKind.valueOf(value)

    @TypeConverter
    fun fromSourceType(value: MediaSourceType): String = value.name

    @TypeConverter
    fun toSourceType(value: String): MediaSourceType = MediaSourceType.valueOf(value)

    @TypeConverter
    fun fromDownloadStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus = DownloadStatus.valueOf(value)
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY lastPlayedAt DESC, addedAt DESC")
    fun observeAllMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaItemEntity?

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MediaItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(items: List<MediaItemEntity>)

    @Query(
        "UPDATE media_items SET lastPositionMs = :positionMs, durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END, lastPlayedAt = :playedAt WHERE id = :id"
    )
    suspend fun updatePlaybackProgress(id: String, positionMs: Long, durationMs: Long, playedAt: Long)

    @Query(
        "UPDATE media_items SET downloadStatus = :status, downloadedBytes = :downloadedBytes, fileSizeBytes = CASE WHEN :totalBytes > 0 THEN :totalBytes ELSE fileSizeBytes END, localFilePath = :localFilePath WHERE id = :id"
    )
    suspend fun updateDownloadState(
        id: String,
        status: DownloadStatus,
        downloadedBytes: Long,
        totalBytes: Long,
        localFilePath: String?
    )

    @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [MediaItemEntity::class], version = 1, exportSchema = false)
@TypeConverters(MediaConverters::class)
abstract class CinePulseDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
}
