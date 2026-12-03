package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.MarkStatusAsViewedUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.time.Clock

/**
 * Own statuses are stored as already seen, so "not seen yet" also means "someone else's": only
 * those are reported. The receipt is queued, and a status is reported once however often it is
 * watched; StatusViewReceiptsUpstreamObserver sends it when connected.
 */
@Factory
internal class DefaultMarkStatusAsViewedUseCase(
    @Provided private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
) : MarkStatusAsViewedUseCase {
    override suspend fun invoke(statusId: String) {
        val status = statusRepository.findStatus(statusId) ?: return
        val now = clock.now()
        if (status.seenByMe || !status.isActiveAt(now)) return

        statusRepository.markStatusSeen(statusId)
        statusRepository.queueViewReceipt(
            StatusViewReceipt(statusId = statusId, ownerId = status.userId, viewedAt = now)
        )
    }
}
