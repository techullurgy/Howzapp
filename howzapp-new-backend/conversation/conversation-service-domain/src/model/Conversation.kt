package com.techullurgy.howzapp.server.conversation.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

enum class ConversationType { DIRECT, GROUP }

data class Participant(val userId: UserId, val admin: Boolean, val joinedAt: Instant)

/**
 * A direct chat (exactly two participants, no admins, at most one per pair) or a group (title, optional icon,
 * admins). [lastSeqNo] is the seqNo of the newest message; seqNos grow by one per message within a conversation.
 */
data class Conversation(
    val id: ConversationId,
    val type: ConversationType,
    val title: String?,
    val avatarUrl: String?,
    val createdBy: UserId,
    val createdAt: Instant,
    val lastSeqNo: Long,
    val participants: List<Participant>,
) {
    val memberIds: Set<UserId> get() = participants.mapTo(linkedSetOf()) { it.userId }
    val adminIds: Set<UserId> get() = participants.filter { it.admin }.mapTo(linkedSetOf()) { it.userId }

    fun isMember(userId: UserId): Boolean = participants.any { it.userId == userId }

    fun isAdmin(userId: UserId): Boolean = participants.any { it.userId == userId && it.admin }

    /** The other user of a direct chat. */
    fun peerOf(viewer: UserId): UserId? =
        if (type == ConversationType.DIRECT) participants.firstOrNull { it.userId != viewer }?.userId else null

    companion object {
        const val MAX_TITLE = 100
        const val MAX_MEMBERS = 256
        const val MAX_AVATAR_URL = 2048

        /** The same for both orders, so a pair has one direct chat. */
        fun directKey(a: UserId, b: UserId): String = listOf(a.value, b.value).sorted().joinToString("|")
    }
}

/** A conversation as one participant sees it. */
data class ConversationView(
    val conversation: Conversation,
    val peerId: UserId?,
    val unreadCount: Int,
)
