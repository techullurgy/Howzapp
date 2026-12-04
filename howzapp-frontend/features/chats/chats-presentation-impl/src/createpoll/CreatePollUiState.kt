package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll

import androidx.compose.runtime.Immutable

/** Which poll the composer works on: a new one for [conversationId], or your poll [editMessageId] there. */
internal data class CreatePollTarget(val conversationId: String, val editMessageId: String? = null)

@Immutable
internal data class CreatePollUiState(
    /** Editing an existing poll: "Save" instead of "Send", and one or several answers can't change. */
    val isEditing: Boolean = false,
    /** The poll being edited is still being loaded. */
    val isLoading: Boolean = false,
    val multipleAnswers: Boolean = false,
    /** Another option field can be added (fewer than 12). */
    val canAddOption: Boolean = true,
    /** Option fields can be removed (more than 2). */
    val canRemoveOption: Boolean = false,
    /** A question and at least two filled options, all within their lengths. */
    val canSend: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null,
)
