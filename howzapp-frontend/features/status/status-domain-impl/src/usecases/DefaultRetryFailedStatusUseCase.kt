package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RetryFailedStatusUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRetryFailedStatusUseCase(
    @Provided private val statusRepository: StatusRepository,
) : RetryFailedStatusUseCase {
    override suspend fun invoke(outboxId: String): Boolean = statusRepository.retryFailedOutboxEntry(outboxId)
}
