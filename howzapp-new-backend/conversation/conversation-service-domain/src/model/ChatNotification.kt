package com.techullurgy.howzapp.server.conversation.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** A hint pushed to one user's devices (they fetch the data over HTTP). */
data class ChatNotification(val recipient: UserId, val event: ChatEvent)

sealed interface ChatEvent {
    /** Something changed in the user's conversations: run a sync. */
    data object SyncTrigger : ChatEvent

    /** A message was edited, deleted, reacted to, voted on, starred, or its delivery status changed. */
    data class MessageUpdated(val conversationId: ConversationId, val messageId: MessageId) : ChatEvent

    /** The user fetched this message but never acknowledged delivery. */
    data class DeliveryReceiptRequired(val conversationId: ConversationId, val messageId: MessageId, val timestamp: Instant) : ChatEvent
}
