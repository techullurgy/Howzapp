package com.techullurgy.howzapp.feature.chats.domain.api.models

import kotlin.time.Instant

/** An unsent message as shown in the conversation. */
data class OutboxMessage(
    val id: String,
    val conversationId: ConversationId,
    val batchId: String,
    val timestamp: Instant,
    val payload: OutboxMessageContent,
    val status: MessageOutboxStatus,
    val replyTo: String? = null,
)
