package com.techullurgy.howzapp.feature.status.domain.impl.tasks

import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlin.time.Clock

/**
 * Fetches the statuses created since the newest one this device has and stores the new ones.
 * The signed-in user's own statuses are stored as seen. Nothing is lost on failure: the next
 * sync starts from the same point.
 */
class StatusFeedSyncTask(
    private val statusRepository: StatusRepository,
    private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(): Result<Unit> {
        val ownerId = obtainOwnerUserUseCase()?.userId?.id
        val since = statusRepository.obtainLatestStatusCreatedAt()

        return statusRepository.fetchStatusFeed(since).map { fetched ->
            val now = clock.now()
            val toSave = fetched
                .filter { it.isActiveAt(now) }
                .map { if (it.userId == ownerId) it.copy(seenByMe = true) else it }
            if (toSave.isNotEmpty()) statusRepository.saveNewStatuses(toSave)
        }
    }
}
