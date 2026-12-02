package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.SenderUi
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

internal fun unknownUser(userId: String): User = User(
    userId = UserId(userId),
    profileUrl = null,
    userExistType = UserExistType.OTHER,
    contact = userId,
    name = null,
    onlineStatus = UserOnlineStatus.None
)

internal fun ConversationMessage.toMessageUiItem(user: User?): MessageUiItem {
    val isYou = user?.userExistType == UserExistType.OWNER

    val owner = when {
        content is SystemMessage || senderId == UserId("SYSTEM") -> OwnerMetadata.System
        isYou -> OwnerMetadata.Person.You(
            sender = SenderUi(
                userId = senderId.id,
                name = "You",
                color = "",
                profileUrl = user.profileUrl,
            ),
            deliveryStatus = when (status) {
                MessageDeliveryStatus.SENT, null -> OwnerMetadata.MessageReceiverStatus.SENT
                MessageDeliveryStatus.DELIVERED -> OwnerMetadata.MessageReceiverStatus.RECEIVED
                MessageDeliveryStatus.READ -> OwnerMetadata.MessageReceiverStatus.READ
            }
        )
        else -> OwnerMetadata.Person.Other(
            sender = SenderUi(
                userId = senderId.id,
                name = user?.displayName ?: "Anonymous",
                color = "",
                profileUrl = user?.profileUrl,
            ),
            readStatus = when (isRead) {
                true -> OwnerMetadata.MessageReadStatus.READ
                false, null -> OwnerMetadata.MessageReadStatus.UNREAD
            }
        )
    }

    return MessageUiItem(
        id = id.id,
        conversationId = conversationId.id,
        seqNo = seqNo,
        owner = owner,
        content = content,
        timestamp = timestamp,
        reactions = reactions,
        replyTo = replyTo?.id,
        forwarded = forwarded,
        edited = edited,
        starred = starred,
        deleted = deleted
    )
}

internal fun instantFormatToString(instant: Instant): String {
    val date = instant.toLocalDateTime().date
    val today = Clock.System.now().toLocalDateTime().date
    val dateDifference = date.daysUntil(today)
    if (dateDifference == 0) {
        return "Today"
    }
    if (abs(dateDifference) == 1) {
        return "Yesterday"
    }

    return date.format(
        LocalDate.Format {
            day()
            char(' ')
            monthName(MonthNames.ENGLISH_ABBREVIATED)
            if (date.year != today.year) {
                char(' ')
                year()
            }
        }
    )
}

internal fun Instant.toLocalDateTime(): LocalDateTime = toLocalDateTime(TimeZone.currentSystemDefault())

/**
 * Outbox messages as list items, newest first (the list is reverse-laid-out). Mirrors the send
 * order rule: once a message failed or was cancelled, every later one waits behind it.
 */
internal fun List<OutboxMessage>.toPendingMessageUiItems(): List<PendingMessageUiItem> {
    var blocked = false
    return sortedWith(compareBy<OutboxMessage>({ it.timestamp }, { it.id }))
        .map { outbox ->
            val state = when {
                outbox.status == MessageOutboxStatus.FAILED -> { blocked = true; PendingSendState.Failed }
                outbox.status == MessageOutboxStatus.CANCELLED -> { blocked = true; PendingSendState.Cancelled }
                blocked -> PendingSendState.WaitingForEarlier
                else -> outbox.payload.uploadStatuses.values.uploadPercentOrNull()
                    ?.let { PendingSendState.Uploading(it) }
                    ?: PendingSendState.Sending
            }
            PendingMessageUiItem(
                outboxId = outbox.id,
                message = MessageUiItem(
                    id = "outbox_${outbox.id}",
                    conversationId = outbox.conversationId.id,
                    seqNo = Long.MAX_VALUE,
                    owner = OwnerMetadata.Person.You(
                        sender = SenderUi(userId = "", name = "You", color = "", profileUrl = null),
                        deliveryStatus = OwnerMetadata.MessageReceiverStatus.PENDING
                    ),
                    content = outbox.payload.content,
                    timestamp = outbox.timestamp,
                    reactions = emptyList(),
                    replyTo = outbox.replyTo,
                    forwarded = false,
                    edited = false,
                    starred = false,
                    deleted = false
                ),
                state = state
            )
        }
        .asReversed()
}

/** Average progress of uploads still running, or null when none is. */
private fun Collection<MessageUploadStatus>.uploadPercentOrNull(): Int? {
    if (none { it is MessageUploadStatus.Initiated || it is MessageUploadStatus.Uploading }) return null
    return map {
        when (it) {
            is MessageUploadStatus.Uploading -> it.progress
            is MessageUploadStatus.Completed -> 100f
            else -> 0f
        }
    }.average().toInt().coerceIn(0, 100)
}

/** "last seen today at 10:45", "last seen yesterday at 21:03", "last seen 3 Dec at 08:15". */
internal fun formatLastSeen(
    lastSeen: Instant,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val seen = lastSeen.toLocalDateTime(timeZone)
    val today = now.toLocalDateTime(timeZone).date
    val time = "${seen.hour.toString().padStart(2, '0')}:${seen.minute.toString().padStart(2, '0')}"
    val day = when (seen.date.daysUntil(today)) {
        0 -> "today"
        1 -> "yesterday"
        else -> seen.date.format(
            LocalDate.Format {
                day(padding = Padding.NONE)
                char(' ')
                monthName(MonthNames.ENGLISH_ABBREVIATED)
                if (seen.date.year != today.year) {
                    char(' ')
                    year()
                }
            }
        )
    }
    return "last seen $day at $time"
}
