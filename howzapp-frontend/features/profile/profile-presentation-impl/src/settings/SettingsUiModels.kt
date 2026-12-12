package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.compose.runtime.Immutable

/** The Settings tab: the own profile summary and the sign-out confirmation. */
@Immutable
data class SettingsUiState(
    val isLoading: Boolean = true,
    val name: String? = null,
    val about: String? = null,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val confirmSignOut: Boolean = false,
    val isSigningOut: Boolean = false,
)
