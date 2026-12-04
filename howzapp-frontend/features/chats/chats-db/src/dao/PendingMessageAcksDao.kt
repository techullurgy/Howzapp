package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageAcksEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageAcksStored
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingMessageAcksDao {
    @Upsert
    suspend fun upsert(ack: PendingMessageAcksEntity)

    @Query("SELECT * FROM PendingMessageAcksEntity WHERE isDone = 0")
    fun observeIncomplete(): Flow<List<PendingMessageAcksEntity>>

    @Query("UPDATE PendingMessageAcksEntity SET isDone = 1 WHERE id = :id")
    suspend fun markDone(id: String)

    /** Whether this ack was already queued (sent or not), so it is not queued twice. */
    @Query("""
        SELECT EXISTS(
            SELECT 1
            FROM PendingMessageAcksEntity
            WHERE conversationId = :conversationId
                  AND messageId = :messageId
                  AND type = :type
        )
    """)
    suspend fun exists(conversationId: String, messageId: String, type: MessageAcksStored): Boolean
}
