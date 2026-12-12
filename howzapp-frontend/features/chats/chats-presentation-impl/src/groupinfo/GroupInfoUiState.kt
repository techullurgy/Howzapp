package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.runtime.Immutable

/** A group member as the group info screen shows them. */
@Immutable
internal data class GroupMemberUi(
    val userId: String,
    val name: String,
    val phone: String?,
    val avatarUrl: String?,
    val isAdmin: Boolean,
    val isMe: Boolean,
)

/** The dialog the group info screen shows, if any. */
internal sealed interface GroupInfoDialog {
    data object Rename : GroupInfoDialog
    data class MemberActions(val member: GroupMemberUi) : GroupInfoDialog
    data class ConfirmRemove(val member: GroupMemberUi) : GroupInfoDialog
    data object ConfirmLeave : GroupInfoDialog
}

@Immutable
internal data class GroupInfoUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val avatarUrl: String? = null,
    /** You first, then admins, then everyone else by name. */
    val members: List<GroupMemberUi> = emptyList(),
    /** You may rename the group, change its photo and manage members. */
    val isAdmin: Boolean = false,
    /** False once you left or were removed: the screen only shows the group. */
    val isMember: Boolean = true,
    val isUploadingPhoto: Boolean = false,
    /** A member change, rename or leave is being sent. */
    val isWorking: Boolean = false,
    val dialog: GroupInfoDialog? = null,
    val error: String? = null,
) {
    val memberCount: Int get() = members.size
}
