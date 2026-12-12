package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model

import androidx.compose.runtime.Immutable

@Immutable
data class SenderUi(
    val userId: String,
    val name: String,
    val color: String,
    val profileUrl: String?,
)

@Immutable
sealed interface OwnerMetadata {

    sealed interface Person : OwnerMetadata {
        val sender: SenderUi

        data class You(
            override val sender: SenderUi,
            val deliveryStatus: MessageReceiverStatus
        ) : Person

        data class Other(
            override val sender: SenderUi,
            val readStatus: MessageReadStatus,
        ) : Person
    }

    data object System : OwnerMetadata

    enum class MessageReceiverStatus {
        /** Still in the outbox: not on the server yet. */
        PENDING, SENT, RECEIVED, READ
    }

    enum class MessageReadStatus {
        UNREAD, READ
    }
}
