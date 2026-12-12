package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationParticipantsCrossRef
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationRelation
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationSummaryRelation
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {

    @Transaction
    @Query("""SELECT * FROM ConversationEntity WHERE id = :conversationId""")
    fun observeConversation(conversationId: String): Flow<ConversationRelation?>

    /**
     * Every conversation with its newest message and unread count, newest activity first;
     * conversations without messages come last. Re-emits when any of those tables change.
     */
    @Transaction
    @Query("""
        SELECT c.id AS conversationId,
               (SELECT m.id FROM ConversationMessageEntity m
                 WHERE m.conversation = c.id
                 ORDER BY m.createdAt DESC, m.seqNo DESC LIMIT 1) AS lastMessageId,
               (SELECT COUNT(*) FROM ConversationMessageEntity u
                 WHERE u.conversation = c.id AND u.isRead = 0) AS unreadCount
        FROM ConversationEntity c
        ORDER BY (SELECT MAX(l.createdAt) FROM ConversationMessageEntity l WHERE l.conversation = c.id) DESC,
                 c.id ASC
    """)
    fun observeConversationSummaries(): Flow<List<ConversationSummaryRelation>>

    @Transaction
    @Query("""SELECT * FROM ConversationEntity WHERE id = :conversationId""")
    suspend fun findConversation(conversationId: String): ConversationRelation?

    @Upsert
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Upsert
    suspend fun upsertDirectConversation(conversation: DirectConversationEntity)

    @Upsert
    suspend fun upsertGroupConversation(conversation: GroupConversationEntity)

    @Upsert
    suspend fun upsertGroupParticipants(vararg refs: GroupConversationParticipantsCrossRef)

    /** Drops members who are no longer in the group (left or removed). */
    @Query("""DELETE FROM GroupConversationParticipantsCrossRef WHERE conversationId = :conversationId AND userId NOT IN (:userIds)""")
    suspend fun deleteGroupParticipantsNotIn(conversationId: String, userIds: List<String>)
}