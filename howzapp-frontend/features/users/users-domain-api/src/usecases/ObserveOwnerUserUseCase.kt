package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import kotlinx.coroutines.flow.Flow

/** The signed-in user (the OWNER row), updated as it changes; null until it is stored. */
interface ObserveOwnerUserUseCase {
    operator fun invoke(): Flow<User?>
}
