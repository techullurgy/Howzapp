package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.OwnerMetadata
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
