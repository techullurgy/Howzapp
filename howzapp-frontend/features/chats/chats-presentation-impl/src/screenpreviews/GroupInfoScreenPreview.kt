package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupInfoActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupInfoDialog
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupInfoScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupInfoUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupMemberUi

/** One group info state plus what is typed in the rename dialog. */
internal data class GroupInfoScreenCase(val state: GroupInfoUiState, val rename: String = "", val canRename: Boolean = false)

/** Every state of the group info screen, its dialogs included. */
internal class GroupInfoScreenStates : ScreenPreviewParameterProvider<GroupInfoScreenCase>() {
    private val me = GroupMemberUi("me", "You", "+91 90000 00000", null, isAdmin = true, isMe = true)
    private val alice = GroupMemberUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg", isAdmin = true, isMe = false)
    private val bob = GroupMemberUi("bob", "Bob", "+91 90000 00002", null, isAdmin = false, isMe = false)
    private val unknown = GroupMemberUi("u-42", "u-42", null, null, isAdmin = false, isMe = false)

    private val asAdmin = GroupInfoUiState(
        isLoading = false,
        title = "Weekend trip",
        avatarUrl = "https://example.com/group.jpg",
        members = listOf(me, alice, bob),
        isAdmin = true,
    )
    private val asMember = asAdmin.copy(members = listOf(me.copy(isAdmin = false), alice, bob), isAdmin = false)

    override val wideCases = listOf(
        "Admin" shows GroupInfoScreenCase(asAdmin),
        "Left the group" shows GroupInfoScreenCase(asMember.copy(members = listOf(alice, bob), isMember = false)),
    )

    override val cases = listOf(
        "Loading" shows GroupInfoScreenCase(GroupInfoUiState()),
        "Admin" shows GroupInfoScreenCase(asAdmin),
        "Member" shows GroupInfoScreenCase(asMember),
        "No photo, name not stored yet" shows GroupInfoScreenCase(asAdmin.copy(avatarUrl = null, members = listOf(me, alice, unknown))),
        "Uploading photo" shows GroupInfoScreenCase(asAdmin.copy(isUploadingPhoto = true)),
        "Left the group" shows GroupInfoScreenCase(asMember.copy(members = listOf(alice, bob), isMember = false)),
        "Not available" shows GroupInfoScreenCase(GroupInfoUiState(isLoading = false, isMember = false)),
        "Change failed" shows GroupInfoScreenCase(asAdmin.copy(error = "Only group admins can do that.")),
        "Rename" shows GroupInfoScreenCase(asAdmin.copy(dialog = GroupInfoDialog.Rename), rename = "Weekend trip 2026", canRename = true),
        "Renaming" shows GroupInfoScreenCase(
            asAdmin.copy(dialog = GroupInfoDialog.Rename, isWorking = true), rename = "Weekend trip 2026"
        ),
        "Member actions" shows GroupInfoScreenCase(asAdmin.copy(dialog = GroupInfoDialog.MemberActions(bob))),
        "Admin actions" shows GroupInfoScreenCase(asAdmin.copy(dialog = GroupInfoDialog.MemberActions(alice))),
        "Confirm remove" shows GroupInfoScreenCase(asAdmin.copy(dialog = GroupInfoDialog.ConfirmRemove(bob))),
        "Confirm leave" shows GroupInfoScreenCase(asMember.copy(dialog = GroupInfoDialog.ConfirmLeave)),
        "Leaving" shows GroupInfoScreenCase(asMember.copy(dialog = GroupInfoDialog.ConfirmLeave, isWorking = true)),
    )
}

@Preview
@Composable
private fun GroupInfoScreenPreview(
    @PreviewParameter(GroupInfoScreenStates::class) case: ScreenPreviewCase<GroupInfoScreenCase>,
) = GroupInfoScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun GroupInfoScreenPreviewBody(case: ScreenPreviewCase<GroupInfoScreenCase>) {
    ScreenPreview(case) { c ->
        GroupInfoScreenContent(
            state = c.state,
            renameText = rememberTextFieldState(c.rename),
            canRename = c.canRename,
            actions = GroupInfoActions(),
        )
    }
}
