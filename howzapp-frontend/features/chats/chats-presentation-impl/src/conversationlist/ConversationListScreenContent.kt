package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListContent

/**
 * The whole conversation list screen (Chats tab), stateless. [ConversationListScreen] binds it to
 * [ConversationListViewModel]; screen previews draw it directly (`screenpreviews/ConversationListScreenPreview.kt`).
 */
@Composable
internal fun ConversationListScreenContent(
    state: ConversationListUiState,
    onOpenConversation: (conversationId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        modifier = modifier.fillMaxSize()
    ) {
        ConversationListContent(
            state = state,
            onOpenConversation = onOpenConversation,
            modifier = Modifier.padding(it)
        )
    }
}
