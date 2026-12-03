package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** The privacy settings bound to their [PrivacyViewModel]. */
@Composable
internal fun PrivacySettingsScreen(
    onBack: () -> Unit,
    viewModel: PrivacyViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrivacySettingsScreenContent(
        state = state,
        onBack = onBack,
        onEdit = viewModel::onEdit,
        onChoose = viewModel::onChoose,
        onDismiss = viewModel::onDismiss,
    )
}
