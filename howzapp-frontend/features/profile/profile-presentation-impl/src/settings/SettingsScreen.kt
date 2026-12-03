package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** The Settings tab bound to its [SettingsViewModel]. */
@Composable
internal fun SettingsScreen(
    onOpenProfile: () -> Unit,
    onOpenPrivacy: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(
        state = state,
        onOpenProfile = onOpenProfile,
        onOpenPrivacy = onOpenPrivacy,
        onSignOut = viewModel::onSignOutClick,
        onConfirmSignOut = viewModel::onConfirmSignOut,
        onDismissSignOut = viewModel::onDismissSignOut,
    )
}
