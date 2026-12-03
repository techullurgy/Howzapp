package com.techullurgy.howzapp.feature.status.domain.api.usecases

interface DiscardFailedStatusUseCase {
    /** @return false when no status failed. */
    suspend operator fun invoke(outboxId: String): Boolean
}
