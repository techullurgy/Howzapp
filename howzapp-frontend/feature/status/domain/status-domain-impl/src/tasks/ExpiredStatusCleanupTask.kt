package com.techullurgy.howzapp.feature.status.domain.impl.tasks

import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import kotlin.time.Clock

/** Deletes the statuses that reached their 24 hours, with their viewers. */
class ExpiredStatusCleanupTask(
    private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
) {
    /** @return how many statuses were deleted. */
    suspend operator fun invoke(): Int = statusRepository.deleteExpiredStatuses(clock.now())
}
