package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadEntity
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadStatusStored
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDownloadDao {

    @Upsert
    suspend fun upsert(download: MediaDownloadEntity)

    @Query("SELECT * FROM MediaDownloadEntity WHERE mediaId = :mediaId")
    suspend fun find(mediaId: String): MediaDownloadEntity?

    @Query("SELECT * FROM MediaDownloadEntity WHERE mediaId = :mediaId")
    fun observe(mediaId: String): Flow<MediaDownloadEntity?>

    /** Downloads that were started and have not finished. */
    @Query("SELECT * FROM MediaDownloadEntity WHERE status IN ('QUEUED', 'DOWNLOADING')")
    suspend fun findActive(): List<MediaDownloadEntity>

    @Query("UPDATE MediaDownloadEntity SET status = :status, progress = :progress, failureReason = :failureReason WHERE mediaId = :mediaId")
    suspend fun updateState(
        mediaId: String,
        status: MediaDownloadStatusStored,
        progress: Float?,
        failureReason: String?
    )

    @Query("DELETE FROM MediaDownloadEntity WHERE mediaId = :mediaId")
    suspend fun delete(mediaId: String)
}
