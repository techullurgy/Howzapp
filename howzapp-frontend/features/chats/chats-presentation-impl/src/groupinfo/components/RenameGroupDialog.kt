package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits

/** Edits the group's name; "Save" only when it changed and is valid. */
@Composable
internal fun RenameGroupDialog(
    name: TextFieldState,
    canSave: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tooLong = name.text.trim().length > GroupLimits.MAX_TITLE_LENGTH
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText("Group name") },
        text = {
            AppTextField(
                state = name,
                placeholder = "Name the group",
                enabled = !isSaving,
                error = if (tooLong) "At most ${GroupLimits.MAX_TITLE_LENGTH} characters" else null,
                modifier = Modifier.testTag("rename_field"),
            )
        },
        confirmButton = {
            AppButton("Save", onClick = onSave, style = AppButtonStyle.Text, enabled = canSave, loading = isSaving, modifier = Modifier.testTag("rename_save"))
        },
        dismissButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text, enabled = !isSaving) },
    )
}

private data class RenamePreviewState(val name: String, val canSave: Boolean, val saving: Boolean = false, val dark: Boolean = false)

private class RenamePreviewProvider : PreviewParameterProvider<RenamePreviewState> {
    override val values = sequenceOf(
        RenamePreviewState("Weekend trip", canSave = false),
        RenamePreviewState("Weekend trip 2026", canSave = true),
        RenamePreviewState("Weekend trip 2026", canSave = false, saving = true),
        RenamePreviewState("x".repeat(GroupLimits.MAX_TITLE_LENGTH + 1), canSave = false),
        RenamePreviewState("Weekend trip 2026", canSave = true, dark = true),
    )
}

@Preview
@Composable
private fun RenameGroupDialogPreview(@PreviewParameter(RenamePreviewProvider::class) state: RenamePreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        RenameGroupDialog(rememberTextFieldState(state.name), state.canSave, state.saving, onSave = {}, onDismiss = {})
    }
}
