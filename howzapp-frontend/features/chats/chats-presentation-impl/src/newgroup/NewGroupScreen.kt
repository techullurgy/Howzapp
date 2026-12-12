package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.INewGroupScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory

@Factory
internal class INewGroupScreenImpl : INewGroupScreen {
    @Composable
    override operator fun invoke(onClose: () -> Unit, onCreated: (conversationId: String) -> Unit) {
        NewGroupScreen(onClose, onCreated)
    }
}

/** The new-group screen bound to its [NewGroupViewModel]; picks the photo with the system image picker. */
@Composable
internal fun NewGroupScreen(
    onClose: () -> Unit,
    onCreated: (conversationId: String) -> Unit,
    viewModel: NewGroupViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnCreated by rememberUpdatedState(onCreated)
    LaunchedEffect(viewModel) { viewModel.createdEvents.collect { currentOnCreated(it) } }
    val pickImage = rememberFilePickerLauncher(FilePickerType.Image) { file ->
        file?.let { viewModel.onIconPicked(it.identifier) }
    }
    NewGroupScreenContent(
        state = state,
        search = viewModel.search,
        title = viewModel.title,
        onBack = { if (!viewModel.onBack()) onClose() },
        onToggle = viewModel::onToggle,
        onNext = viewModel::onNext,
        onPickIcon = pickImage::launch,
        onCreate = viewModel::onCreate,
    )
}
