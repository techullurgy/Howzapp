package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

/** Who may see each part of the requester's profile. */
@Serializable
data class PrivacySettingsDto(
    val lastSeen: PrivacyAudienceDto,
    val profilePhoto: PrivacyAudienceDto,
    val about: PrivacyAudienceDto,
)

@Serializable
enum class PrivacyAudienceDto { EVERYONE, CONTACTS, NOBODY }
