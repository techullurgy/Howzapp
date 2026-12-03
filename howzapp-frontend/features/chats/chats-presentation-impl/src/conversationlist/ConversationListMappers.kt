package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.previewText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toLocalDateTime
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

/** Ids of every user a summary needs a name for: the direct peer and the last message's sender. */
internal fun ConversationSummary.requiredUserIds(): Set<String> = buildSet {
    (conversation as? Conversation.Direct)?.let { add(it.to) }
    lastMessage?.let { add(it.senderId.id) }
}

/**
 * @param ownerId the signed-in user's id, null when it is not stored yet (nothing is "You" then).
 * @param users the users found for [requiredUserIds]; a missing one is shown by its id / "Someone".
 */
internal fun ConversationSummary.toListItemUi(
    ownerId: String?,
    users: Map<String, User>,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): ConversationListItemUi {
    val (title, avatarUrl) = when (val c = conversation) {
        is Conversation.Direct -> {
            val peer = users[c.to]
            (peer?.displayName ?: c.to) to peer?.profileUrl
        }
        is Conversation.Group -> c.title to c.avatarUrl
    }

    return ConversationListItemUi(
        conversationId = conversationId,
        title = title,
        avatarUrl = avatarUrl,
        preview = lastMessagePreview(ownerId, users),
        unreadCount = unreadCount,
        timeLabel = lastMessage?.let { formatListTimestamp(it.timestamp, now, timeZone) },
    )
}

/**
 * Direct: just the text, "You" when I sent it. Group: the sender's name, or "You", in front.
 * System events have no sender.
 */
private fun ConversationSummary.lastMessagePreview(
    ownerId: String?,
    users: Map<String, User>
): ConversationPreviewUi {
    val message = lastMessage ?: return ConversationPreviewUi(
        sender = null,
        text = "No messages yet",
        kind = ConversationPreviewUi.Kind.Empty
    )

    val nameOf = { id: String -> users[id]?.displayName ?: id }
    val isSystem = message.content is SystemMessage
    val fromMe = ownerId != null && message.senderId.id == ownerId

    val sender = when {
        isSystem -> null
        fromMe -> "You"
        conversation is Conversation.Group -> users[message.senderId.id]?.displayName ?: "Someone"
        else -> null
    }

    return if (message.deleted) {
        ConversationPreviewUi(sender, "This message was deleted", ConversationPreviewUi.Kind.Deleted)
    } else {
        ConversationPreviewUi(sender, message.content.previewText(nameOf))
    }
}

internal val ConversationPreviewUi.displayText: String
    get() = if (sender != null) "$sender: $text" else text

/** "10:45" today, "Yesterday", "3 Dec", and "3 Dec 2024" for another year. */
internal fun formatListTimestamp(
    instant: Instant,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val time = instant.toLocalDateTime(timeZone)
    val today = now.toLocalDateTime(timeZone).date
    return when (time.date.daysUntil(today)) {
        0 -> "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
        1 -> "Yesterday"
        else -> time.date.format(
            LocalDate.Format {
                day(padding = Padding.NONE)
                char(' ')
                monthName(MonthNames.ENGLISH_ABBREVIATED)
                if (time.date.year != today.year) {
                    char(' ')
                    year()
                }
            }
        )
    }
}
