package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.ICreatePollScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class ICreatePollScreenImpl : ICreatePollScreen {
    @Composable
    override operator fun invoke(conversationId: String, editMessageId: String?, onClose: () -> Unit) {
        CreatePollScreen(CreatePollTarget(conversationId, editMessageId), onClose)
    }
}

/** The poll composer bound to its [CreatePollViewModel]; goes back once the poll is queued (or the edit saved). */
@Composable
internal fun CreatePollScreen(
    target: CreatePollTarget,
    onClose: () -> Unit,
    viewModel: CreatePollViewModel = koinViewModel(key = "poll_${target.conversationId}_${target.editMessageId}") { parametersOf(target) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { currentOnClose() } }
    CreatePollScreenContent(
        state = state,
        question = viewModel.question,
        options = viewModel.options,
        onBack = onClose,
        onAddOption = viewModel::onAddOption,
        onRemoveOption = viewModel::onRemoveOption,
        onMultipleAnswersChange = viewModel::onMultipleAnswersChange,
        onSend = viewModel::onSend,
    )
}
