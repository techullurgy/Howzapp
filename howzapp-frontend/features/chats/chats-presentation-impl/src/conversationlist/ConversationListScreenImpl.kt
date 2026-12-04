package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationListScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory

@Factory
internal class IConversationListScreenImpl : IConversationListScreen {
    @Composable
    override operator fun invoke(onOpenConversation: (conversationId: String) -> Unit, onNewGroup: () -> Unit) {
        ConversationListScreen(onOpenConversation, onNewGroup)
    }
}

@Composable
internal fun ConversationListScreen(
    onOpenConversation: (conversationId: String) -> Unit,
    onNewGroup: () -> Unit,
    viewModel: ConversationListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ConversationListScreenContent(
        state = state,
        onOpenConversation = onOpenConversation,
        onNewGroup = onNewGroup,
        onFilterChange = viewModel::onFilterChange,
    )
}
