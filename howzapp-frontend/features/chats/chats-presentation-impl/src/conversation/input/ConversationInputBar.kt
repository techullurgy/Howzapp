package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import com.techullurgy.howzapp.core.ui.filepicker.rememberMultipleFilePickerLauncher
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationComponentScope
import androidx.lifecycle.ViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Composer backed by its own [ChatInputViewModel]: text, attachments, voice notes and replies. */
@Composable
internal fun ConversationInputBar(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    ConversationComponentScope(key = "input") { owner ->
        ConversationInputBar(conversationId, owner, modifier)
    }
}

/** The composer, bound to its ViewModel in the component's [owner]. */
@Composable
private fun ConversationInputBar(
    conversationId: String,
    owner: ViewModelStoreOwner,
    modifier: Modifier
) {
    val viewModel = koinViewModel<ChatInputViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    val imagePicker = rememberMultipleFilePickerLauncher(type = FilePickerType.Image) { files ->
        viewModel.onImagesPicked(files)
    }
    val documentPicker = rememberFilePickerLauncher(type = FilePickerType.All) { file ->
        viewModel.onDocumentPicked(file)
    }

    ChatInputBar(
        state = state,
        draft = viewModel.draft,
        onSendText = viewModel::onSendText,
        onPickImages = imagePicker::launch,
        onPickDocument = documentPicker::launch,
        onClearReply = viewModel::onClearReply,
        onJumpToReply = viewModel::onJumpToReply,
        onDismissError = viewModel::onDismissError,
        onVoiceRecorded = viewModel::onVoiceRecorded,
        onRecordingFailed = viewModel::onRecordingFailed,
        modifier = modifier,
        onCancelEdit = viewModel::onCancelEdit,
        onCreatePoll = viewModel::onCreatePoll,
    )
}
