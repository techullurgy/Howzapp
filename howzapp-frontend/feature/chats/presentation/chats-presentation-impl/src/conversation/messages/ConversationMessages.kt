package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.rememberConversationViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Conversation messages backed by its own [ChatContentViewModel]. */
@Composable
internal fun ConversationMessages(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    val owner = checkNotNull(rememberConversationViewModelStoreOwner(key = "content")) {
        "ConversationMessages must be used inside the conversation screen"
    }
    val viewModel = koinViewModel<ChatContentViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId) }
    )
    val pending by viewModel.pendingMessages.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMessageIds.collectAsStateWithLifecycle()

    MessagesList(
        messages = viewModel.messages.collectAsLazyPagingItems(),
        pending = pending,
        selectedIds = selectedIds,
        onToggleSelection = viewModel::onToggleSelection,
        onRetryPending = viewModel::onRetryPending,
        onDeletePending = viewModel::onDeletePending,
        onIncomingMessagesSeen = viewModel::onIncomingMessagesSeen,
        onJumpToMessage = viewModel::jumpToMessage,
        onReplyToMessage = viewModel::onReplyToMessage,
        modifier = modifier
    )
}
