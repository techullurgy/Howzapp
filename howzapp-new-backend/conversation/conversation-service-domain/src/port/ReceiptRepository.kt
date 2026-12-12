package com.techullurgy.howzapp.server.conversation.domain.port

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.model.Receipt
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

interface ReceiptRepository {
    /** Notes that [messageIds] were served to [userId] (only the first time counts). */
    suspend fun markFetched(userId: UserId, messageIds: Collection<MessageId>, at: Instant)

    suspend fun markDelivered(messageId: MessageId, userId: UserId, at: Instant)

    /** Also counts as delivered. */
    suspend fun markRead(messageId: MessageId, userId: UserId, at: Instant)

    suspend fun receiptsOf(messageIds: Collection<MessageId>): Map<MessageId, List<Receipt>>

    /** Others' messages in the conversation, not deleted, that [userId] has not read (oldest first, at most [limit]). */
    suspend fun pendingFor(userId: UserId, conversationId: ConversationId, limit: Int): List<PendingAck>

    /** Others' messages, not deleted, served to [userId] but neither delivered nor read (oldest first). */
    suspend fun fetchedButUnacked(userId: UserId, limit: Int): List<Message>

    /** Per conversation: others' messages, not deleted, that [userId] has not read. Missing = 0. */
    suspend fun unreadCounts(userId: UserId, conversationIds: Collection<ConversationId>): Map<ConversationId, Int>
}
