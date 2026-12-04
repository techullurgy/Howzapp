package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service

enum class AckType { DELIVERED, READ }

/** Delivery and read receipts. The sender hears about them only when the message's overall status changes. */
@Service
class ReceiptService(
    private val conversations: ConversationRepository,
    private val messages: MessageRepository,
    private val receipts: ReceiptRepository,
    private val notifier: ChatNotifier,
    private val clock: Clock,
) {
    suspend fun ack(actor: Actor, conversationId: ConversationId, messageId: MessageId, type: AckType) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId)
        if (message.senderId == actor.userId) return
        val before = MessageViewer.deliveryStatus(message, conversation, receipts.receiptsOf(listOf(messageId))[messageId].orEmpty())
        val now = clock.now()
        when (type) {
            AckType.DELIVERED -> receipts.markDelivered(messageId, actor.userId, now)
            AckType.READ -> receipts.markRead(messageId, actor.userId, now)
        }
        val after = MessageViewer.deliveryStatus(message, conversation, receipts.receiptsOf(listOf(messageId))[messageId].orEmpty())
        if (after != before) {
            notifier.notify(listOf(ChatNotification(message.senderId, ChatEvent.MessageUpdated(conversationId, messageId))))
        }
    }

    /** On connect: ask the user's devices to acknowledge messages they were served but never acknowledged. */
    suspend fun requestMissingReceipts(userId: UserId) {
        val missing = receipts.fetchedButUnacked(userId, MAX_REQUESTED)
        if (missing.isEmpty()) return
        notifier.notify(
            missing.map { ChatNotification(userId, ChatEvent.DeliveryReceiptRequired(it.conversationId, it.id, it.timestamp)) },
        )
    }

    companion object {
        const val MAX_REQUESTED = 500
    }
}
