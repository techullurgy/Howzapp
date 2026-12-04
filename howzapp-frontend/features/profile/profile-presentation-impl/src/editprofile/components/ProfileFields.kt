package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileFieldLimits
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileTestTags
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview

/** The name and about fields of the profile editor, with their length limits. */
@Composable
internal fun ProfileFields(
    name: TextFieldState,
    about: TextFieldState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AppTextField(
            state = name,
            label = "Name",
            placeholder = "Your name",
            enabled = enabled,
            error = if (enabled && name.text.isBlank()) "Your name cannot be empty." else null,
            inputTransformation = InputTransformation.maxLength(ProfileFieldLimits.NAME),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag(ProfileTestTags.NAME),
        )
        AppTextField(
            state = about,
            label = "About",
            placeholder = "Hey there! I am using Howzapp.",
            enabled = enabled,
            singleLine = false,
            inputTransformation = InputTransformation.maxLength(ProfileFieldLimits.ABOUT),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().testTag(ProfileTestTags.ABOUT),
        )
    }
}

private data class ProfileFieldsPreviewState(val name: String, val about: String, val enabled: Boolean = true, val dark: Boolean = false)

private class ProfileFieldsPreviewProvider : PreviewParameterProvider<ProfileFieldsPreviewState> {
    override val values = sequenceOf(
        ProfileFieldsPreviewState(ProfilePreview.NAME, ProfilePreview.ABOUT),
        ProfileFieldsPreviewState("", ""),
        ProfileFieldsPreviewState(ProfilePreview.NAME, ProfilePreview.LONG_ABOUT),
        ProfileFieldsPreviewState(ProfilePreview.NAME, ProfilePreview.ABOUT, enabled = false),
        ProfileFieldsPreviewState(ProfilePreview.NAME, ProfilePreview.ABOUT, dark = true),
    )
}

@Preview
@Composable
private fun ProfileFieldsPreview(@PreviewParameter(ProfileFieldsPreviewProvider::class) state: ProfileFieldsPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        ProfileFields(
            name = rememberTextFieldState(state.name),
            about = rememberTextFieldState(state.about),
            enabled = state.enabled,
            modifier = Modifier.width(320.dp),
        )
    }
}
