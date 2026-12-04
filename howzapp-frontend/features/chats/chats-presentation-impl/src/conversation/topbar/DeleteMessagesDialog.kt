package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.foundation.layout.Column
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

/**
 * Asks how to delete [count] messages: for everyone (only offered for your recent messages; they then show as "This
 * message was deleted") or for yourself (gone from all your devices; others still see them).
 */
@Composable
internal fun DeleteMessagesDialog(
    count: Int,
    canDeleteForEveryone: Boolean,
    isDeleting: Boolean,
    onDeleteForEveryone: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText(if (count == 1) "Delete message?" else "Delete $count messages?") },
        text = {
            AppText(
                if (canDeleteForEveryone) "Delete for everyone in this chat, or only for you?"
                else "They will be deleted for you. Others in the chat still see them."
            )
        },
        confirmButton = {
            Column {
                if (canDeleteForEveryone) {
                    AppButton(
                        "Delete for everyone",
                        onClick = onDeleteForEveryone,
                        style = AppButtonStyle.Text,
                        destructive = true,
                        loading = isDeleting,
                        modifier = Modifier.testTag("confirm_delete"),
                    )
                }
                AppButton(
                    "Delete for me",
                    onClick = onDeleteForMe,
                    style = AppButtonStyle.Text,
                    destructive = true,
                    enabled = !isDeleting,
                    modifier = Modifier.testTag("delete_for_me"),
                )
            }
        },
        dismissButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text, enabled = !isDeleting) },
    )
}

private data class DeletePreviewState(val count: Int, val forEveryone: Boolean, val deleting: Boolean = false, val dark: Boolean = false)

private class DeletePreviewProvider : PreviewParameterProvider<DeletePreviewState> {
    override val values = sequenceOf(
        DeletePreviewState(1, forEveryone = true),
        DeletePreviewState(3, forEveryone = false),
        DeletePreviewState(1, forEveryone = true, deleting = true),
        DeletePreviewState(2, forEveryone = true, dark = true),
    )
}

@Preview
@Composable
private fun DeleteMessagesDialogPreview(@PreviewParameter(DeletePreviewProvider::class) state: DeletePreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        DeleteMessagesDialog(state.count, state.forEveryone, state.deleting, onDeleteForEveryone = {}, onDeleteForMe = {}, onDismiss = {})
    }
}
