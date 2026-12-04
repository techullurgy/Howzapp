package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalGridApi
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.techullurgy.howzapp.core.presentation.adaptive.AdaptiveBox
import com.techullurgy.howzapp.core.presentation.animation.staggeredEntrance
import com.techullurgy.howzapp.core.presentation.effects.glass
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
            else -> GroupInfoBody(state, actions, Modifier.fillMaxSize().padding(padding))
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

/**
 * Phones get one scrolling column. Wider screens get a two-pane [Grid]: the group's header, status and "Leave group"
 * in a glass panel on the left (38%), the members in a glass panel filling the rest.
 */
@OptIn(ExperimentalGridApi::class)
@Composable
private fun GroupInfoBody(state: GroupInfoUiState, actions: GroupInfoActions, modifier: Modifier) {
    AdaptiveBox(modifier) { width ->
        if (width.isCompact) {
            GroupInfoList(state, actions, Modifier.fillMaxSize(), withProfile = true)
        } else {
            Grid(
                config = {
                    // minmax(0, 1fr) tracks: sized from the free space only, so the lazy member list is never asked
                    // for its intrinsic size (which lazy layouts can't answer).
                    column(0.38f)
                    column(GridTrackSize.MinMax(0.dp, 1.fr))
                    row(GridTrackSize.MinMax(0.dp, 1.fr))
                    gap(16.dp)
                },
                modifier = Modifier.fillMaxSize().padding(16.dp),
            ) {
                Column(
                    Modifier
                        .gridItem(row = 1, column = 1)
                        .fillMaxSize()
                        .glass()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    GroupProfile(state, actions)
                    if (state.isMember) LeaveGroupRow(actions)
                }
                GroupInfoList(
                    state,
                    actions,
                    Modifier.gridItem(row = 1, column = 2).fillMaxSize().glass(),
                    withProfile = false,
                )
            }
        }
    }
}

/** The header (photo, name, member count) and any error or "no longer a member" note. */
@Composable
private fun GroupProfile(state: GroupInfoUiState, actions: GroupInfoActions) {
    GroupInfoHeader(
        title = state.title,
        avatarUrl = state.avatarUrl,
        memberCount = state.memberCount,
        canEdit = state.isAdmin && state.isMember,
        isUploadingPhoto = state.isUploadingPhoto,
        onPickPhoto = actions.onPickPhoto,
        onRename = actions.onRename,
    )
    state.error?.let { error ->
        AppText(
            error,
            style = TextStyle(color = AppThemeProvider.colors.errorColor),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("group_error"),
        )
    }
    if (!state.isMember) {
        AppText(
            "You're no longer a member of this group.",
            style = TextStyle(fontSize = 14.sp, color = AppThemeProvider.colors.mutedContentColor),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun LeaveGroupRow(actions: GroupInfoActions) {
    AppListRow(title = "Leave group", icon = logout, destructive = true, onClick = actions.onLeave, modifier = Modifier.testTag("leave"))
}

/** The members (with "Add members" for admins); with [withProfile] the profile and "Leave group" scroll along. */
@Composable
private fun GroupInfoList(state: GroupInfoUiState, actions: GroupInfoActions, modifier: Modifier, withProfile: Boolean) {
    val muted = AppThemeProvider.typography.caption.copy(fontSize = 13.sp, color = AppThemeProvider.colors.mutedContentColor)
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp)) {
        if (withProfile) {
            item(key = "profile") { Column { GroupProfile(state, actions) } }
        }
        item(key = "members_title") {
            AppText(
                (if (state.memberCount == 1) "1 member" else "${state.memberCount} members").uppercase(),
                style = muted,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
            )
        }
        if (state.isAdmin && state.isMember) {
            item(key = "add_members") {
                AppListRow(title = "Add members", icon = person_add, onClick = actions.onAddMembers, modifier = Modifier.testTag("add_members"))
            }
        }
        itemsIndexed(state.members, key = { _, member -> member.userId }) { index, member ->
            val canManage = state.isAdmin && state.isMember && !member.isMe
            GroupMemberRow(
                member,
                onClick = if (canManage) ({ actions.onMemberClick(member) }) else null,
                modifier = Modifier.animateItem().staggeredEntrance(index),
            )
        }
        if (withProfile && state.isMember) {
            item(key = "leave") { LeaveGroupRow(actions) }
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
