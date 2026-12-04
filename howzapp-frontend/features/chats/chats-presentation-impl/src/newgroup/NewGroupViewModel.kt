package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CreateGroupUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.group.toMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.pickableContacts
import com.techullurgy.howzapp.feature.users.domain.api.models.User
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
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Creating a group: pick contacts (searchable), then name the group and optionally pick a photo. What is typed,
 * picked and the current step survive configuration changes and process death. Creating it stores it and emits its
 * id on [createdEvents]; the screen then opens it.
 */
@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class NewGroupViewModel(
    @Provided observeContactsUseCase: ObserveContactsUseCase,
    @Provided private val createGroupUseCase: CreateGroupUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val search: TextFieldState =
        savedStateHandle.saveable(key = SEARCH_KEY, saver = TextFieldState.Saver) { TextFieldState() }
    val title: TextFieldState =
        savedStateHandle.saveable(key = TITLE_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val selectedIds = savedStateHandle.getStateFlow<List<String>>(SELECTED_KEY, emptyList())
    private val step = savedStateHandle.getStateFlow(STEP_KEY, NewGroupStep.Members.name)
    private val iconFile = savedStateHandle.getStateFlow<String?>(ICON_KEY, null)

    private data class Progress(val creating: Boolean = false, val error: GroupError? = null)

    private val progress = MutableStateFlow(Progress())
    private val createdChannel = Channel<String>(Channel.CONFLATED)

    /** The new group's conversation id, once it was created. */
    val createdEvents: Flow<String> = createdChannel.receiveAsFlow()

    /** Every contact (for the picked strip) and the ones matching the search (for the list); null until loaded. */
    private val contacts: Flow<Pair<List<User>, List<User>>> = combine(
        observeContactsUseCase(),
        snapshotFlow { search.text.toString() }.distinctUntilChanged().flatMapLatest { observeContactsUseCase(it) },
    ) { all, matching -> all to matching }

    private val picker: Flow<MemberPickerUiState> = combine(contacts, selectedIds) { (all, matching), selected ->
        val selectedSet = selected.toSet()
        val byId = all.associateBy { it.userId.id }
        MemberPickerUiState(
            isLoading = false,
            contacts = pickableContacts(matching, selectedSet),
            selected = pickableContacts(selected.mapNotNull { byId[it] }, selectedSet),
            hasContacts = all.isNotEmpty(),
        )
    }

    val state: StateFlow<NewGroupUiState> = combine(
        picker,
        step,
        iconFile,
        progress,
        snapshotFlow { title.text.toString() },
    ) { picker, step, icon, progress, typedTitle ->
        val count = picker.selected.size
        val validTitle = typedTitle.isNotBlank() && typedTitle.trim().length <= GroupLimits.MAX_TITLE_LENGTH
        NewGroupUiState(
            step = NewGroupStep.valueOf(step),
            picker = picker,
            canContinue = count in 1..GroupLimits.MAX_OTHER_MEMBERS,
            iconFile = icon,
            canCreate = count > 0 && validTitle && !progress.creating,
            isCreating = progress.creating,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewGroupUiState())

    fun onToggle(userId: String) {
        val current = selectedIds.value
        savedStateHandle[SELECTED_KEY] = if (userId in current) current - userId else current + userId
    }

    fun onNext() {
        if (state.value.canContinue) savedStateHandle[STEP_KEY] = NewGroupStep.Details.name
    }

    /** Back from the name step returns to the members; false when there is no step to go back to (close). */
    fun onBack(): Boolean {
        if (NewGroupStep.valueOf(step.value) == NewGroupStep.Members || progress.value.creating) {
            return progress.value.creating
        }
        savedStateHandle[STEP_KEY] = NewGroupStep.Members.name
        return true
    }

    fun onIconPicked(fileIdentifier: String) {
        savedStateHandle[ICON_KEY] = fileIdentifier
    }

    fun onCreate() {
        if (!state.value.canCreate) return
        progress.update { Progress(creating = true) }
        viewModelScope.launch {
            val result = createGroupUseCase(
                title = title.text.toString(),
                members = selectedIds.value.map(::UserId),
                iconFile = iconFile.value,
            )
            when (result) {
                is CreateGroupResult.Created -> {
                    progress.update { Progress() }
                    createdChannel.send(result.conversationId)
                }
                is CreateGroupResult.Failed -> progress.update { Progress(error = result.error) }
            }
        }
    }

    private companion object {
        const val SEARCH_KEY = "new_group_search"
        const val TITLE_KEY = "new_group_title"
        const val SELECTED_KEY = "new_group_selected"
        const val STEP_KEY = "new_group_step"
        const val ICON_KEY = "new_group_icon"
    }
}
