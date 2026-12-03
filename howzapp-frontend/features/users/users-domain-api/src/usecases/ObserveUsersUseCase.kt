package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.flow.Flow

/** The stored users among [userIds] (unknown ids are left out), updated as they change. */
interface ObserveUsersUseCase {
    operator fun invoke(userIds: List<UserId>): Flow<List<User>>
}
