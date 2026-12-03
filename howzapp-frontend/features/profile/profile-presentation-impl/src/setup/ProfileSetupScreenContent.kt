package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.AvatarEditor
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileFieldLimits
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileTestTags

/** The whole profile setup, stateless: explanation, photo, name and "Next". */
@Composable
internal fun ProfileSetupScreenContent(
    state: ProfileSetupUiState,
    name: TextFieldState,
    onPickAvatar: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = { AppTopBar(title = "Profile info") },
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            AppText(
                "Add your name and an optional profile photo.",
                style = TextStyle(fontSize = 15.sp, textAlign = TextAlign.Center, color = LocalContentColor.current.copy(alpha = 0.8f)),
            )
            AvatarEditor(
                avatarUrl = state.avatarUrl,
                name = name.text.toString().ifBlank { null },
                isUploading = state.isUploadingAvatar,
                onPick = onPickAvatar,
                onRemove = null,
            )
            AppTextField(
                state = name,
                label = "Name",
                placeholder = "Your name",
                error = state.error,
                enabled = !state.isSaving,
                inputTransformation = InputTransformation.maxLength(ProfileFieldLimits.NAME),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth().testTag(ProfileTestTags.NAME),
            )
            AppButton(
                text = "Next",
                onClick = onContinue,
                enabled = state.canContinue,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth().testTag(ProfileTestTags.CONTINUE),
            )
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/ProfileSetupScreenPreview`. */
@Preview
@Composable
private fun ProfileSetupScreenContentPreview() {
    AppPreview {
        ProfileSetupScreenContent(ProfileSetupUiState(canContinue = true), rememberTextFieldState("Alice"), onPickAvatar = {}, onContinue = {})
    }
}
