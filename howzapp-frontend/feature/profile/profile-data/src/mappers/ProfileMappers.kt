package com.techullurgy.howzapp.feature.profile.data.mappers

import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.profile.db.entities.PrivacySettingsEntity
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileException
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import kotlinx.io.IOException

internal fun UserDto.toOwnerProfile() = OwnerProfile(displayName = displayName, about = about, avatarUrl = avatarUrl)

internal fun PrivacySettingsDto.toDomain() = PrivacySettings(lastSeen.toDomain(), profilePhoto.toDomain(), about.toDomain())
internal fun PrivacySettings.toDto() = PrivacySettingsDto(lastSeen.toDto(), profilePhoto.toDto(), about.toDto())

internal fun PrivacySettings.toEntity() = PrivacySettingsEntity(
    lastSeen = lastSeen.name,
    profilePhoto = profilePhoto.name,
    about = about.name,
)

/** Unknown stored names fall back to the default audience. */
internal fun PrivacySettingsEntity.toDomain() = PrivacySettings(
    lastSeen = audienceOf(lastSeen),
    profilePhoto = audienceOf(profilePhoto),
    about = audienceOf(about),
)

private fun audienceOf(name: String) = PrivacyAudience.entries.firstOrNull { it.name == name } ?: PrivacyAudience.EVERYONE

private fun PrivacyAudienceDto.toDomain() = when (this) {
    PrivacyAudienceDto.EVERYONE -> PrivacyAudience.EVERYONE
    PrivacyAudienceDto.CONTACTS -> PrivacyAudience.CONTACTS
    PrivacyAudienceDto.NOBODY -> PrivacyAudience.NOBODY
}

private fun PrivacyAudience.toDto() = when (this) {
    PrivacyAudience.EVERYONE -> PrivacyAudienceDto.EVERYONE
    PrivacyAudience.CONTACTS -> PrivacyAudienceDto.CONTACTS
    PrivacyAudience.NOBODY -> PrivacyAudienceDto.NOBODY
}

/** A network failure as a [ProfileException]: unreachable, refused (4xx) or unknown. */
internal fun Throwable.toProfileException(): ProfileException = when (this) {
    is ProfileException -> this
    is HttpException -> ProfileException(if (status in 400..499) ProfileError.Rejected else ProfileError.Unknown, this)
    is IOException -> ProfileException(ProfileError.NoConnection, this)
    else -> ProfileException(ProfileError.Unknown, this)
}
