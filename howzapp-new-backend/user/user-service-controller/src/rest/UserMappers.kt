package com.techullurgy.howzapp.server.user.controller.rest

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PresenceView
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.ProfileChanges
import com.techullurgy.howzapp.server.user.domain.model.UserView

internal fun UserView.toDto() = UserDto(
    userId = userId.value,
    phone = phone,
    displayName = displayName,
    avatarUrl = avatarUrl,
    about = about,
)

internal fun PresenceView.toDto() = PresenceDto(
    userId = userId.value,
    state = when (state) {
        PresenceState.ONLINE -> PresenceStateDto.ONLINE
        PresenceState.OFFLINE -> PresenceStateDto.OFFLINE
        PresenceState.UNKNOWN -> PresenceStateDto.UNKNOWN
    },
    lastSeen = lastSeen?.toEpochMilli(),
)

internal fun UpdateProfileRequest.toChanges() = ProfileChanges(
    displayName = displayName,
    about = about,
    avatarUrl = avatarUrl,
    removeAvatar = removeAvatar,
)

internal fun PrivacySettings.toDto() = PrivacySettingsDto(lastSeen.toDto(), profilePhoto.toDto(), about.toDto())

internal fun PrivacySettingsDto.toDomain() = PrivacySettings(lastSeen.toDomain(), profilePhoto.toDomain(), about.toDomain())

private fun Audience.toDto() = when (this) {
    Audience.EVERYONE -> PrivacyAudienceDto.EVERYONE
    Audience.CONTACTS -> PrivacyAudienceDto.CONTACTS
    Audience.NOBODY -> PrivacyAudienceDto.NOBODY
}

private fun PrivacyAudienceDto.toDomain() = when (this) {
    PrivacyAudienceDto.EVERYONE -> Audience.EVERYONE
    PrivacyAudienceDto.CONTACTS -> Audience.CONTACTS
    PrivacyAudienceDto.NOBODY -> Audience.NOBODY
}

/** Ids from a request; a malformed one is a 400. */
internal fun List<String>.toUserIds() = map(UserId::parse)
