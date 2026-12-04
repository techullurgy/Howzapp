package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

@Serializable
data class MessageDto(
    val messageId: String,
    val conversationId: String,
    val seqNo: Long,
    val senderId: String,
    val content: MessageContentDto,
    val timestamp: Long,
    val reactions: List<MessageReactionDto>,
    val replyTo: String?,
    val forwarded: Boolean,
    val edited: Boolean,
    val starred: Boolean,
    val deleted: Boolean,
    val status: MessageDeliveryStatusDto?,
    val isRead: Boolean?,
    /** The requester deleted it for themselves: clients drop it (its content is cleared). */
    val hiddenForMe: Boolean = false,
)

enum class MessageDeliveryStatusDto {
    SENT, DELIVERED, READ
}

@Serializable
data class MessageReactionDto(
    val emoji: String,
    val userId: String,
    val timestamp: Long
)