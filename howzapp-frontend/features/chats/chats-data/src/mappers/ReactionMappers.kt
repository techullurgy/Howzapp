package com.techullurgy.howzapp.feature.chats.data.mappers

import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageReactionEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import kotlin.time.Instant

internal fun PendingMessageReactionEntity.toPendingMessageReaction(): PendingMessageReaction = PendingMessageReaction(
    id = id,
    conversationId = conversationId,
    messageId = messageId,
    emoji = emoji,
    createdAt = Instant.fromEpochMilliseconds(createdAt)
)

internal fun PendingMessageReaction.toPendingMessageReactionEntity(): PendingMessageReactionEntity = PendingMessageReactionEntity(
    id = id,
    conversationId = conversationId,
    messageId = messageId,
    emoji = emoji,
    createdAt = createdAt.toEpochMilliseconds()
)
