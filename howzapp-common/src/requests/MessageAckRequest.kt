package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/** Tells the server a message was delivered to, or read on, this device. */
@Serializable
data class MessageAckRequest(
    val conversationId: String,
    val messageId: String,
    val type: MessageAckTypeDto,
)

@Serializable
enum class MessageAckTypeDto {
    DELIVERED, READ
}
