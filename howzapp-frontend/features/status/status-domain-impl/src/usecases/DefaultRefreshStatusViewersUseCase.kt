package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RefreshStatusViewersUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRefreshStatusViewersUseCase(
    @Provided private val statusRepository: StatusRepository,
    @Provided private val resolveUsersUseCase: ResolveUsersUseCase,
) : RefreshStatusViewersUseCase {
    override suspend fun invoke(statusId: String): Result<Unit> =
        statusRepository.fetchViewers(statusId).map { viewers ->
            resolveUsersUseCase(viewers.map { UserId(it.userId) }.distinct())
            statusRepository.saveViewers(statusId, viewers)
        }
}
