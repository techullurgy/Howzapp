package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef

/** Your text message being edited in the composer: enough to save the edit and show what it said. */
@Immutable
internal data class EditingMessage(
    val conversationId: String,
    val messageId: String,
    val seqNo: Long,
    val originalText: String,
) {
    val ref: MessageRef get() = MessageRef(conversationId, messageId, seqNo)
}
