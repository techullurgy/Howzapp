package com.techullurgy.howzapp.common.requests

import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import kotlinx.serialization.Serializable

/**
 * `PATCH /me/profile` → `UserDto`. Only the non-null fields change; [removeAvatar] clears the photo
 * ([avatarUrl] is then ignored). [avatarUrl] is the public url of an already uploaded image.
 */
@Serializable
data class UpdateProfileRequest(
    val displayName: String? = null,
    val about: String? = null,
    val avatarUrl: String? = null,
    val removeAvatar: Boolean = false,
)

/** `PUT /me/privacy` → `PrivacySettingsDto`. */
@Serializable
data class UpdatePrivacyRequest(
    val settings: PrivacySettingsDto,
)
