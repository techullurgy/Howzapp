package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import org.koin.compose.viewmodel.koinViewModel

/** The profile editor bound to its [EditProfileViewModel]; picks a new photo with the system image picker. */
@Composable
internal fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: EditProfileViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { currentOnBack() } }
    val pickImage = rememberFilePickerLauncher(FilePickerType.Image) { file ->
        file?.let { viewModel.onAvatarPicked(it.identifier) }
    }
    EditProfileScreenContent(
        state = state,
        name = viewModel.name,
        about = viewModel.about,
        onBack = onBack,
        onSave = viewModel::onSave,
        onPickAvatar = pickImage::launch,
        onRemoveAvatar = viewModel::onRemoveAvatar,
    )
}
