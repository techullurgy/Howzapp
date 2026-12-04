package com.techullurgy.howzapp.server.conversation.domain.port

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.platform.domain.UserId

interface MessageRepository {
    /** False if the sender already stored a message with the same `localBatchId` in this conversation. */
    suspend fun insert(message: Message): Boolean

    /** [forUpdate] locks the message until the transaction ends (read-modify-write of its content). */
    suspend fun findById(conversationId: ConversationId, id: MessageId, forUpdate: Boolean = false): Message?

    suspend fun findByBatch(conversationId: ConversationId, senderId: UserId, localBatchId: String): Message?

    /** seqNo > [lastSeqNo], oldest first. */
    suspend fun after(conversationId: ConversationId, lastSeqNo: Long, limit: Int): List<Message>

    /** seqNo < [keySeqNo], newest first. */
    suspend fun before(conversationId: ConversationId, keySeqNo: Long, limit: Int): List<Message>

    /** Saves content, edited and deleted. */
    suspend fun update(message: Message)

    suspend fun setReaction(messageId: MessageId, reaction: Reaction)

    suspend fun removeReaction(messageId: MessageId, userId: UserId): Boolean

    suspend fun clearReactions(messageId: MessageId)

    suspend fun reactionsOf(messageIds: Collection<MessageId>): Map<MessageId, List<Reaction>>

    /** False if nothing changed. */
    suspend fun setStar(messageId: MessageId, userId: UserId, starred: Boolean): Boolean

    suspend fun starredAmong(userId: UserId, messageIds: Collection<MessageId>): Set<MessageId>

    /** Hides the message from [userId] (delete for me). False if it already was. */
    suspend fun hide(messageId: MessageId, userId: UserId): Boolean

    suspend fun hiddenAmong(userId: UserId, messageIds: Collection<MessageId>): Set<MessageId>
}
