package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import org.koin.compose.viewmodel.koinViewModel

/** The profile setup bound to its [ProfileSetupViewModel]. */
@Composable
internal fun ProfileSetupScreen(viewModel: ProfileSetupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pickImage = rememberFilePickerLauncher(FilePickerType.Image) { file ->
        file?.let { viewModel.onAvatarPicked(it.identifier) }
    }
    ProfileSetupScreenContent(
        state = state,
        name = viewModel.name,
        onPickAvatar = pickImage::launch,
        onContinue = viewModel::onContinue,
    )
}
