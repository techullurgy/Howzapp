package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem

/** What to tell the user when an edit, delete, star or vote failed. */
internal fun MessageActionError.toMessage(): String = when (this) {
    MessageActionError.NoConnection -> "No connection. Nothing was changed."
    MessageActionError.NotAllowed -> "That message can't be changed anymore."
    MessageActionError.Rejected -> "That change isn't possible."
    MessageActionError.Unknown -> "Something went wrong. Please try again."
}

internal val MessageUiItem.ref: MessageRef get() = MessageRef(conversationId, id, seqNo)

/** An unsent message (`outbox_…`) has no server copy that could be changed. */
internal val MessageUiItem.isStored: Boolean get() = !id.startsWith("outbox_")
