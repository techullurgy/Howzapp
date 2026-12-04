package com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IAddGroupMembersScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IAddGroupMembersScreenImpl : IAddGroupMembersScreen {
    @Composable
    override operator fun invoke(conversationId: String, onClose: () -> Unit) {
        AddGroupMembersScreen(conversationId, onClose)
    }
}

/** The add-members screen bound to its [AddGroupMembersViewModel]; closes once the members were added. */
@Composable
internal fun AddGroupMembersScreen(
    conversationId: String,
    onClose: () -> Unit,
    viewModel: AddGroupMembersViewModel = koinViewModel(key = "add_members_$conversationId") { parametersOf(conversationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { currentOnClose() } }
    AddGroupMembersScreenContent(
        state = state,
        search = viewModel.search,
        onBack = onClose,
        onToggle = viewModel::onToggle,
        onAdd = viewModel::onAdd,
    )
}
