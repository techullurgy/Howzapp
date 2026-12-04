package com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ManageGroupMembersUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.group.toMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.pickableContacts
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveContactsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Adding contacts to a group (admins). Members already in it are shown but can't be picked; "Add" adds the picked
 * ones and closes, or shows why it failed (the ones added before a failure stay added and show as members).
 */
@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class AddGroupMembersViewModel(
    @Provided observeContactsUseCase: ObserveContactsUseCase,
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    @Provided private val manageGroupMembersUseCase: ManageGroupMembersUseCase,
    private val savedStateHandle: SavedStateHandle,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    val search: TextFieldState =
        savedStateHandle.saveable(key = SEARCH_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val selectedIds = savedStateHandle.getStateFlow<List<String>>(SELECTED_KEY, emptyList())

    private data class Progress(val adding: Boolean = false, val error: GroupError? = null)

    private val progress = MutableStateFlow(Progress())
    private val closeChannel = Channel<Unit>(Channel.CONFLATED)

    /** Emits once the picked contacts were added; the screen then goes back. */
    val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()

    private val group = observeConversationUseCase(conversationId)

    private val picker: Flow<MemberPickerUiState> = combine(
        observeContactsUseCase(),
        snapshotFlow { search.text.toString() }.distinctUntilChanged().flatMapLatest { observeContactsUseCase(it) },
        group,
        selectedIds,
    ) { all, matching, conversation, selected ->
        val members = (conversation as? Conversation.Group)?.participants?.mapTo(HashSet()) { it.userId }.orEmpty()
        val picked = selected.filterNot { it in members }.toSet()
        val byId = all.associateBy { it.userId.id }
        MemberPickerUiState(
            isLoading = false,
            contacts = pickableContacts(matching, picked, members),
            selected = pickableContacts(picked.mapNotNull { byId[it] }, picked),
            hasContacts = all.isNotEmpty(),
        )
    }

    val state: StateFlow<AddGroupMembersUiState> = combine(picker, group, progress) { picker, conversation, progress ->
        val memberCount = (conversation as? Conversation.Group)?.participants?.size ?: 0
        AddGroupMembersUiState(
            groupTitle = (conversation as? Conversation.Group)?.title.orEmpty(),
            picker = picker,
            canAdd = picker.selected.isNotEmpty() && memberCount + picker.selected.size <= GroupLimits.MAX_OTHER_MEMBERS + 1 && !progress.adding,
            isAdding = progress.adding,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddGroupMembersUiState())

    fun onToggle(userId: String) {
        val current = selectedIds.value
        savedStateHandle[SELECTED_KEY] = if (userId in current) current - userId else current + userId
    }

    fun onAdd() {
        if (!state.value.canAdd) return
        val picked = state.value.picker.selected.map { UserId(it.userId) }
        progress.update { Progress(adding = true) }
        viewModelScope.launch {
            when (val result = manageGroupMembersUseCase.add(conversationId, picked)) {
                GroupResult.Done -> {
                    progress.update { Progress() }
                    closeChannel.send(Unit)
                }
                is GroupResult.Failed -> progress.update { Progress(error = result.error) }
            }
        }
    }

    private companion object {
        const val SEARCH_KEY = "add_members_search"
        const val SELECTED_KEY = "add_members_selected"
    }
}
