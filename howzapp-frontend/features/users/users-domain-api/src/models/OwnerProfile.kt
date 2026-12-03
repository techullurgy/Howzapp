package com.techullurgy.howzapp.feature.users.domain.api.models

/**
 * The signed-in user's editable profile as the server confirmed it. Every field is the new value: null clears it
 * (no name, no about, no photo).
 */
data class OwnerProfile(
    val displayName: String?,
    val about: String?,
    val avatarUrl: String?,
)
