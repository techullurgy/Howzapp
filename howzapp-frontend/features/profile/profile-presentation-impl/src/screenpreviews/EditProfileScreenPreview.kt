package com.techullurgy.howzapp.feature.profile.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile.EditProfileScreenContent
import com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile.EditProfileUiState
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview

/** One profile editor state plus what is typed in its fields. */
internal data class EditProfileScreenCase(
    val state: EditProfileUiState,
    val name: String = ProfilePreview.NAME,
    val about: String = ProfilePreview.ABOUT,
)

/** Every state of the profile editor. */
internal class EditProfileScreenStates : ScreenPreviewParameterProvider<EditProfileScreenCase>() {
    private val loaded = EditProfileUiState(
        isLoading = false,
        avatarUrl = ProfilePreview.AVATAR_URL,
        phone = ProfilePreview.PHONE,
        savedName = ProfilePreview.NAME,
    )

    override val cases = listOf(
        "Loading" shows EditProfileScreenCase(EditProfileUiState(), name = "", about = ""),
        "Unchanged" shows EditProfileScreenCase(loaded),
        "Edited" shows EditProfileScreenCase(loaded.copy(canSave = true), name = "Alice C."),
        "Empty name" shows EditProfileScreenCase(loaded, name = ""),
        "No photo" shows EditProfileScreenCase(loaded.copy(avatarUrl = null)),
        "Saving" shows EditProfileScreenCase(loaded.copy(isSaving = true), name = "Alice C."),
        "Uploading photo" shows EditProfileScreenCase(loaded.copy(isUploadingAvatar = true)),
        "Save failed" shows EditProfileScreenCase(
            loaded.copy(canSave = true, error = "No connection. Your change was not saved."), name = "Alice C."
        ),
        "Long about" shows EditProfileScreenCase(loaded, about = ProfilePreview.LONG_ABOUT),
    )
}

@Preview
@Composable
private fun EditProfileScreenPreview(
    @PreviewParameter(EditProfileScreenStates::class) case: ScreenPreviewCase<EditProfileScreenCase>,
) = EditProfileScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun EditProfileScreenPreviewBody(case: ScreenPreviewCase<EditProfileScreenCase>) {
    ScreenPreview(case) { c ->
        EditProfileScreenContent(
            state = c.state,
            name = rememberTextFieldState(c.name),
            about = rememberTextFieldState(c.about),
            onBack = {},
            onSave = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
        )
    }
}
