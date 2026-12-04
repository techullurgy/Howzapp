package com.techullurgy.howzapp.feature.chats.domain.api.models

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/** The people of a conversation: the peer of a direct chat, every member of a group. */
val Conversation.memberIds: List<UserId>
    get() = when (this) {
        is Conversation.Direct -> listOf(UserId(to))
        is Conversation.Group -> participants.map { UserId(it.userId) }
    }

/** Every user a message names: its sender, who reacted, poll voters and the user of a group event. */
fun ConversationMessage.referencedUserIds(): Set<UserId> = buildSet {
    add(senderId)
    reactions.mapTo(this) { it.userId }
    when (val content = content) {
        is PollMessage -> content.options.forEach { addAll(it.voters) }
        is SystemMessage -> content.event.userId?.let(::add)
        else -> Unit
    }
}

/** True for group events (members, admins, name, icon): the stored group details are out of date after one. */
val ConversationMessage.changesConversation: Boolean
    get() = content is SystemMessage

private val SystemEvent.userId: UserId?
    get() = when (this) {
        is SystemEvent.UserJoined -> userId
        is SystemEvent.UserLeft -> userId
        is SystemEvent.AdminPromoted -> userId
        is SystemEvent.AdminRemoved -> userId
        is SystemEvent.GroupNameChanged, is SystemEvent.GroupIconChanged -> null
    }
