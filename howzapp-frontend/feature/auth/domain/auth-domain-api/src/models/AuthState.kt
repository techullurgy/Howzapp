package com.techullurgy.howzapp.feature.auth.domain.api.models

/** Whether a user is signed in on this device. Derived from the stored session only (no network). */
sealed interface AuthState {
    data object SignedOut : AuthState

    /** [profileSetupPending]: the account was just created and the user has not set up their profile yet. */
    data class SignedIn(val userId: String, val profileSetupPending: Boolean) : AuthState
}
