package com.techullurgy.howzapp.feature.chats.db.dao

import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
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

    @Query("UPDATE ConversationMessageEntity SET starred = :starred WHERE conversation = :conversationId AND id = :messageId")
    suspend fun updateStarred(conversationId: String, messageId: String, starred: Boolean)

    /** Removes messages from this device (deleted for me). */
    @Query("DELETE FROM ConversationMessageEntity WHERE conversation = :conversationId AND id IN (:messageIds)")
    suspend fun deleteMessages(conversationId: String, messageIds: List<String>)

    /** The conversation's starred messages, newest first; re-emits when one is starred or unstarred. */
    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId AND starred = 1
        ORDER BY createdAt DESC, seqNo DESC
    """)
    fun observeStarred(conversationId: String): Flow<List<ConversationMessageEntity>>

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
        SELECT MIN(seqNo)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
    """)
    suspend fun getOldestSeqNo(conversationId: String): Long?

    @Query("""
        SELECT MAX(seqNo)
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
    """)
    suspend fun getLatestSeqNo(conversationId: String): Long?

    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId
        ORDER BY seqNo DESC
        LIMIT 1
    """)
    suspend fun findLatestMessage(conversationId: String): ConversationMessageEntity?

    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId AND isRead = 0
        ORDER BY seqNo ASC
        LIMIT 1
    """)
    suspend fun findFirstUnreadMessage(conversationId: String): ConversationMessageEntity?

    @Query("""
        SELECT *
        FROM ConversationMessageEntity
        WHERE conversation = :conversationId AND isRead = 0 AND seqNo <= :upToSeqNo
        ORDER BY seqNo ASC
    """)
    suspend fun findUnreadUpTo(conversationId: String, upToSeqNo: Long): List<ConversationMessageEntity>

    @Query("""
        UPDATE ConversationMessageEntity
        SET isRead = 1
        WHERE conversation = :conversationId AND isRead = 0 AND seqNo <= :upToSeqNo
    """)
    suspend fun markReadUpTo(conversationId: String, upToSeqNo: Long): Int

    @Query("UPDATE ConversationMessageEntity SET reactions = :reactions WHERE conversation = :conversationId AND id = :messageId")
    suspend fun updateReactions(conversationId: String, messageId: String, reactions: MessageReactionsStored): Int

    @Upsert
    suspend fun upsert(message: ConversationMessageEntity)

    @Upsert
    suspend fun upsertAll(messages: List<ConversationMessageEntity>)
}
