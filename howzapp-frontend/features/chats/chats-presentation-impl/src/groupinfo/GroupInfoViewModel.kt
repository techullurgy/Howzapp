package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.memberIds
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditGroupUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ManageGroupMembersUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.group.toMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * One group's info: name, photo, members (live: names fill in as they are stored) and what an admin may change.
 * Every change goes to the server first; the stored group, and so this screen, follows once it is accepted.
 */
@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class GroupInfoViewModel(
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided observeOwnerUserUseCase: ObserveOwnerUserUseCase,
    @Provided private val editGroupUseCase: EditGroupUseCase,
    @Provided private val manageGroupMembersUseCase: ManageGroupMembersUseCase,
    savedStateHandle: SavedStateHandle,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    /** What is typed in the rename dialog. */
    val renameText: TextFieldState =
        savedStateHandle.saveable(key = RENAME_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private data class Progress(
        val uploading: Boolean = false,
        val working: Boolean = false,
        val dialog: GroupInfoDialog? = null,
        val error: GroupError? = null,
    )

    private val progress = MutableStateFlow(Progress())

    private data class Loaded(val group: Conversation.Group?, val me: User?, val users: Map<UserId, User>)

    private val loaded: Flow<Loaded> = observeConversationUseCase(conversationId).flatMapLatest { conversation ->
        val group = conversation as? Conversation.Group
        combine(
            observeOwnerUserUseCase(),
            group?.let { observeUsersUseCase.observeUserMap(it.memberIds) } ?: flowOf(emptyMap()),
        ) { me, users -> Loaded(group, me, users) }
    }

    val state: StateFlow<GroupInfoUiState> = combine(loaded, progress) { loaded, progress ->
        val group = loaded.group ?: return@combine GroupInfoUiState(isLoading = false, isMember = false)
        val myId = loaded.me?.userId?.id
        val members = group.participants.map { participant ->
            val user = loaded.users[UserId(participant.userId)]
            val isMe = participant.userId == myId
            GroupMemberUi(
                userId = participant.userId,
                name = if (isMe) "You" else user?.displayName ?: participant.userId,
                phone = user?.contact,
                avatarUrl = user?.profileUrl,
                isAdmin = participant.type == GroupParticipantType.ADMIN,
                isMe = isMe,
            )
        }.sortedWith(compareByDescending<GroupMemberUi> { it.isMe }.thenByDescending { it.isAdmin }.thenBy { it.name.lowercase() })
        val me = members.firstOrNull { it.isMe }
        GroupInfoUiState(
            isLoading = false,
            title = group.title,
            avatarUrl = group.avatarUrl,
            members = members,
            isAdmin = me?.isAdmin == true,
            isMember = me != null,
            isUploadingPhoto = progress.uploading,
            isWorking = progress.working,
            dialog = progress.dialog,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupInfoUiState())

    /** Rename can be sent: a different, valid name, and nothing else in progress. */
    val canRename: StateFlow<Boolean> = combine(state, snapshotFlow { renameText.text.toString() }) { state, typed ->
        val name = typed.trim()
        name.isNotEmpty() && name.length <= GroupLimits.MAX_TITLE_LENGTH && name != state.title && !state.isWorking
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onRenameClick() {
        if (!state.value.isAdmin) return
        renameText.setTextAndPlaceCursorAtEnd(state.value.title)
        progress.update { it.copy(dialog = GroupInfoDialog.Rename, error = null) }
    }

    fun onRenameConfirm() {
        if (!canRename.value) return
        val title = renameText.text.toString()
        send { editGroupUseCase.rename(conversationId, title) }
    }

    fun onIconPicked(fileIdentifier: String) {
        if (!state.value.isAdmin || progress.value.uploading) return
        progress.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            val result = editGroupUseCase.changeIcon(conversationId, fileIdentifier)
            progress.update { it.copy(uploading = false, error = (result as? GroupResult.Failed)?.error) }
        }
    }

    /** An admin tapped another member: offer the admin and remove actions. */
    fun onMemberClick(member: GroupMemberUi) {
        if (!state.value.isAdmin || member.isMe || !state.value.isMember) return
        progress.update { it.copy(dialog = GroupInfoDialog.MemberActions(member), error = null) }
    }

    fun onSetAdmin(member: GroupMemberUi, admin: Boolean) =
        send { manageGroupMembersUseCase.setAdmin(conversationId, UserId(member.userId), admin) }

    fun onRemoveClick(member: GroupMemberUi) = progress.update { it.copy(dialog = GroupInfoDialog.ConfirmRemove(member)) }

    fun onRemoveConfirm(member: GroupMemberUi) =
        send { manageGroupMembersUseCase.remove(conversationId, UserId(member.userId)) }

    fun onLeaveClick() = progress.update { it.copy(dialog = GroupInfoDialog.ConfirmLeave, error = null) }

    fun onLeaveConfirm() = send { manageGroupMembersUseCase.leave(conversationId) }

    fun onDismissDialog() = progress.update { if (it.working) it else it.copy(dialog = null) }

    /** Sends one change, one at a time; the dialog closes either way and a failure shows its error on the screen. */
    private fun send(change: suspend () -> GroupResult) {
        if (progress.value.working) return
        progress.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            when (val result = change()) {
                GroupResult.Done -> progress.update { it.copy(working = false, dialog = null) }
                is GroupResult.Failed -> progress.update { it.copy(working = false, dialog = null, error = result.error) }
            }
        }
    }

    private companion object {
        const val RENAME_KEY = "group_info_rename"
    }
}
