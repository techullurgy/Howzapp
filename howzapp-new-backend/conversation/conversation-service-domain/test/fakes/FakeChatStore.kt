package com.techullurgy.howzapp.server.conversation.domain.fakes

import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.conversation.domain.model.Receipt
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.KnownUserRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration = Duration.ofSeconds(1)) {
        instant += by
    }
}

class SequentialIds(private val prefix: String = "id") : IdGenerator {
    private var next = 0
    override fun newId(): String = "$prefix${++next}"
}

class RecordingNotifier : ChatNotifier {
    val sent = mutableListOf<ChatNotification>()
    override suspend fun notify(notifications: List<ChatNotification>) {
        sent += notifications
    }
    fun take(): List<ChatNotification> = sent.toList().also { sent.clear() }
}

/** All ports over one in-memory state, so derived queries (unread, pending) see the same data. */
class FakeChatStore : ConversationRepository, MessageRepository, ReceiptRepository, KnownUserRepository {
    val conversations = linkedMapOf<ConversationId, Conversation>()
    val directKeys = mutableMapOf<String, ConversationId>()
    val messages = mutableListOf<Message>()
    val reactions = mutableMapOf<MessageId, MutableMap<UserId, Reaction>>()
    val stars = mutableSetOf<Pair<MessageId, UserId>>()
    val receipts = mutableMapOf<Pair<MessageId, UserId>, Receipt>()
    val users = linkedSetOf<UserId>()

    // ---- conversations
    override suspend fun findById(id: ConversationId) = conversations[id]
    override suspend fun findDirect(directKey: String) = directKeys[directKey]?.let(conversations::get)
    override suspend fun create(conversation: Conversation, directKey: String?): Boolean {
        if (directKey != null) {
            if (directKey in directKeys) return false
            directKeys[directKey] = conversation.id
        }
        conversations[conversation.id] = conversation
        return true
    }
    override suspend fun conversationsOf(userId: UserId) = conversations.values.filter { it.isMember(userId) }
    override suspend fun updateGroup(id: ConversationId, title: String?, avatarUrl: String?) = change(id) { it.copy(title = title, avatarUrl = avatarUrl) }
    override suspend fun addParticipant(id: ConversationId, participant: Participant): Boolean {
        val c = conversations.getValue(id)
        if (c.isMember(participant.userId)) return false
        conversations[id] = c.copy(participants = c.participants + participant)
        return true
    }
    override suspend fun removeParticipant(id: ConversationId, userId: UserId): Boolean {
        val c = conversations.getValue(id)
        if (!c.isMember(userId)) return false
        conversations[id] = c.copy(participants = c.participants.filter { it.userId != userId })
        return true
    }
    override suspend fun setAdmin(id: ConversationId, userId: UserId, admin: Boolean): Boolean {
        val c = conversations.getValue(id)
        val p = c.participants.firstOrNull { it.userId == userId } ?: return false
        if (p.admin == admin) return false
        conversations[id] = c.copy(participants = c.participants.map { if (it.userId == userId) it.copy(admin = admin) else it })
        return true
    }
    override suspend fun nextSeqNo(id: ConversationId): Long {
        val c = conversations.getValue(id)
        conversations[id] = c.copy(lastSeqNo = c.lastSeqNo + 1)
        return c.lastSeqNo + 1
    }
    private fun change(id: ConversationId, f: (Conversation) -> Conversation) {
        conversations[id] = f(conversations.getValue(id))
    }

    // ---- messages
    override suspend fun insert(message: Message): Boolean {
        if (message.localBatchId != null && messages.any {
                it.conversationId == message.conversationId && it.senderId == message.senderId && it.localBatchId == message.localBatchId
            }) return false
        messages += message
        return true
    }
    override suspend fun findById(conversationId: ConversationId, id: MessageId, forUpdate: Boolean) =
        messages.firstOrNull { it.conversationId == conversationId && it.id == id }
    override suspend fun findByBatch(conversationId: ConversationId, senderId: UserId, localBatchId: String) =
        messages.firstOrNull { it.conversationId == conversationId && it.senderId == senderId && it.localBatchId == localBatchId }
    override suspend fun after(conversationId: ConversationId, lastSeqNo: Long, limit: Int) =
        messages.filter { it.conversationId == conversationId && it.seqNo > lastSeqNo }.sortedBy { it.seqNo }.take(limit)
    override suspend fun before(conversationId: ConversationId, keySeqNo: Long, limit: Int) =
        messages.filter { it.conversationId == conversationId && it.seqNo < keySeqNo }.sortedByDescending { it.seqNo }.take(limit)
    override suspend fun update(message: Message) {
        val i = messages.indexOfFirst { it.id == message.id }
        messages[i] = messages[i].copy(content = message.content, edited = message.edited, deleted = message.deleted)
    }
    override suspend fun setReaction(messageId: MessageId, reaction: Reaction) {
        reactions.getOrPut(messageId) { linkedMapOf() }[reaction.userId] = reaction
    }
    override suspend fun removeReaction(messageId: MessageId, userId: UserId) = reactions[messageId]?.remove(userId) != null
    override suspend fun clearReactions(messageId: MessageId) {
        reactions.remove(messageId)
    }
    override suspend fun reactionsOf(messageIds: Collection<MessageId>) =
        messageIds.associateWith { reactions[it]?.values?.toList().orEmpty() }.filterValues { it.isNotEmpty() }
    override suspend fun setStar(messageId: MessageId, userId: UserId, starred: Boolean) =
        if (starred) stars.add(messageId to userId) else stars.remove(messageId to userId)
    override suspend fun starredAmong(userId: UserId, messageIds: Collection<MessageId>) =
        messageIds.filter { (it to userId) in stars }.toSet()

    val hidden = mutableSetOf<Pair<MessageId, UserId>>()
    override suspend fun hide(messageId: MessageId, userId: UserId) = hidden.add(messageId to userId)
    override suspend fun hiddenAmong(userId: UserId, messageIds: Collection<MessageId>) =
        messageIds.filter { (it to userId) in hidden }.toSet()

    // ---- receipts
    private fun receipt(m: MessageId, u: UserId) = receipts[m to u] ?: Receipt(m, u)
    override suspend fun markFetched(userId: UserId, messageIds: Collection<MessageId>, at: Instant) = messageIds.forEach {
        val r = receipt(it, userId)
        receipts[it to userId] = r.copy(fetchedAt = r.fetchedAt ?: at)
    }
    override suspend fun markDelivered(messageId: MessageId, userId: UserId, at: Instant) {
        val r = receipt(messageId, userId)
        receipts[messageId to userId] = r.copy(deliveredAt = r.deliveredAt ?: at)
    }
    override suspend fun markRead(messageId: MessageId, userId: UserId, at: Instant) {
        val r = receipt(messageId, userId)
        receipts[messageId to userId] = r.copy(deliveredAt = r.deliveredAt ?: at, readAt = r.readAt ?: at)
    }
    override suspend fun receiptsOf(messageIds: Collection<MessageId>) =
        receipts.values.filter { it.messageId in messageIds }.groupBy { it.messageId }
    override suspend fun pendingFor(userId: UserId, conversationId: ConversationId, limit: Int) =
        messages.filter { it.conversationId == conversationId && it.senderId != userId && !it.deleted }
            .sortedBy { it.seqNo }
            .mapNotNull { m ->
                val r = receipts[m.id to userId]
                if (r?.readAt != null) null else PendingAck(conversationId, m.id, deliveryNeeded = r?.deliveredAt == null, readNeeded = true)
            }.take(limit)
    override suspend fun fetchedButUnacked(userId: UserId, limit: Int) = messages.filter { m ->
        val r = receipts[m.id to userId]
        m.senderId != userId && !m.deleted && r?.fetchedAt != null && r.deliveredAt == null && r.readAt == null
    }.take(limit)
    override suspend fun unreadCounts(userId: UserId, conversationIds: Collection<ConversationId>) =
        conversationIds.associateWith { id ->
            messages.count { it.conversationId == id && it.senderId != userId && !it.deleted && receipts[it.id to userId]?.readAt == null }
        }.filterValues { it > 0 }

    // ---- known users
    override suspend fun add(userId: UserId, at: Instant) {
        users += userId
    }
    override suspend fun existing(userIds: Collection<UserId>) = userIds.filter { it in users }.toSet()
}
