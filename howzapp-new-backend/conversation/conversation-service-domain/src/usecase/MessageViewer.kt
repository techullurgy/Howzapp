package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageView
import com.techullurgy.howzapp.server.conversation.domain.model.Receipt
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service

/** Builds per-viewer message views (reactions, own star, delivery status / read flag) for a batch of messages. */
@Service
class MessageViewer(
    private val messages: MessageRepository,
    private val receipts: ReceiptRepository,
) {
    suspend fun views(viewer: UserId, conversation: Conversation, page: List<Message>): List<MessageView> {
        if (page.isEmpty()) return emptyList()
        val ids = page.map(Message::id)
        val reactions = messages.reactionsOf(ids)
        val starred = messages.starredAmong(viewer, ids)
        val hidden = messages.hiddenAmong(viewer, ids)
        val receiptsById = receipts.receiptsOf(ids)
        return page.map { message ->
            val mine = message.senderId == viewer
            val messageReceipts = receiptsById[message.id].orEmpty()
            MessageView(
                message = message,
                reactions = if (message.deleted || message.id in hidden) emptyList() else reactions[message.id].orEmpty().sortedBy { it.at },
                starred = message.id in starred,
                status = if (mine) deliveryStatus(message, conversation, messageReceipts) else null,
                isRead = if (mine) null else messageReceipts.any { it.userId == viewer && it.readAt != null },
                hiddenForMe = message.id in hidden,
            )
        }
    }

    companion object {
        /** READ / DELIVERED once every current recipient got there; SENT before (and when nobody else is left). */
        fun deliveryStatus(message: Message, conversation: Conversation, receipts: List<Receipt>): DeliveryStatus {
            val recipients = conversation.memberIds - message.senderId
            if (recipients.isEmpty()) return DeliveryStatus.SENT
            val byUser = receipts.associateBy(Receipt::userId)
            return when {
                recipients.all { byUser[it]?.readAt != null } -> DeliveryStatus.READ
                recipients.all { byUser[it]?.deliveredAt != null || byUser[it]?.readAt != null } -> DeliveryStatus.DELIVERED
                else -> DeliveryStatus.SENT
            }
        }
    }
}
