package com.techullurgy.howzapp.feature.status.domain.impl.tasks

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import kotlin.time.Instant

/** Somebody watched one of the signed-in user's statuses: add them to its viewers. */
class StatusViewedEventHandlerTask(
    private val statusRepository: StatusRepository,
) {
    suspend operator fun invoke(statusId: String, viewerId: String, viewedAt: Instant) {
        statusRepository.saveViewers(statusId, listOf(StatusViewer(viewerId, viewedAt)))
    }
}
