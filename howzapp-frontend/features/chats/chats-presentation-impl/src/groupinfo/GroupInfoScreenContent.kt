package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppListRow
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.logout
import com.techullurgy.howzapp.core.presentation.theme.icons.person_add
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components.ConfirmGroupChangeDialog
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components.GroupInfoHeader
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components.GroupMemberRow
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components.MemberActionsDialog
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components.RenameGroupDialog

/** What the group info screen can ask for; grouped so the stateless content stays readable. */
internal data class GroupInfoActions(
    val onBack: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onRename: () -> Unit = {},
    val onRenameConfirm: () -> Unit = {},
    val onAddMembers: () -> Unit = {},
    val onMemberClick: (GroupMemberUi) -> Unit = {},
    val onSetAdmin: (GroupMemberUi, Boolean) -> Unit = { _, _ -> },
    val onRemove: (GroupMemberUi) -> Unit = {},
    val onRemoveConfirm: (GroupMemberUi) -> Unit = {},
    val onLeave: () -> Unit = {},
    val onLeaveConfirm: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
)

/**
 * The whole group info screen, stateless: header, "Add members" (admins), the members, "Leave group", and the
 * dialog [state] asks for. [GroupInfoScreen] binds it to [GroupInfoViewModel]; every state is in
 * `screenpreviews/GroupInfoScreenPreview`.
 */
@Composable
internal fun GroupInfoScreenContent(
    state: GroupInfoUiState,
    renameText: TextFieldState,
    canRename: Boolean,
    actions: GroupInfoActions,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = { AppTopBar(title = "Group info", onBack = actions.onBack) },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.members.isEmpty() && !state.isMember -> Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                AppText("This group isn't available.", style = TextStyle(textAlign = TextAlign.Center))
            }
            else -> GroupInfoList(state, actions, Modifier.fillMaxSize().padding(padding))
        }
    }

    when (val dialog = state.dialog) {
        null -> Unit
        GroupInfoDialog.Rename -> RenameGroupDialog(
            name = renameText,
            canSave = canRename,
            isSaving = state.isWorking,
            onSave = actions.onRenameConfirm,
            onDismiss = actions.onDismissDialog,
        )
        is GroupInfoDialog.MemberActions -> MemberActionsDialog(
            member = dialog.member,
            onSetAdmin = { admin -> actions.onSetAdmin(dialog.member, admin) },
            onRemove = { actions.onRemove(dialog.member) },
            onDismiss = actions.onDismissDialog,
        )
        is GroupInfoDialog.ConfirmRemove -> ConfirmGroupChangeDialog(
            title = "Remove ${dialog.member.name}?",
            text = "${dialog.member.name} will no longer be in ${state.title}.",
            confirmLabel = "Remove",
            isWorking = state.isWorking,
            onConfirm = { actions.onRemoveConfirm(dialog.member) },
            onDismiss = actions.onDismissDialog,
        )
        GroupInfoDialog.ConfirmLeave -> ConfirmGroupChangeDialog(
            title = "Leave ${state.title}?",
            text = "You won't get new messages from this group.",
            confirmLabel = "Leave",
            isWorking = state.isWorking,
            onConfirm = actions.onLeaveConfirm,
            onDismiss = actions.onDismissDialog,
        )
    }
}

@Composable
private fun GroupInfoList(state: GroupInfoUiState, actions: GroupInfoActions, modifier: Modifier) {
    val muted = TextStyle(fontSize = 14.sp, color = LocalContentColor.current.copy(alpha = 0.6f))
    LazyColumn(modifier) {
        item(key = "header") {
            GroupInfoHeader(
                title = state.title,
                avatarUrl = state.avatarUrl,
                memberCount = state.memberCount,
                canEdit = state.isAdmin && state.isMember,
                isUploadingPhoto = state.isUploadingPhoto,
                onPickPhoto = actions.onPickPhoto,
                onRename = actions.onRename,
            )
        }
        state.error?.let { error ->
            item(key = "error") {
                AppText(
                    error,
                    style = TextStyle(color = AppThemeProvider.colors.errorColor),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("group_error"),
                )
            }
        }
        if (!state.isMember) {
            item(key = "not_member") {
                AppText(
                    "You're no longer a member of this group.",
                    style = muted,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        item(key = "members_title") {
            HorizontalDivider()
            AppText(
                if (state.memberCount == 1) "1 member" else "${state.memberCount} members",
                style = muted,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
            )
        }
        if (state.isAdmin && state.isMember) {
            item(key = "add_members") {
                AppListRow(title = "Add members", icon = person_add, onClick = actions.onAddMembers, modifier = Modifier.testTag("add_members"))
            }
        }
        items(state.members, key = { it.userId }) { member ->
            val canManage = state.isAdmin && state.isMember && !member.isMe
            GroupMemberRow(member, onClick = if (canManage) ({ actions.onMemberClick(member) }) else null)
        }
        if (state.isMember) {
            item(key = "leave") {
                HorizontalDivider(Modifier.padding(top = 8.dp))
                AppListRow(title = "Leave group", icon = logout, destructive = true, onClick = actions.onLeave, modifier = Modifier.testTag("leave"))
            }
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/GroupInfoScreenPreview`. */
@Preview
@Composable
private fun GroupInfoScreenContentPreview() {
    AppPreview {
        GroupInfoScreenContent(
            state = GroupInfoUiState(
                isLoading = false,
                title = "Weekend trip",
                members = listOf(
                    GroupMemberUi("me", "You", "+1", null, isAdmin = true, isMe = true),
                    GroupMemberUi("alice", "Alice", "+2", null, isAdmin = false, isMe = false),
                ),
                isAdmin = true,
            ),
            renameText = rememberTextFieldState(),
            canRename = false,
            actions = GroupInfoActions(),
        )
    }
}
