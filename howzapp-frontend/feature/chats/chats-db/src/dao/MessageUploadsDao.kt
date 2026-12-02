package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity

@Dao
interface MessageUploadsDao {
    @Upsert
    suspend fun upsert(upload: MessageUploadsEntity)

    @Query("SELECT * FROM MessageUploadsEntity WHERE batchId = :batchId")
    suspend fun findByBatch(batchId: String): List<MessageUploadsEntity>
}
