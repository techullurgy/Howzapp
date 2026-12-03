package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored

@Dao
interface MessageUploadsDao {
    @Upsert
    suspend fun upsert(upload: MessageUploadsEntity)

    @Upsert
    suspend fun upsertAll(uploads: List<MessageUploadsEntity>)

    @Query("SELECT * FROM MessageUploadsEntity WHERE batchId = :batchId")
    suspend fun findByBatch(batchId: String): List<MessageUploadsEntity>

    @Query("SELECT * FROM MessageUploadsEntity WHERE batchId = :batchId AND uploadId = :uploadId")
    suspend fun find(batchId: String, uploadId: String): MessageUploadsEntity?

    @Query("UPDATE MessageUploadsEntity SET status = :status WHERE uploadId = :uploadId")
    suspend fun updateStatus(uploadId: String, status: MessageUploadStatusStored?)
}
