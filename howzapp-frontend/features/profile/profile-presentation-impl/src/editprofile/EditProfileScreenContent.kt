package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppListRow
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.AvatarEditor
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileTestTags
import com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile.components.ProfileFields
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview

/** The whole profile editor, stateless: top bar with "Save", photo, name, about and the (read-only) number. */
@Composable
internal fun EditProfileScreenContent(
    state: EditProfileUiState,
    name: TextFieldState,
    about: TextFieldState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = {
            AppTopBar(title = "Profile", onBack = onBack) {
                AppButton(
                    text = "Save",
                    onClick = onSave,
                    style = AppButtonStyle.Text,
                    enabled = state.canSave,
                    loading = state.isSaving,
                    modifier = Modifier.testTag(ProfileTestTags.SAVE),
                )
            }
        },
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
        ) {
            AvatarEditor(
                avatarUrl = state.avatarUrl,
                name = state.savedName,
                isUploading = state.isUploadingAvatar,
                onPick = onPickAvatar,
                onRemove = onRemoveAvatar,
            )
            ProfileFields(
                name = name,
                about = about,
                enabled = !state.isLoading && !state.isSaving,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            state.error?.let {
                AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor), modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth())
            }
            state.phone?.let { AppListRow(title = "Phone", subtitle = it) }
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/EditProfileScreenPreview`. */
@Preview
@Composable
private fun EditProfileScreenContentPreview() {
    AppPreview {
        EditProfileScreenContent(
            state = EditProfileUiState(isLoading = false, phone = ProfilePreview.PHONE, savedName = ProfilePreview.NAME, canSave = true),
            name = rememberTextFieldState(ProfilePreview.NAME),
            about = rememberTextFieldState(ProfilePreview.ABOUT),
            onBack = {},
            onSave = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
        )
    }
}
