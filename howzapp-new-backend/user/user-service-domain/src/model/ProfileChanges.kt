package com.techullurgy.howzapp.server.user.domain.model

/** A profile edit: only non-null fields change; [removeAvatar] clears the photo (and wins over [avatarUrl]). */
data class ProfileChanges(
    val displayName: String? = null,
    val about: String? = null,
    val avatarUrl: String? = null,
    val removeAvatar: Boolean = false,
)
