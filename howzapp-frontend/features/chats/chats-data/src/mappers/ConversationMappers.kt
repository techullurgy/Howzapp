package com.techullurgy.howzapp.feature.chats.data.mappers

import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.ConversationTypeDto
import com.techullurgy.howzapp.feature.chats.db.models.GroupParticipantTypeStored
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationRelation
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationSummaryRelation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.ParticipantInfo
import kotlin.time.Instant

fun ConversationRelation.toConversation(): Conversation {
    return when {
        direct != null -> {
            Conversation.Direct(
                conversationId = conversation!!.id,
                to = direct!!.to
            )
        }
        group != null -> {
            Conversation.Group(
                conversationId = conversation!!.id,
                title = group!!.group.title,
                avatarUrl = group!!.group.avatarUrl,
                createdAt = group!!.group.createdAt,
                participants = group!!.participants.map {
                    ParticipantInfo(
                        userId = it.userId,
                        joinedAt = it.joinedAt,
                        type = when(it.type) {
                            GroupParticipantTypeStored.ADMIN -> GroupParticipantType.ADMIN
                            GroupParticipantTypeStored.MEMBER -> GroupParticipantType.MEMBER
                        }
                    )
                }
            )
        }
        else -> TODO()
    }
}
internal fun ConversationSummaryRelation.toConversationSummary(): ConversationSummary =
    ConversationSummary(
        conversation = conversation.toConversation(),
        lastMessage = lastMessage?.toConversationMessage(),
        unreadCount = unreadCount
    )

/**
 * A conversation as the server describes it. The server does not say when each member joined, so a group's members
 * all get the group's creation time (only used to order them).
 */
internal fun ConversationDto.toConversation(): Conversation = when (type) {
    ConversationTypeDto.DIRECT -> Conversation.Direct(
        conversationId = conversationId,
        to = checkNotNull(peerId) { "Direct conversation $conversationId has no peer" }
    )
    ConversationTypeDto.GROUP -> {
        val created = Instant.fromEpochMilliseconds(createdAt)
        Conversation.Group(
            conversationId = conversationId,
            title = title.orEmpty(),
            avatarUrl = avatarUrl,
            createdAt = created,
            participants = participants.map { userId ->
                ParticipantInfo(
                    userId = userId,
                    joinedAt = created,
                    type = if (userId in admins) GroupParticipantType.ADMIN else GroupParticipantType.MEMBER
                )
            }
        )
    }
}
