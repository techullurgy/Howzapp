package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObserveOwnProfileUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RemoveAvatarUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateAvatarUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateProfileUseCase
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.toMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Editing the own name, about and photo. The text fields start from the stored profile once (not again after a
 * configuration change or process death, which keep what was typed); "Save" sends only what changed and closes the
 * editor when the server accepted it. A picked photo is uploaded and saved right away.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@KoinViewModel
internal class EditProfileViewModel(
    @Provided observeOwnProfileUseCase: ObserveOwnProfileUseCase,
    @Provided private val updateProfileUseCase: UpdateProfileUseCase,
    @Provided private val updateAvatarUseCase: UpdateAvatarUseCase,
    @Provided private val removeAvatarUseCase: RemoveAvatarUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val name: TextFieldState =
        savedStateHandle.saveable(key = NAME_KEY, saver = TextFieldState.Saver) { TextFieldState() }
    val about: TextFieldState =
        savedStateHandle.saveable(key = ABOUT_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private data class Progress(val saving: Boolean = false, val uploading: Boolean = false, val error: ProfileError? = null)

    private val progress = MutableStateFlow(Progress())
    private val closeChannel = Channel<Unit>(Channel.CONFLATED)

    /** Emits once the edits were saved; the screen then goes back. */
    val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()

    private val owner = observeOwnProfileUseCase()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        if (savedStateHandle.get<Boolean>(PREFILLED_KEY) != true) {
            viewModelScope.launch {
                val stored = owner.filterNotNull().first()
                name.setTextAndPlaceCursorAtEnd(stored.name.orEmpty())
                about.setTextAndPlaceCursorAtEnd(stored.about.orEmpty())
                savedStateHandle[PREFILLED_KEY] = true
            }
        }
    }

    val state: StateFlow<EditProfileUiState> = combine(
        owner,
        snapshotFlow { name.text.toString() to about.text.toString() },
        progress,
    ) { owner, (typedName, typedAbout), progress ->
        val changed = owner != null &&
            (typedName.trim() != owner.name.orEmpty() || typedAbout.trim() != owner.about.orEmpty())
        EditProfileUiState(
            isLoading = owner == null,
            avatarUrl = owner?.profileUrl,
            phone = owner?.contact,
            savedName = owner?.name,
            canSave = changed && typedName.isNotBlank() && !progress.saving && !progress.uploading,
            isSaving = progress.saving,
            isUploadingAvatar = progress.uploading,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EditProfileUiState())

    fun onSave() {
        val stored = owner.value ?: return
        if (!state.value.canSave) return
        val newName = name.text.toString().trim().takeIf { it != stored.name.orEmpty() }
        val newAbout = about.text.toString().trim().takeIf { it != stored.about.orEmpty() }
        progress.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = updateProfileUseCase(displayName = newName, about = newAbout)) {
                SaveResult.Saved -> {
                    progress.update { it.copy(saving = false) }
                    closeChannel.send(Unit)
                }
                is SaveResult.Failed -> progress.update { it.copy(saving = false, error = result.error) }
            }
        }
    }

    fun onAvatarPicked(fileIdentifier: String) = changeAvatar { updateAvatarUseCase(fileIdentifier) }

    fun onRemoveAvatar() = changeAvatar { removeAvatarUseCase() }

    private fun changeAvatar(change: suspend () -> SaveResult) {
        if (progress.value.uploading || progress.value.saving) return
        progress.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            val result = change()
            progress.update { it.copy(uploading = false, error = (result as? SaveResult.Failed)?.error) }
        }
    }

    private companion object {
        const val NAME_KEY = "edit_profile_name"
        const val ABOUT_KEY = "edit_profile_about"
        const val PREFILLED_KEY = "edit_profile_prefilled"
    }
}
