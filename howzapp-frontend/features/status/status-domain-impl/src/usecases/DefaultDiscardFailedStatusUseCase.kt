package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.DiscardFailedStatusUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultDiscardFailedStatusUseCase(
    @Provided private val statusRepository: StatusRepository,
) : DiscardFailedStatusUseCase {
    override suspend fun invoke(outboxId: String): Boolean = statusRepository.discardFailedOutboxEntry(outboxId)
}
