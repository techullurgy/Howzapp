package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IGroupInfoScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IGroupInfoScreenImpl : IGroupInfoScreen {
    @Composable
    override operator fun invoke(conversationId: String, onBack: () -> Unit, onAddMembers: () -> Unit) {
        GroupInfoScreen(conversationId, onBack, onAddMembers)
    }
}

/** The group info screen bound to its [GroupInfoViewModel]; picks a new photo with the system image picker. */
@Composable
internal fun GroupInfoScreen(
    conversationId: String,
    onBack: () -> Unit,
    onAddMembers: () -> Unit,
    viewModel: GroupInfoViewModel = koinViewModel(key = "group_info_$conversationId") { parametersOf(conversationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canRename by viewModel.canRename.collectAsStateWithLifecycle()
    val pickImage = rememberFilePickerLauncher(FilePickerType.Image) { file ->
        file?.let { viewModel.onIconPicked(it.identifier) }
    }
    GroupInfoScreenContent(
        state = state,
        renameText = viewModel.renameText,
        canRename = canRename,
        actions = GroupInfoActions(
            onBack = onBack,
            onPickPhoto = pickImage::launch,
            onRename = viewModel::onRenameClick,
            onRenameConfirm = viewModel::onRenameConfirm,
            onAddMembers = onAddMembers,
            onMemberClick = viewModel::onMemberClick,
            onSetAdmin = viewModel::onSetAdmin,
            onRemove = viewModel::onRemoveClick,
            onRemoveConfirm = viewModel::onRemoveConfirm,
            onLeave = viewModel::onLeaveClick,
            onLeaveConfirm = viewModel::onLeaveConfirm,
            onDismissDialog = viewModel::onDismissDialog,
        ),
    )
}
