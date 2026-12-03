package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

/** A user as the requester may see them (the server leaves out what their privacy settings hide). */
@Serializable
data class UserDto(
    val userId: String,
    /** Phone number in E.164 form. */
    val phone: String,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val about: String? = null,
)
