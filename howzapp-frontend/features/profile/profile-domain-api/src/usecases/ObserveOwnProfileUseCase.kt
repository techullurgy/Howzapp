package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import kotlinx.coroutines.flow.Flow

/** The signed-in user as the users feature stores it; null until it is loaded. */
interface ObserveOwnProfileUseCase {
    operator fun invoke(): Flow<User?>
}
