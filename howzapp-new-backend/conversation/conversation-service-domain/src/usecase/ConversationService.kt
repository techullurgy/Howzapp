package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.AdminsOnly
import com.techullurgy.howzapp.server.conversation.domain.CannotChatWithSelf
import com.techullurgy.howzapp.server.conversation.domain.GroupFull
import com.techullurgy.howzapp.server.conversation.domain.InvalidGroup
import com.techullurgy.howzapp.server.conversation.domain.NotAGroup
import com.techullurgy.howzapp.server.conversation.domain.ParticipantNotFound
import com.techullurgy.howzapp.server.conversation.domain.UnknownUsers
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationView
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.KnownUserRepository
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Conversations and group management. Group changes leave a system message in the chat and trigger a sync for
 * everyone affected.
 */
@Service
class ConversationService(
    private val conversations: ConversationRepository,
    private val receipts: ReceiptRepository,
    private val users: KnownUserRepository,
    private val log: MessageLog,
    private val notifier: ChatNotifier,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    suspend fun list(actor: Actor): List<ConversationView> {
        val mine = conversations.conversationsOf(actor.userId)
        val unread = receipts.unreadCounts(actor.userId, mine.map { it.id })
        return mine.map { ConversationView(it, it.peerOf(actor.userId), unread[it.id] ?: 0) }
    }

    suspend fun get(actor: Actor, id: ConversationId): ConversationView = view(actor, conversations.memberConversation(actor, id))

    /** The actor's direct chat with [peer], created on first use. */
    suspend fun createDirect(actor: Actor, peer: UserId): ConversationView {
        if (peer == actor.userId) throw CannotChatWithSelf()
        requireKnown(listOf(peer))
        val key = Conversation.directKey(actor.userId, peer)
        conversations.findDirect(key)?.let { return view(actor, it) }
        val now = clock.now()
        val created = Conversation(
            id = ConversationId(ids.newId()),
            type = ConversationType.DIRECT,
            title = null,
            avatarUrl = null,
            createdBy = actor.userId,
            createdAt = now,
            lastSeqNo = 0,
            participants = listOf(Participant(actor.userId, admin = false, now), Participant(peer, admin = false, now)),
        )
        val stored = if (conversations.create(created, key)) created else checkNotNull(conversations.findDirect(key))
        return view(actor, stored)
    }

    /** A group of the actor (its admin) and [memberIds]; everyone gets a "joined" message and a sync. */
    @Transactional
    suspend fun createGroup(actor: Actor, title: String, memberIds: List<UserId>, avatarUrl: String?): ConversationView {
        val name = validTitle(title)
        val members = (listOf(actor.userId) + memberIds).distinct()
        if (members.size > Conversation.MAX_MEMBERS) throw GroupFull()
        requireKnown(members - actor.userId)
        val now = clock.now()
        val group = Conversation(
            id = ConversationId(ids.newId()),
            type = ConversationType.GROUP,
            title = name,
            avatarUrl = avatarUrl?.let(::validAvatar),
            createdBy = actor.userId,
            createdAt = now,
            lastSeqNo = 0,
            participants = members.map { Participant(it, admin = it == actor.userId, now) },
        )
        conversations.create(group, directKey = null)
        members.forEach { log.system(group.id, actor.userId, SystemEvent.UserJoined(it)) }
        notifier.notify(members.notifyAll(ChatEvent.SyncTrigger))
        return get(actor, group.id)
    }

    /** Renames the group and/or changes its icon (admins). Unchanged values are ignored. */
    @Transactional
    suspend fun updateGroup(actor: Actor, id: ConversationId, title: String?, avatarUrl: String?): ConversationView {
        val group = conversations.adminGroup(actor, id)
        val newTitle = title?.let(::validTitle)?.takeIf { it != group.title }
        val newAvatar = avatarUrl?.let(::validAvatar)?.takeIf { it != group.avatarUrl }
        if (newTitle == null && newAvatar == null) return view(actor, group)
        conversations.updateGroup(id, newTitle ?: group.title, newAvatar ?: group.avatarUrl)
        newTitle?.let { log.system(id, actor.userId, SystemEvent.GroupNameChanged(group.title.orEmpty(), it)) }
        newAvatar?.let { log.system(id, actor.userId, SystemEvent.GroupIconChanged(it)) }
        notifier.notify(group.memberIds.notifyAll(ChatEvent.SyncTrigger))
        return get(actor, id)
    }

    @Transactional
    suspend fun addParticipant(actor: Actor, id: ConversationId, userId: UserId) {
        val group = conversations.adminGroup(actor, id)
        if (group.isMember(userId)) return
        if (group.participants.size >= Conversation.MAX_MEMBERS) throw GroupFull()
        requireKnown(listOf(userId))
        conversations.addParticipant(id, Participant(userId, admin = false, clock.now()))
        log.system(id, actor.userId, SystemEvent.UserJoined(userId))
        notifier.notify((group.memberIds + userId).notifyAll(ChatEvent.SyncTrigger))
    }

    /**
     * An admin removes [userId], or a member removes themselves (leaves). When the last admin goes, the longest-standing
     * remaining member becomes admin.
     */
    @Transactional
    suspend fun removeParticipant(actor: Actor, id: ConversationId, userId: UserId) {
        val group = conversations.memberConversation(actor, id)
        if (group.type != ConversationType.GROUP) throw NotAGroup()
        if (userId != actor.userId && !group.isAdmin(actor.userId)) throw AdminsOnly()
        if (!group.isMember(userId)) throw ParticipantNotFound()
        log.system(id, actor.userId, SystemEvent.UserLeft(userId))
        conversations.removeParticipant(id, userId)
        val remaining = group.participants.filter { it.userId != userId }
        if (group.isAdmin(userId) && remaining.none { it.admin }) {
            remaining.minByOrNull { it.joinedAt }?.let { heir ->
                conversations.setAdmin(id, heir.userId, admin = true)
                log.system(id, heir.userId, SystemEvent.AdminPromoted(heir.userId))
            }
        }
        notifier.notify(group.memberIds.notifyAll(ChatEvent.SyncTrigger))
    }

    @Transactional
    suspend fun setAdmin(actor: Actor, id: ConversationId, userId: UserId, admin: Boolean) {
        val group = conversations.adminGroup(actor, id)
        if (!group.isMember(userId)) throw ParticipantNotFound()
        if (!conversations.setAdmin(id, userId, admin)) return
        log.system(id, actor.userId, if (admin) SystemEvent.AdminPromoted(userId) else SystemEvent.AdminRemoved(userId))
        notifier.notify(group.memberIds.notifyAll(ChatEvent.SyncTrigger))
    }

    private suspend fun view(actor: Actor, conversation: Conversation): ConversationView {
        val unread = receipts.unreadCounts(actor.userId, listOf(conversation.id))[conversation.id] ?: 0
        return ConversationView(conversation, conversation.peerOf(actor.userId), unread)
    }

    private suspend fun requireKnown(userIds: Collection<UserId>) {
        if (userIds.isEmpty()) return
        if (users.existing(userIds).size != userIds.toSet().size) throw UnknownUsers()
    }

    private fun validTitle(title: String): String =
        title.trim().takeIf { it.length in 1..Conversation.MAX_TITLE } ?: throw InvalidGroup("Title must be 1..${Conversation.MAX_TITLE} characters")

    private fun validAvatar(url: String): String =
        url.takeIf { it.isHttpUrl(Conversation.MAX_AVATAR_URL) } ?: throw InvalidGroup("Icon must be an http(s) url")
}
