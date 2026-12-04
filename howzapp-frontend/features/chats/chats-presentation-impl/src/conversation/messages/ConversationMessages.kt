package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationComponentScope
import androidx.lifecycle.ViewModelStoreOwner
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
    ConversationComponentScope(key = "content") { contentOwner ->
        ConversationComponentScope(key = "interactions") { interactionsOwner ->
            ConversationMessages(conversationId, contentOwner, interactionsOwner, modifier)
        }
    }
}

@Composable
private fun ConversationMessages(
    conversationId: String,
    contentOwner: ViewModelStoreOwner,
    interactionsOwner: ViewModelStoreOwner,
    modifier: Modifier
) {
    val viewModel = koinViewModel<ChatContentViewModel>(
        viewModelStoreOwner = contentOwner,
        parameters = { parametersOf(conversationId) }
    )
    val interactions = koinViewModel<MessageInteractionsViewModel>(viewModelStoreOwner = interactionsOwner)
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
