package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.runtime.Immutable

/** One row of the conversations list. */
@Immutable
internal data class ConversationListItemUi(
    val conversationId: String,
    val title: String,
    val avatarUrl: String?,
    val preview: ConversationPreviewUi,
    val unreadCount: Int,
    /** "10:45", "Yesterday", "3 Dec"; null while the conversation has no message. */
    val timeLabel: String?,
)

/**
 * The last-message line: [sender] is "You" (my message), the member's name (group) or null
 * (their message in a direct chat, system events, empty conversation).
 */
@Immutable
internal data class ConversationPreviewUi(
    val sender: String?,
    val text: String,
    val kind: Kind = Kind.Message,
) {
    enum class Kind { Message, Deleted, Empty }
}

/** Which conversations the list shows. */
internal enum class ConversationFilter { All, Unread }

/**
 * The list screen: [items] are the conversations that pass [filter]; [totalCount] and [unreadCount] count all
 * conversations (for the filter chips).
 */
@Immutable
internal data class ConversationListUiState(
    val isLoading: Boolean = true,
    val items: List<ConversationListItemUi> = emptyList(),
    val filter: ConversationFilter = ConversationFilter.All,
    val totalCount: Int = items.size,
    val unreadCount: Int = items.count { it.unreadCount > 0 },
)
