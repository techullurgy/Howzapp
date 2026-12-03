package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppListRow
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.lock
import com.techullurgy.howzapp.core.presentation.theme.icons.logout
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview
import com.techullurgy.howzapp.feature.profile.presentation.impl.settings.components.SettingsProfileHeader
import com.techullurgy.howzapp.feature.profile.presentation.impl.settings.components.SignOutDialog

/** The whole Settings tab, stateless: profile header, privacy, sign out (with its confirmation dialog). */
@Composable
internal fun SettingsScreenContent(
    state: SettingsUiState,
    onOpenProfile: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onDismissSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = { AppTopBar(title = "Settings") },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SettingsProfileHeader(
                isLoading = state.isLoading,
                name = state.name,
                about = state.about,
                phone = state.phone,
                avatarUrl = state.avatarUrl,
                onClick = onOpenProfile,
            )
            HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.1f))
            AppListRow(
                title = "Privacy",
                subtitle = "Last seen, profile photo, about",
                icon = lock,
                showChevron = true,
                onClick = onOpenPrivacy,
            )
            AppListRow(
                title = if (state.isSigningOut) "Signing out…" else "Sign out",
                icon = logout,
                destructive = true,
                onClick = if (state.isSigningOut) null else onSignOut,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
    if (state.confirmSignOut) {
        SignOutDialog(onConfirm = onConfirmSignOut, onDismiss = onDismissSignOut)
    }
}

/** Component preview; every screen state is in `screenpreviews/SettingsScreenPreview`. */
@Preview
@Composable
private fun SettingsScreenContentPreview() {
    AppPreview {
        SettingsScreenContent(
            state = SettingsUiState(
                isLoading = false,
                name = ProfilePreview.NAME,
                about = ProfilePreview.ABOUT,
                phone = ProfilePreview.PHONE,
            ),
            onOpenProfile = {},
            onOpenPrivacy = {},
            onSignOut = {},
            onConfirmSignOut = {},
            onDismissSignOut = {},
        )
    }
}
