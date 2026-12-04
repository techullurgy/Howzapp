package com.techullurgy.howzapp.feature.chats.presentation.impl.starred

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IStarredMessagesScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IStarredMessagesScreenImpl : IStarredMessagesScreen {
    @Composable
    override operator fun invoke(conversationId: String, onBack: () -> Unit) {
        StarredMessagesScreen(conversationId, onBack)
    }
}

/** The starred messages screen bound to its [StarredMessagesViewModel]. */
@Composable
internal fun StarredMessagesScreen(
    conversationId: String,
    onBack: () -> Unit,
    viewModel: StarredMessagesViewModel = koinViewModel(key = "starred_$conversationId") { parametersOf(conversationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StarredMessagesScreenContent(
        state = state,
        onBack = onBack,
        onUnstar = viewModel::onUnstar,
        onOpen = { item ->
            viewModel.onOpen(item)
            onBack()
        },
    )
}
