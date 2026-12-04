package com.techullurgy.howzapp.feature.chats.data.mappers

import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageActionEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import kotlin.time.Instant

internal fun PendingMessageAction.toEntity() = PendingMessageActionEntity(
    key = key,
    conversationId = message.conversationId,
    messageId = message.messageId,
    seqNo = message.seqNo,
    kind = kind.name,
    optionIds = optionIds.joinToString("\n"),
    createdAt = createdAt.toEpochMilliseconds(),
)

internal fun PendingMessageActionEntity.toPendingMessageAction() = PendingMessageAction(
    message = MessageRef(conversationId, messageId, seqNo),
    kind = PendingMessageActionKind.valueOf(kind),
    optionIds = if (optionIds.isEmpty()) emptyList() else optionIds.split("\n"),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
)
