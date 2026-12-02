package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/** Looks the user up in the local users table; the signed-in user is the OWNER row. */
@Factory
internal class DefaultObtainUserFromUserIdUseCase(
    @Provided private val userDao: UserDao,
) : ObtainUserFromUserIdUseCase {
    override suspend operator fun invoke(userId: UserId): User? =
        userDao.findUser(userId.id)?.toUser()
}

internal fun UserEntity.toUser(): User = User(
    userId = UserId(userId),
    profileUrl = avatarUrl,
    userExistType = when (userExistType) {
        UserExistTypeStored.OWNER -> UserExistType.OWNER
        UserExistTypeStored.CONTACT -> UserExistType.CONTACT
        UserExistTypeStored.OTHER -> UserExistType.OTHER
    },
    contact = contact,
    name = displayName,
    // Live presence comes from the server; locally only the last-seen time is known.
    onlineStatus = lastSeenTime?.let { UserOnlineStatus.LastSeen(it) } ?: UserOnlineStatus.None
)
