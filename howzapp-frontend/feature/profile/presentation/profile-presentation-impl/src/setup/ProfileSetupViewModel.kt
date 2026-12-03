package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.CompleteProfileSetupUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObserveOwnProfileUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateAvatarUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateProfileUseCase
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.toMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Right after sign-up: the user enters a name (required) and may pick a photo (uploaded right away). "Next" saves the
 * name, then marks the setup done; the app shell then shows the tabs.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@KoinViewModel
internal class ProfileSetupViewModel(
    @Provided observeOwnProfileUseCase: ObserveOwnProfileUseCase,
    @Provided private val updateProfileUseCase: UpdateProfileUseCase,
    @Provided private val updateAvatarUseCase: UpdateAvatarUseCase,
    @Provided private val completeProfileSetupUseCase: CompleteProfileSetupUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val name: TextFieldState =
        savedStateHandle.saveable(key = NAME_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private data class Progress(val saving: Boolean = false, val uploading: Boolean = false, val error: ProfileError? = null)

    private val progress = MutableStateFlow(Progress())

    val state: StateFlow<ProfileSetupUiState> = combine(
        observeOwnProfileUseCase(),
        snapshotFlow { name.text.isNotBlank() },
        progress,
    ) { owner, hasName, progress ->
        ProfileSetupUiState(
            avatarUrl = owner?.profileUrl,
            canContinue = hasName && !progress.saving && !progress.uploading,
            isSaving = progress.saving,
            isUploadingAvatar = progress.uploading,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileSetupUiState())

    fun onContinue() {
        if (!state.value.canContinue) return
        progress.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = updateProfileUseCase(displayName = name.text.toString())) {
                SaveResult.Saved -> {
                    completeProfileSetupUseCase()
                    progress.update { it.copy(saving = false) }
                }
                is SaveResult.Failed -> progress.update { it.copy(saving = false, error = result.error) }
            }
        }
    }

    fun onAvatarPicked(fileIdentifier: String) {
        if (progress.value.uploading || progress.value.saving) return
        progress.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            val result = updateAvatarUseCase(fileIdentifier)
            progress.update { it.copy(uploading = false, error = (result as? SaveResult.Failed)?.error) }
        }
    }

    private companion object {
        const val NAME_KEY = "profile_setup_name"
    }
}
