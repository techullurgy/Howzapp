package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppListRow
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupMemberUi

/** What an admin can do with another member: make or dismiss them as admin, or remove them. */
@Composable
internal fun MemberActionsDialog(
    member: GroupMemberUi,
    onSetAdmin: (admin: Boolean) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText(member.name) },
        text = {
            Column {
                if (member.isAdmin) {
                    AppListRow(title = "Dismiss as admin", onClick = { onSetAdmin(false) })
                } else {
                    AppListRow(title = "Make group admin", onClick = { onSetAdmin(true) })
                }
                AppListRow(title = "Remove ${member.name}", destructive = true, onClick = onRemove)
            }
        },
        confirmButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text) },
    )
}

private data class ActionsPreviewState(val member: GroupMemberUi, val dark: Boolean = false)

private class ActionsPreviewProvider : PreviewParameterProvider<ActionsPreviewState> {
    private val bob = GroupMemberUi("bob", "Bob", "+2", null, isAdmin = false, isMe = false)
    override val values = sequenceOf(
        ActionsPreviewState(bob),
        ActionsPreviewState(bob.copy(isAdmin = true)),
        ActionsPreviewState(bob, dark = true),
    )
}

@Preview
@Composable
private fun MemberActionsDialogPreview(@PreviewParameter(ActionsPreviewProvider::class) state: ActionsPreviewState) {
    AppPreview(isDarkTheme = state.dark) { MemberActionsDialog(state.member, onSetAdmin = {}, onRemove = {}, onDismiss = {}) }
}
