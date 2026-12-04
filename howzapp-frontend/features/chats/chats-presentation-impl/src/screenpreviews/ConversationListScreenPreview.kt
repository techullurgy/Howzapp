package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationFilter
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListItemUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationPreviewUi

/** Every state of the conversation list screen (the Chats tab). */
internal class ConversationListScreenStates : ScreenPreviewParameterProvider<ConversationListUiState>() {
    private fun item(id: String, title: String, sender: String?, text: String, unread: Int, time: String?, avatar: String? = null) =
        ConversationListItemUi(id, title, avatar, ConversationPreviewUi(sender, text), unread, time)

    private val everyday = listOf(
        item("1", "Alice", null, "Are we still meeting at 5?", 3, "10:45", "https://example.com/alice.jpg"),
        item("2", "Weekend trip", "Bob", "Photo", 0, "Yesterday"),
        item("3", "Carol", "You", "See you there", 0, "3 Dec"),
        item("4", "Family", "Mom", "Dinner on Sunday?", 120, "14 Nov 2023"),
    )

    override val wideCases = listOf(
        "Conversations" shows ConversationListUiState(isLoading = false, items = everyday + everyday.map { it.copy(conversationId = it.conversationId + "b") }),
        "Loading" shows ConversationListUiState(isLoading = true),
    )

    override val cases = listOf(
        "Loading" shows ConversationListUiState(isLoading = true),
        "No conversations" shows ConversationListUiState(isLoading = false, items = emptyList()),
        "Conversations" shows ConversationListUiState(isLoading = false, items = everyday),
        "All read" shows ConversationListUiState(isLoading = false, items = everyday.map { it.copy(unreadCount = 0) }),
        "Unread filter" shows ConversationListUiState(
            isLoading = false,
            items = everyday.filter { it.unreadCount > 0 },
            filter = ConversationFilter.Unread,
            totalCount = everyday.size,
        ),
        "Unread filter, all caught up" shows ConversationListUiState(
            isLoading = false,
            items = emptyList(),
            filter = ConversationFilter.Unread,
            totalCount = everyday.size,
            unreadCount = 0,
        ),
        "Media and long previews" shows ConversationListUiState(
            isLoading = false,
            items = listOf(
                item("5", "Dave with a very long display name that is cut off", null, "Voice message (0:14)", 1, "11:02"),
                item("6", "Project team", "Erin", "Here is a much longer last message that does not fit on one line at all", 9, "09:15"),
                item("7", "Frank", "You", "Video", 0, "Yesterday"),
                item("8", "Grace", null, "Document: Q4-report.pdf", 0, null),
            ) + everyday
        ),
    )
}

@Preview
@Composable
private fun ConversationListScreenPreview(
    @PreviewParameter(ConversationListScreenStates::class) case: ScreenPreviewCase<ConversationListUiState>,
) = ConversationListScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun ConversationListScreenPreviewBody(case: ScreenPreviewCase<ConversationListUiState>) {
    ScreenPreview(case) { state -> ConversationListScreenContent(state, onOpenConversation = {}, onNewGroup = {}) }
}
