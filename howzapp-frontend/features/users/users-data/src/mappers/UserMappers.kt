package com.techullurgy.howzapp.feature.users.data.mappers

import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus

internal fun UserEntity.toUser(): User = User(
    userId = UserId(userId),
    profileUrl = avatarUrl,
    userExistType = userExistType.toDomain(),
    contact = contact,
    name = displayName,
    // Live presence comes from the server; locally only the last-seen time is known.
    onlineStatus = lastSeenTime?.let { UserOnlineStatus.LastSeen(it) } ?: UserOnlineStatus.None,
    about = about,
)

internal fun UserExistTypeStored.toDomain(): UserExistType = when (this) {
    UserExistTypeStored.OWNER -> UserExistType.OWNER
    UserExistTypeStored.CONTACT -> UserExistType.CONTACT
    UserExistTypeStored.OTHER -> UserExistType.OTHER
}

/** A pushed or fetched user as a domain [User]; its type is not known here ([UserExistType.OTHER]). */
internal fun UserDto.toUser(): User = User(
    userId = UserId(userId),
    profileUrl = avatarUrl,
    userExistType = UserExistType.OTHER,
    contact = phone,
    name = displayName,
    onlineStatus = UserOnlineStatus.None,
    about = about,
)

/**
 * The row to store for a user fetched from the server as [type], over the [existing] row if any:
 * - the server's profile wins (name, photo, about, number);
 * - the last seen time is kept (presence owns it);
 * - an `OWNER` row stays `OWNER`, and a `CONTACT` is not downgraded by a plain lookup ([type] `OTHER`).
 */
internal fun UserDto.toEntity(type: UserExistTypeStored, existing: UserEntity?): UserEntity = UserEntity(
    userId = userId,
    userExistType = mergeType(new = type, existing = existing?.userExistType),
    contact = phone,
    displayName = displayName,
    avatarUrl = avatarUrl,
    lastSeenTime = existing?.lastSeenTime,
    about = about,
)

internal fun mergeType(new: UserExistTypeStored, existing: UserExistTypeStored?): UserExistTypeStored = when {
    existing == UserExistTypeStored.OWNER -> UserExistTypeStored.OWNER
    new == UserExistTypeStored.OTHER && existing == UserExistTypeStored.CONTACT -> UserExistTypeStored.CONTACT
    else -> new
}

internal fun User.toDto(): UserDto = UserDto(
    userId = userId.id,
    phone = contact,
    displayName = name,
    avatarUrl = profileUrl,
    about = about,
)
