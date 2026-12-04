package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.coroutines.flow.Flow

/** Online / last seen for one user, kept live while collected. */
interface ObserveUserPresenceUseCase {
    operator fun invoke(userId: UserId): Flow<UserOnlineStatus>
}
