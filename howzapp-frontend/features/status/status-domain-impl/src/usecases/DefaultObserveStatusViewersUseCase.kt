package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusViewersUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveStatusViewersUseCase(
    @Provided private val statusRepository: StatusRepository,
) : ObserveStatusViewersUseCase {
    override fun invoke(statusId: String): Flow<List<StatusViewer>> =
        statusRepository.observeViewers(statusId)
}
