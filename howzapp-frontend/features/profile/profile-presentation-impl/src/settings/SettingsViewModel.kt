package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.SignOutUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObserveOwnProfileUseCase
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
 * The Settings tab: the own profile as stored by the users feature, and signing out (after a confirmation). Signing
 * out ends the session; the app shell then shows the sign-in screen, so there is no "signed out" event here.
 */
@KoinViewModel
internal class SettingsViewModel(
    @Provided observeOwnProfileUseCase: ObserveOwnProfileUseCase,
    @Provided private val signOutUseCase: SignOutUseCase,
) : ViewModel() {

    private data class SignOut(val confirming: Boolean = false, val running: Boolean = false)

    private val signOut = MutableStateFlow(SignOut())

    val state: StateFlow<SettingsUiState> = combine(observeOwnProfileUseCase(), signOut) { owner, signOut ->
        SettingsUiState(
            isLoading = owner == null,
            name = owner?.name,
            about = owner?.about,
            phone = owner?.contact,
            avatarUrl = owner?.profileUrl,
            confirmSignOut = signOut.confirming,
            isSigningOut = signOut.running,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onSignOutClick() = signOut.update { if (it.running) it else it.copy(confirming = true) }

    fun onDismissSignOut() = signOut.update { it.copy(confirming = false) }

    fun onConfirmSignOut() {
        if (signOut.value.running) return
        signOut.value = SignOut(running = true)
        viewModelScope.launch {
            try {
                signOutUseCase()
            } finally {
                signOut.value = SignOut()
            }
        }
    }
}
