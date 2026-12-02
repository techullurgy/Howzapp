package com.techullurgy.howzapp.feature.status.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.status.db.entities.StatusOutboxEntity
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import com.techullurgy.howzapp.feature.status.db.models.StatusOutboxStatusStored
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface StatusOutboxDao {
    @Upsert
    suspend fun upsert(entry: StatusOutboxEntity)

    @Query("SELECT * FROM StatusOutboxEntity WHERE id = :id")
    suspend fun find(id: String): StatusOutboxEntity?

    @Query("SELECT COUNT(*) FROM StatusOutboxEntity")
    suspend fun countIncomplete(): Int

    /** The status being created (PENDING or FAILED), if any. At most one exists. */
    @Query("""
        SELECT *
        FROM StatusOutboxEntity
        ORDER BY createdAt ASC, id ASC
        LIMIT 1
    """)
    fun observeIncomplete(): Flow<StatusOutboxEntity?>

    @Query("UPDATE StatusOutboxEntity SET status = :status, updateTime = :updateTime WHERE id = :id")
    suspend fun updateStatus(id: String, status: StatusOutboxStatusStored, updateTime: Instant)

    @Query("UPDATE StatusOutboxEntity SET uploadProgress = :progress WHERE id = :id")
    suspend fun updateUploadProgress(id: String, progress: Float?)

    /** The file is uploaded: the content now carries the public url and nothing is left to upload. */
    @Query("""
        UPDATE StatusOutboxEntity
        SET content = :content, localMediaIdentifier = NULL, uploadProgress = NULL, updateTime = :updateTime
        WHERE id = :id
    """)
    suspend fun updateUploaded(id: String, content: StatusContentStored, updateTime: Instant)

    /** Only a FAILED entry can be put back to PENDING. */
    @Query("""
        UPDATE StatusOutboxEntity
        SET status = 'PENDING', uploadProgress = NULL, updateTime = :updateTime
        WHERE id = :id AND status = 'FAILED'
    """)
    suspend fun resetFailedToPending(id: String, updateTime: Instant): Int

    @Query("DELETE FROM StatusOutboxEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM StatusOutboxEntity WHERE id = :id AND status = 'FAILED'")
    suspend fun deleteFailed(id: String): Int
}
