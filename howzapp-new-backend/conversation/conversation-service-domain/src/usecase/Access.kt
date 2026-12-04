package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.AdminsOnly
import com.techullurgy.howzapp.server.conversation.domain.ConversationNotFound
import com.techullurgy.howzapp.server.conversation.domain.MessageNotFound
import com.techullurgy.howzapp.server.conversation.domain.NotAGroup
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId

/** The conversation, if [actor] is in it; otherwise "not found" (its existence is not revealed). */
internal suspend fun ConversationRepository.memberConversation(actor: Actor, id: ConversationId): Conversation =
    findById(id)?.takeIf { it.isMember(actor.userId) } ?: throw ConversationNotFound()

internal suspend fun ConversationRepository.adminGroup(actor: Actor, id: ConversationId): Conversation {
    val conversation = memberConversation(actor, id)
    if (conversation.type != ConversationType.GROUP) throw NotAGroup()
    if (!conversation.isAdmin(actor.userId)) throw AdminsOnly()
    return conversation
}

internal suspend fun MessageRepository.existing(conversationId: ConversationId, id: MessageId, forUpdate: Boolean = false): Message =
    findById(conversationId, id, forUpdate) ?: throw MessageNotFound()

internal fun Collection<UserId>.notifyAll(event: ChatEvent) = map { ChatNotification(it, event) }

internal const val MAX_PAGE = 200

internal fun Int.asPageSize() = coerceIn(1, MAX_PAGE)

internal fun String.isHttpUrl(maxLength: Int): Boolean {
    if (length > maxLength) return false
    val uri = runCatching { java.net.URI(this) }.getOrNull() ?: return false
    return uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank()
}
