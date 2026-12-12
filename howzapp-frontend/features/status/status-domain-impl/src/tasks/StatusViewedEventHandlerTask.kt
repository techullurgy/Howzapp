package com.techullurgy.howzapp.feature.status.domain.impl.tasks

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import kotlin.time.Instant

/** Somebody watched one of the signed-in user's statuses: look them up (for their name) and add them to its viewers. */
class StatusViewedEventHandlerTask(
    private val statusRepository: StatusRepository,
    private val resolveUsers: ResolveUsersUseCase,
) {
    suspend operator fun invoke(statusId: String, viewerId: String, viewedAt: Instant) {
        resolveUsers(listOf(UserId(viewerId)))
        statusRepository.saveViewers(statusId, listOf(StatusViewer(viewerId, viewedAt)))
    }
}
