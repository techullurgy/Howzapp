package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.db.relations.OutboxMessageRelation
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface ConversationMessageOutboxDao {

    @Upsert
    suspend fun upsert(entry: ConversationMessageOutboxEntity)

    @Query("SELECT * FROM ConversationMessageOutboxEntity WHERE id = :outboxId")
    suspend fun findById(outboxId: String): ConversationMessageOutboxEntity?

    @Query("SELECT * FROM ConversationMessageOutboxEntity WHERE batchId = :batchId")
    suspend fun findByBatchId(batchId: String): ConversationMessageOutboxEntity?

    /** Every entry not yet sent, across conversations, including FAILED and CANCELLED. */
    @Query("""
        SELECT *
        FROM ConversationMessageOutboxEntity
        WHERE status <> 'COMPLETED'
        ORDER BY timestamp ASC, id ASC
    """)
    fun observeIncomplete(): Flow<List<ConversationMessageOutboxEntity>>

    @Transaction
    @Query("""
        SELECT * 
        FROM ConversationMessageOutboxEntity 
        WHERE conversationId = :conversationId
               AND status <> 'COMPLETED'
        ORDER BY timestamp ASC, id ASC
    """)
    fun observeOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessageRelation>>

    @Query("""
        UPDATE ConversationMessageOutboxEntity
        SET status = 'COMPLETED', updateTime = :updateTime
        WHERE id = :outboxId
    """)
    suspend fun markCompleted(outboxId: String, updateTime: Instant)

    @Query("""
        UPDATE ConversationMessageOutboxEntity
        SET status = :status, updateTime = :updateTime
        WHERE batchId = :batchId
    """)
    suspend fun updateStatusByBatchId(batchId: String, status: MessageOutboxStatusStored, updateTime: Instant)

    /** True when the batch's entry is CANCELLED or no longer exists (deleted). */
    @Query("""
        SELECT NOT EXISTS(
            SELECT 1
            FROM ConversationMessageOutboxEntity
            WHERE batchId = :batchId
                  AND status <> 'CANCELLED'
        )
    """)
    fun observeIsBatchCancelledOrDeleted(batchId: String): Flow<Boolean>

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
