package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components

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
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** Asks before a change that can't be undone from here (leaving, removing someone). */
@Composable
internal fun ConfirmGroupChangeDialog(
    title: String,
    text: String,
    confirmLabel: String,
    isWorking: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText(title) },
        text = { AppText(text) },
        confirmButton = {
            AppButton(
                confirmLabel,
                onClick = onConfirm,
                style = AppButtonStyle.Text,
                destructive = true,
                loading = isWorking,
                modifier = Modifier.testTag("confirm"),
            )
        },
        dismissButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text, enabled = !isWorking) },
    )
}

private data class ConfirmPreviewState(val title: String, val text: String, val label: String, val working: Boolean = false, val dark: Boolean = false)

private class ConfirmPreviewProvider : PreviewParameterProvider<ConfirmPreviewState> {
    override val values = sequenceOf(
        ConfirmPreviewState("Leave Weekend trip?", "You won't get new messages from this group.", "Leave"),
        ConfirmPreviewState("Remove Bob?", "Bob will no longer be in Weekend trip.", "Remove"),
        ConfirmPreviewState("Leave Weekend trip?", "You won't get new messages from this group.", "Leave", working = true),
        ConfirmPreviewState("Leave Weekend trip?", "You won't get new messages from this group.", "Leave", dark = true),
    )
}

@Preview
@Composable
private fun ConfirmGroupChangeDialogPreview(@PreviewParameter(ConfirmPreviewProvider::class) state: ConfirmPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        ConfirmGroupChangeDialog(state.title, state.text, state.label, state.working, onConfirm = {}, onDismiss = {})
    }
}
