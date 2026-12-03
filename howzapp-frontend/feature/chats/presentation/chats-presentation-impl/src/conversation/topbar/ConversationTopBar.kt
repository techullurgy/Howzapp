package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationComponentScope
import androidx.lifecycle.ViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Conversation top bar backed by its own [ChatTopBarViewModel]. */
@Composable
internal fun ConversationTopBar(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    ConversationComponentScope(key = "top_bar") { owner ->
        ConversationTopBar(conversationId, owner, modifier)
    }
}

/** The top bar, bound to its ViewModel in the component's [owner]. */
@Composable
private fun ConversationTopBar(
    conversationId: String,
    owner: ViewModelStoreOwner,
    modifier: Modifier
) {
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
