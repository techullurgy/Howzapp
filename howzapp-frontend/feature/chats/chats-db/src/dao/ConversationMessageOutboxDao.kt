package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.relations.OutboxMessageRelation
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface ConversationMessageOutboxDao {

    @Upsert
    suspend fun upsert(entry: ConversationMessageOutboxEntity)

    @Query("SELECT * FROM ConversationMessageOutboxEntity WHERE id = :outboxId")
    suspend fun findById(outboxId: String): ConversationMessageOutboxEntity?

    @Transaction
    @Query("""
        SELECT * 
        FROM ConversationMessageOutboxEntity 
        WHERE conversationId = :conversationId
               AND status <> 'COMPLETED'
    """)
    fun observeOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessageRelation>>

    /** Uploads of the entry are removed by the MessageUploadsEntity foreign-key cascade. */
    @Query("""
        DELETE FROM ConversationMessageOutboxEntity
        WHERE id = :outboxId
              AND status IN ('FAILED', 'CANCELLED')
    """)
    suspend fun deleteFailedOrCancelled(outboxId: String): Int

    @Query("""
        UPDATE ConversationMessageOutboxEntity
        SET status = 'PENDING', updateTime = :updateTime
        WHERE id = :outboxId
              AND status IN ('FAILED', 'CANCELLED')
    """)
    suspend fun resetFailedOrCancelledToPending(outboxId: String, updateTime: Instant): Int
}