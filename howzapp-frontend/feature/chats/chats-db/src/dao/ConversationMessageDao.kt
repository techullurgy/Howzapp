package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface ConversationMessageDao {
    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
        ORDER BY createdAt DESC, seqNo DESC
    """)
    fun pagingSource(conversationId: String): PagingSource<Int, ConversationMessageEntity>

    @Query("""
        SELECT EXISTS(
            SELECT 1
            FROM ConversationMessageEntity
            WHERE conversation = :conversationId
            LIMIT 1
        )
    """)
    suspend fun hasMessages(conversationId: String): Boolean

    @Query("""
        SELECT COUNT(*)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
          AND isRead = 0
    """)
    fun observeUnreadCount(conversationId: String): Flow<Int>

    /**
     * Returns the 0-based index (in DESC order) of the oldest unread message,
     * or null if there are no unread messages.
     */
    @Query("""
        SELECT COUNT(*)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
          AND (
              createdAt > (
                  SELECT createdAt
                  FROM ConversationMessageEntity
                  WHERE conversation = :conversationId AND isRead = 0
                  ORDER BY createdAt ASC, seqNo ASC
                  LIMIT 1
              )
              OR (
                  createdAt = (
                      SELECT createdAt
                      FROM ConversationMessageEntity
                      WHERE conversation = :conversationId AND isRead = 0
                      ORDER BY createdAt ASC, seqNo ASC
                      LIMIT 1
                  )
                  AND seqNo > (
                      SELECT seqNo
                      FROM ConversationMessageEntity
                      WHERE conversation = :conversationId AND isRead = 0
                      ORDER BY createdAt ASC, seqNo ASC
                      LIMIT 1
                  )
              )
          )
          AND EXISTS (
              SELECT 1
              FROM ConversationMessageEntity
              WHERE conversation = :conversationId AND isRead = 0
          )
    """)
    suspend fun getFirstUnreadOffset(conversationId: String): Int?

    /**
     * Returns the 0-based index (in DESC order) of [messageId] in [conversationId],
     * or null if the message is not in the local database yet.
     */
    @Query("""
        SELECT COUNT(*)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
          AND (
              createdAt > (
                  SELECT createdAt
                  FROM ConversationMessageEntity
                  WHERE conversation = :conversationId AND id = :messageId
                  LIMIT 1
              )
              OR (
                  createdAt = (
                      SELECT createdAt
                      FROM ConversationMessageEntity
                      WHERE conversation = :conversationId AND id = :messageId
                      LIMIT 1
                  )
                  AND seqNo > (
                      SELECT seqNo
                      FROM ConversationMessageEntity
                      WHERE conversation = :conversationId AND id = :messageId
                      LIMIT 1
                  )
              )
          )
          AND EXISTS (
              SELECT 1
              FROM ConversationMessageEntity
              WHERE conversation = :conversationId AND id = :messageId
          )
    """)
    suspend fun getMessageOffset(conversationId: String, messageId: String): Int?

    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId AND id = :messageId
        LIMIT 1
    """)
    suspend fun findMessage(conversationId: String, messageId: String): ConversationMessageEntity?

    @Query("""
        SELECT MIN(createdAt)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
    """)
    suspend fun getOldestTimestamp(conversationId: String): Long?

    @Upsert
    suspend fun upsert(message: ConversationMessageEntity)

    @Upsert
    suspend fun upsertAll(messages: List<ConversationMessageEntity>)
}
