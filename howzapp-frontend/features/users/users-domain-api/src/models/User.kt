package com.techullurgy.howzapp.feature.users.domain.api.models

/** A user the app shows. [contact] is the phone number, [about] their status line. */
data class User(
    val userId: UserId,
    val profileUrl: String?,
    val userExistType: UserExistType,
    val contact: String,
    val name: String?,
    val onlineStatus: UserOnlineStatus,
    val about: String? = null,
) {
    val displayName: String = name ?: contact
}
