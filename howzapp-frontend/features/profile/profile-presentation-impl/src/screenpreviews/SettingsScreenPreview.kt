package com.techullurgy.howzapp.feature.profile.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview
import com.techullurgy.howzapp.feature.profile.presentation.impl.settings.SettingsScreenContent
import com.techullurgy.howzapp.feature.profile.presentation.impl.settings.SettingsUiState

/** Every state of the Settings tab. */
internal class SettingsScreenStates : ScreenPreviewParameterProvider<SettingsUiState>() {
    private val loaded = SettingsUiState(
        isLoading = false,
        name = ProfilePreview.NAME,
        about = ProfilePreview.ABOUT,
        phone = ProfilePreview.PHONE,
        avatarUrl = ProfilePreview.AVATAR_URL,
    )

    override val cases = listOf(
        "Loading" shows SettingsUiState(),
        "Profile with photo" shows loaded,
        "No photo, no about" shows loaded.copy(avatarUrl = null, about = null),
        "No name yet" shows loaded.copy(name = null, about = null, avatarUrl = null),
        "Long name and about" shows loaded.copy(name = ProfilePreview.LONG_NAME, about = ProfilePreview.LONG_ABOUT),
        "Confirm sign out" shows loaded.copy(confirmSignOut = true),
        "Signing out" shows loaded.copy(isSigningOut = true),
    )
}

@Preview
@Composable
private fun SettingsScreenPreview(
    @PreviewParameter(SettingsScreenStates::class) case: ScreenPreviewCase<SettingsUiState>,
) = SettingsScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun SettingsScreenPreviewBody(case: ScreenPreviewCase<SettingsUiState>) {
    ScreenPreview(case) { state ->
        SettingsScreenContent(
            state = state,
            onOpenProfile = {},
            onOpenPrivacy = {},
            onSignOut = {},
            onConfirmSignOut = {},
            onDismissSignOut = {},
        )
    }
}
