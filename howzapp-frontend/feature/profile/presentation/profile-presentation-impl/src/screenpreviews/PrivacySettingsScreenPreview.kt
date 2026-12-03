package com.techullurgy.howzapp.feature.profile.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.PrivacyPart
import com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.PrivacySettingsScreenContent
import com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.PrivacyUiState

/** Every state of the privacy screen. */
internal class PrivacySettingsScreenStates : ScreenPreviewParameterProvider<PrivacyUiState>() {
    private val mixed = PrivacySettings(PrivacyAudience.CONTACTS, PrivacyAudience.EVERYONE, PrivacyAudience.NOBODY)

    override val cases = listOf(
        "Defaults" shows PrivacyUiState(),
        "Mixed audiences" shows PrivacyUiState(settings = mixed),
        "Choosing last seen" shows PrivacyUiState(settings = mixed, editing = PrivacyPart.LAST_SEEN),
        "Saving" shows PrivacyUiState(settings = mixed, isSaving = true),
        "Save failed" shows PrivacyUiState(settings = mixed, error = "No connection. Your change was not saved."),
    )
}

@Preview
@Composable
private fun PrivacySettingsScreenPreview(
    @PreviewParameter(PrivacySettingsScreenStates::class) case: ScreenPreviewCase<PrivacyUiState>,
) = PrivacySettingsScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun PrivacySettingsScreenPreviewBody(case: ScreenPreviewCase<PrivacyUiState>) {
    ScreenPreview(case) { state ->
        PrivacySettingsScreenContent(state = state, onBack = {}, onEdit = {}, onChoose = {}, onDismiss = {})
    }
}
