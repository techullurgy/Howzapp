package com.techullurgy.howzapp.fakeserver.chats

import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.ConversationTypeDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.dto.MessagePendingSyncDto
import com.techullurgy.howzapp.fakeserver.store.ConversationRecord
import com.techullurgy.howzapp.fakeserver.store.ConversationType
import com.techullurgy.howzapp.fakeserver.store.MessageRecord

/** Per-viewer message views. Run inside a store transaction; urls stay relative. */

/** Aggregate delivery state of a message for its sender: READ/DELIVERED once every recipient got there. */
fun MessageRecord.deliveryStatus(conversation: ConversationRecord): MessageDeliveryStatusDto {
    val recipients = conversation.participants - senderId
    return when {
        recipients.isEmpty() -> MessageDeliveryStatusDto.SENT
        recipients.all { it in readBy } -> MessageDeliveryStatusDto.READ
        recipients.all { it in deliveredTo || it in readBy } -> MessageDeliveryStatusDto.DELIVERED
        else -> MessageDeliveryStatusDto.SENT
    }
}

fun MessageRecord.viewFor(viewerId: String, conversation: ConversationRecord): MessageDto {
    val mine = senderId == viewerId
    val hidden = viewerId in hiddenFor
    return MessageDto(
        messageId = messageId,
        conversationId = conversationId,
        seqNo = seqNo,
        senderId = senderId,
        content = if (deleted || hidden) MessageContentDto.TextMessageDto("") else content,
        timestamp = timestamp,
        reactions = if (deleted || hidden) emptyList() else reactions.values.sortedBy { it.timestamp },
        replyTo = replyTo,
        forwarded = forwarded,
        edited = edited,
        starred = viewerId in starredBy,
        deleted = deleted,
        status = if (mine) deliveryStatus(conversation) else null,
        isRead = if (mine) null else viewerId in readBy,
        hiddenForMe = hidden,
    )
}

fun MessageRecord.pendingSyncFor(viewerId: String): MessagePendingSyncDto? {
    if (senderId == viewerId || deleted) return null
    val deliveryNeeded = viewerId !in deliveredTo && viewerId !in readBy
    val readNeeded = viewerId !in readBy
    if (!deliveryNeeded && !readNeeded) return null
    return MessagePendingSyncDto(conversationId, messageId, deliveryNeeded, readNeeded)
}

fun ConversationRecord.viewFor(viewerId: String): ConversationDto = ConversationDto(
    conversationId = conversationId,
    type = ConversationTypeDto.valueOf(type.name),
    peerId = if (type == ConversationType.DIRECT) participants.firstOrNull { it != viewerId } else null,
    title = title,
    avatarUrl = avatarUrl,
    participants = participants.toList(),
    admins = admins.toList(),
    createdBy = createdBy,
    createdAt = createdAt,
    lastSeqNo = lastSeqNo,
    unreadCount = messages.count { it.senderId != viewerId && !it.deleted && viewerId !in it.hiddenFor && viewerId !in it.readBy },
)
