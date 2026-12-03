package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObservePendingStatusUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObservePendingStatusUseCase(
    @Provided private val statusRepository: StatusRepository,
) : ObservePendingStatusUseCase {
    override fun invoke(): Flow<StatusOutboxEntry?> = statusRepository.observeIncompleteOutboxEntry()
}
