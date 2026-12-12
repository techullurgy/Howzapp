package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.runtime.Immutable

/** The new user's profile setup; the name lives in the ViewModel's `TextFieldState`. */
@Immutable
data class ProfileSetupUiState(
    val avatarUrl: String? = null,
    val canContinue: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val error: String? = null,
)
