package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.flow.Flow

/** [userId] as stored, updated as it changes; null while not stored. */
interface ObserveUserUseCase {
    operator fun invoke(userId: UserId): Flow<User?>
}
