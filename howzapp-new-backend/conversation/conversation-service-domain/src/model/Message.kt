package com.techullurgy.howzapp.server.conversation.domain.model

import java.time.Duration
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/**
 * A message. [localBatchId] is the sender device's id for it (a resend with the same id returns the stored message).
 * A deleted message keeps its place (seqNo) but loses its content and reactions for everyone.
 */
data class Message(
    val id: MessageId,
    val conversationId: ConversationId,
    val seqNo: Long,
    val senderId: UserId,
    val content: MessageContent,
    val timestamp: Instant,
    val replyTo: MessageId? = null,
    val forwarded: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val localBatchId: String? = null,
) {
    companion object {
        const val MAX_TEXT = 65_536
        const val MAX_BATCH_ID = 64

        /** Text messages and polls can be edited this long after sending (the clients use the same limits). */
        val EDIT_WINDOW: Duration = Duration.ofMinutes(15)

        /** Deleting for everyone is possible this long after sending; deleting for yourself always is. */
        val DELETE_FOR_EVERYONE_WINDOW: Duration = Duration.ofDays(2)
    }
}

/** What a message carries. The service has rules only for text, polls and system events; the rest is kept as is. */
sealed interface MessageContent {
    data class Text(val text: String) : MessageContent

    /** [closed] by its sender: the votes stay, no more are taken. */
    data class Poll(
        val question: String,
        val options: List<PollOption>,
        val multipleAnswers: Boolean,
        val closed: Boolean = false,
    ) : MessageContent {
        companion object {
            const val MIN_OPTIONS = 2
            const val MAX_OPTIONS = 12
        }
    }

    /** Written by the service itself (group changes); clients can't send them. */
    data class System(val event: SystemEvent) : MessageContent

    /**
     * Media, location, contact, call, sticker…: stored and returned unchanged. [kind] names it (e.g. `image`), [body] is
     * its encoded form, owned by the adapters.
     */
    data class Other(val kind: String, val body: String) : MessageContent
}

data class PollOption(val id: String, val title: String, val voters: List<UserId> = emptyList())

/** One option of an edited poll: an existing [id] keeps its votes, null adds a new option. */
data class PollOptionEdit(val id: String?, val title: String)

sealed interface SystemEvent {
    data class UserJoined(val userId: UserId) : SystemEvent
    data class UserLeft(val userId: UserId) : SystemEvent
    data class GroupNameChanged(val oldName: String, val newName: String) : SystemEvent
    data class GroupIconChanged(val iconUrl: String) : SystemEvent
    data class AdminPromoted(val userId: UserId) : SystemEvent
    data class AdminRemoved(val userId: UserId) : SystemEvent
}

data class Reaction(val userId: UserId, val emoji: String, val at: Instant) {
    companion object {
        const val MAX_EMOJI = 32
    }
}

/** One recipient's progress with one message: served to them (fetched), delivered to a device, read. */
data class Receipt(
    val messageId: MessageId,
    val userId: UserId,
    val fetchedAt: Instant? = null,
    val deliveredAt: Instant? = null,
    val readAt: Instant? = null,
)

/** The sender's view of how far a message got: DELIVERED / READ once every current recipient got there. */
enum class DeliveryStatus { SENT, DELIVERED, READ }

/**
 * A message as one participant sees it: [status] only for their own messages, [isRead] only for others'. A deleted
 * message has no reactions.
 */
data class MessageView(
    val message: Message,
    val reactions: List<Reaction>,
    val starred: Boolean,
    val status: DeliveryStatus?,
    val isRead: Boolean?,
    /** The viewer deleted it for themselves: shown without content or reactions, and clients drop it. */
    val hiddenForMe: Boolean = false,
)

/** An incoming message this user has not acknowledged yet. */
data class PendingAck(
    val conversationId: ConversationId,
    val messageId: MessageId,
    val deliveryNeeded: Boolean,
    val readNeeded: Boolean,
)

/** One page of a conversation for the catch-up sync, with the acks the user still owes in it. */
data class SyncPage(
    val conversationId: ConversationId,
    val messages: List<MessageView>,
    val pendingAcks: List<PendingAck>,
)
