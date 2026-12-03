package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.rememberConversationViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Conversation top bar backed by its own [ChatTopBarViewModel]. */
@Composable
internal fun ConversationTopBar(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    val owner = checkNotNull(rememberConversationViewModelStoreOwner(key = "top_bar")) {
        "ConversationTopBar must be used inside the conversation screen"
    }
    val viewModel = koinViewModel<ChatTopBarViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.isSelectionMode) {
        SelectionTopBar(
            selectedCount = state.selectedCount,
            canReply = state.canReplyToSelection,
            onClose = viewModel::clearSelection,
            onReply = viewModel::replyToSelection,
            modifier = modifier
        )
    } else {
        ChatTopAppBar(
            conversation = state.conversation,
            modifier = modifier
        )
    }
}
