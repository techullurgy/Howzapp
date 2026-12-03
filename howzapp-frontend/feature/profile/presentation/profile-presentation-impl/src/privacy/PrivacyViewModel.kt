package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObservePrivacySettingsUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RefreshPrivacySettingsUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdatePrivacySettingsUseCase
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
 * Privacy settings: shows the stored settings (refreshed from the server when opened) and saves a chosen audience
 * right away. The stored settings change only once the server accepted it.
 */
@KoinViewModel
internal class PrivacyViewModel(
    @Provided observePrivacySettingsUseCase: ObservePrivacySettingsUseCase,
    @Provided refreshPrivacySettingsUseCase: RefreshPrivacySettingsUseCase,
    @Provided private val updatePrivacySettingsUseCase: UpdatePrivacySettingsUseCase,
) : ViewModel() {

    private data class Ui(val editing: PrivacyPart? = null, val saving: Boolean = false, val error: ProfileError? = null)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<PrivacyUiState> = combine(observePrivacySettingsUseCase(), ui) { settings, ui ->
        PrivacyUiState(settings = settings, editing = ui.editing, isSaving = ui.saving, error = ui.error?.toMessage())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacyUiState())

    init {
        viewModelScope.launch { refreshPrivacySettingsUseCase() }
    }

    fun onEdit(part: PrivacyPart) = ui.update { if (it.saving) it else it.copy(editing = part, error = null) }

    fun onDismiss() = ui.update { it.copy(editing = null) }

    fun onChoose(audience: PrivacyAudience) {
        val part = ui.value.editing ?: return
        val current = state.value.settings
        ui.value = Ui(saving = audience != current.audienceOf(part))
        if (audience == current.audienceOf(part)) return
        viewModelScope.launch {
            val result = updatePrivacySettingsUseCase(current.with(part, audience))
            ui.value = Ui(error = (result as? SaveResult.Failed)?.error)
        }
    }
}
