package com.techullurgy.howzapp.feature.chats.presentation.impl.starred

import androidx.compose.runtime.Immutable

/** One starred message in the list. */
@Immutable
internal data class StarredMessageUi(
    val messageId: String,
    val seqNo: Long,
    val senderName: String,
    val senderAvatarUrl: String?,
    /** What the message says (text, "Photo", "Poll: …"). */
    val preview: String,
    /** "Today", "Yesterday" or a date. */
    val dayLabel: String,
)

@Immutable
internal data class StarredMessagesUiState(
    val isLoading: Boolean = true,
    val items: List<StarredMessageUi> = emptyList(),
    /** A message being unstarred: its button is disabled. */
    val unstarring: String? = null,
    val error: String? = null,
)
