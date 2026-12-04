package com.techullurgy.howzapp.server.conversation.domain.port

import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.platform.domain.UserId

interface ConversationRepository {
    suspend fun findById(id: ConversationId): Conversation?

    suspend fun findDirect(directKey: String): Conversation?

    /** Stores a new conversation with its participants; false if [directKey] is taken (another request won the race). */
    suspend fun create(conversation: Conversation, directKey: String?): Boolean

    /** The user's conversations, oldest first. */
    suspend fun conversationsOf(userId: UserId): List<Conversation>

    suspend fun updateGroup(id: ConversationId, title: String?, avatarUrl: String?)

    /** False if already a member. */
    suspend fun addParticipant(id: ConversationId, participant: Participant): Boolean

    /** False if not a member. */
    suspend fun removeParticipant(id: ConversationId, userId: UserId): Boolean

    /** False if nothing changed. */
    suspend fun setAdmin(id: ConversationId, userId: UserId, admin: Boolean): Boolean

    /**
     * Reserves the next seqNo. Must run in the transaction that stores the message: it locks the conversation until
     * then, so messages of one conversation are numbered one at a time.
     */
    suspend fun nextSeqNo(id: ConversationId): Long
}
