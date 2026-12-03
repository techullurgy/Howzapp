package com.techullurgy.howzapp.feature.profile.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview
import com.techullurgy.howzapp.feature.profile.presentation.impl.setup.ProfileSetupScreenContent
import com.techullurgy.howzapp.feature.profile.presentation.impl.setup.ProfileSetupUiState

/** One profile setup state plus the typed name. */
internal data class ProfileSetupScreenCase(val state: ProfileSetupUiState, val name: String = "")

/** Every state of the new user's profile setup. */
internal class ProfileSetupScreenStates : ScreenPreviewParameterProvider<ProfileSetupScreenCase>() {
    override val cases = listOf(
        "Empty" shows ProfileSetupScreenCase(ProfileSetupUiState()),
        "Name entered" shows ProfileSetupScreenCase(ProfileSetupUiState(canContinue = true), name = ProfilePreview.NAME),
        "Photo picked" shows ProfileSetupScreenCase(
            ProfileSetupUiState(avatarUrl = ProfilePreview.AVATAR_URL, canContinue = true), name = ProfilePreview.NAME
        ),
        "Uploading photo" shows ProfileSetupScreenCase(ProfileSetupUiState(isUploadingAvatar = true), name = ProfilePreview.NAME),
        "Saving" shows ProfileSetupScreenCase(ProfileSetupUiState(isSaving = true), name = ProfilePreview.NAME),
        "Save failed" shows ProfileSetupScreenCase(
            ProfileSetupUiState(canContinue = true, error = "No connection. Your change was not saved."), name = ProfilePreview.NAME
        ),
    )
}

@Preview
@Composable
private fun ProfileSetupScreenPreview(
    @PreviewParameter(ProfileSetupScreenStates::class) case: ScreenPreviewCase<ProfileSetupScreenCase>,
) = ProfileSetupScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun ProfileSetupScreenPreviewBody(case: ScreenPreviewCase<ProfileSetupScreenCase>) {
    ScreenPreview(case) { c ->
        ProfileSetupScreenContent(state = c.state, name = rememberTextFieldState(c.name), onPickAvatar = {}, onContinue = {})
    }
}
