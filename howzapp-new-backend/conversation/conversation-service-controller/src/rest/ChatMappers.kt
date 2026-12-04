package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.ConversationTypeDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.dto.MessagePendingSyncDto
import com.techullurgy.howzapp.common.dto.MessageReactionDto
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationView
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.MessageView
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.usecase.AckType

/** A deleted message is sent with empty text and no reactions (its place in the chat stays). */
internal fun MessageView.toDto() = MessageDto(
    messageId = message.id.value,
    conversationId = message.conversationId.value,
    seqNo = message.seqNo,
    senderId = message.senderId.value,
    content = if (message.deleted || hiddenForMe) MessageContentDto.TextMessageDto("") else message.content.toDto(),
    timestamp = message.timestamp.toEpochMilli(),
    reactions = reactions.map { MessageReactionDto(it.emoji, it.userId.value, it.at.toEpochMilli()) },
    replyTo = message.replyTo?.value,
    forwarded = message.forwarded,
    edited = message.edited,
    starred = starred,
    deleted = message.deleted,
    status = status?.let {
        when (it) {
            DeliveryStatus.SENT -> MessageDeliveryStatusDto.SENT
            DeliveryStatus.DELIVERED -> MessageDeliveryStatusDto.DELIVERED
            DeliveryStatus.READ -> MessageDeliveryStatusDto.READ
        }
    },
    isRead = isRead,
    hiddenForMe = hiddenForMe,
)

internal fun PendingAck.toDto() = MessagePendingSyncDto(conversationId.value, messageId.value, deliveryNeeded, readNeeded)

internal fun ConversationView.toDto() = ConversationDto(
    conversationId = conversation.id.value,
    type = when (conversation.type) {
        ConversationType.DIRECT -> ConversationTypeDto.DIRECT
        ConversationType.GROUP -> ConversationTypeDto.GROUP
    },
    peerId = peerId?.value,
    title = conversation.title,
    avatarUrl = conversation.avatarUrl,
    participants = conversation.participants.map { it.userId.value },
    admins = conversation.adminIds.map { it.value },
    createdBy = conversation.createdBy.value,
    createdAt = conversation.createdAt.toEpochMilli(),
    lastSeqNo = conversation.lastSeqNo,
    unreadCount = unreadCount,
)

internal fun MessageAckTypeDto.toDomain() = when (this) {
    MessageAckTypeDto.DELIVERED -> AckType.DELIVERED
    MessageAckTypeDto.READ -> AckType.READ
}
