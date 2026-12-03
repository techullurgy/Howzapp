package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationListScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListContent

@Factory
internal class IConversationListScreenImpl : IConversationListScreen {
    @Composable
    override operator fun invoke(onOpenConversation: (conversationId: String) -> Unit) {
        ConversationListScreen(onOpenConversation)
    }
}

@Composable
internal fun ConversationListScreen(
    onOpenConversation: (conversationId: String) -> Unit,
    viewModel: ConversationListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        modifier = Modifier.fillMaxSize()
    ) {
        ConversationListContent(
            state = state,
            onOpenConversation = onOpenConversation,
            modifier = Modifier.padding(it)
        )
    }
}
