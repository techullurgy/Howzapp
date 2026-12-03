package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListItemUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationPreviewUi

/** The conversations list, stateless: loading, empty, or one [ConversationListItem] per conversation. */
@Composable
internal fun ConversationListContent(
    state: ConversationListUiState,
    onOpenConversation: (conversationId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        state.isLoading -> Unit
        state.items.isEmpty() -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AppText(
                text = "No conversations yet",
                style = TextStyle(color = AppThemeProvider.colors.messageCardOtherTintContentColor, fontSize = 16.sp)
            )
        }
        else -> LazyColumn(modifier = modifier.fillMaxSize()) {
            items(state.items, key = { it.conversationId }) { item ->
                ConversationListItem(
                    item = item,
                    onClick = { onOpenConversation(item.conversationId) }
                )
            }
        }
    }
}

private class ConversationListContentPreviewProvider : PreviewParameterProvider<ConversationListUiState> {
    private fun item(id: String, title: String, sender: String?, text: String, unread: Int, time: String?) =
        ConversationListItemUi(id, title, null, ConversationPreviewUi(sender, text), unread, time)

    override val values = sequenceOf(
        ConversationListUiState(isLoading = true),
        ConversationListUiState(isLoading = false, items = emptyList()),
        ConversationListUiState(
            isLoading = false,
            items = listOf(
                item("1", "Alice", null, "Are we still meeting at 5?", 3, "10:45"),
                item("2", "Weekend trip", "Bob", "Photo", 0, "Yesterday"),
                item("3", "Carol", "You", "See you there", 0, "3 Dec"),
                item("4", "Family", "Mom", "Dinner on Sunday?", 120, "14 Nov 2023"),
            )
        ),
    )
}

@Preview
@Composable
private fun ConversationListContentPreview(@PreviewParameter(ConversationListContentPreviewProvider::class) state: ConversationListUiState) {
    AppPreview { ConversationListContent(state, onOpenConversation = {}) }
}
