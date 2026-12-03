package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.rememberConversationViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Conversation messages: the list's data comes from [ChatContentViewModel], and every message's
 * whole-message events ([MessageEvent]) go to [MessageInteractionsViewModel] through
 * [LocalMessageEvents]. Content-specific events go to each item's own ViewModel.
 */
@Composable
internal fun ConversationMessages(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    val contentOwner = checkNotNull(rememberConversationViewModelStoreOwner(key = "content")) {
        "ConversationMessages must be used inside the conversation screen"
    }
    val viewModel = koinViewModel<ChatContentViewModel>(
        viewModelStoreOwner = contentOwner,
        parameters = { parametersOf(conversationId) }
    )
    val interactions = koinViewModel<MessageInteractionsViewModel>(
        viewModelStoreOwner = checkNotNull(rememberConversationViewModelStoreOwner(key = "interactions"))
    )
    val pending by viewModel.pendingMessages.collectAsStateWithLifecycle()
    val selectedIds by interactions.selectedMessageIds.collectAsStateWithLifecycle()
    val onMessageEvent = remember(interactions) { interactions::onEvent }

    CompositionLocalProvider(LocalMessageEvents provides onMessageEvent) {
        MessagesList(
            messages = viewModel.messages.collectAsLazyPagingItems(),
            pending = pending,
            selectedIds = selectedIds,
            onIncomingMessagesSeen = viewModel::onIncomingMessagesSeen,
            modifier = modifier
        )
    }
}
