package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model

import androidx.compose.runtime.Immutable

/** Where an unsent message is in the send pipeline. */
@Immutable
sealed interface PendingSendState {
    /** Queued or being sent. */
    data object Sending : PendingSendState

    /** Its files are uploading; [percent] covers all of them. */
    data class Uploading(val percent: Int) : PendingSendState

    /** An earlier message in this conversation failed, so this one waits behind it. */
    data object WaitingForEarlier : PendingSendState

    data object Failed : PendingSendState

    data object Cancelled : PendingSendState

    val canRetryOrDelete: Boolean get() = this == Failed || this == Cancelled
}

/** An outbox message rendered like a sent one ([message] has a PENDING delivery status). */
@Immutable
data class PendingMessageUiItem(
    val outboxId: String,
    val message: MessageUiItem,
    val state: PendingSendState,
)
