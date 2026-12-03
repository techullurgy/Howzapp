package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.runtime.Immutable

/** The profile editor; the name and about text live in the ViewModel's `TextFieldState`s. */
@Immutable
data class EditProfileUiState(
    val isLoading: Boolean = true,
    val avatarUrl: String? = null,
    val phone: String? = null,
    /** The stored name, for the avatar's initials. */
    val savedName: String? = null,
    val canSave: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val error: String? = null,
)
