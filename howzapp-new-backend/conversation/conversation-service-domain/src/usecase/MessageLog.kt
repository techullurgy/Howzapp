package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service

/** Appends messages to a conversation. Callers run it inside their transaction (see [ConversationRepository.nextSeqNo]). */
@Service
class MessageLog(
    private val conversations: ConversationRepository,
    private val messages: MessageRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    suspend fun append(
        conversationId: ConversationId,
        senderId: UserId,
        content: MessageContent,
        replyTo: MessageId? = null,
        localBatchId: String? = null,
    ): Appended {
        val message = Message(
            id = MessageId(ids.newId()),
            conversationId = conversationId,
            seqNo = conversations.nextSeqNo(conversationId),
            senderId = senderId,
            content = content,
            timestamp = clock.now(),
            replyTo = replyTo,
            localBatchId = localBatchId,
        )
        if (messages.insert(message)) return Appended(message, created = true)
        // A concurrent resend got there first (the seqNo reserved here stays unused; seqNos may have gaps).
        val stored = localBatchId?.let { messages.findByBatch(conversationId, senderId, it) }
        return Appended(checkNotNull(stored) { "Message insert refused without a duplicate" }, created = false)
    }

    suspend fun system(conversationId: ConversationId, actor: UserId, event: SystemEvent): Message =
        append(conversationId, actor, MessageContent.System(event)).message
}

data class Appended(val message: Message, val created: Boolean)
