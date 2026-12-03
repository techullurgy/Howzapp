package com.techullurgy.howzapp.feature.status.domain.api.usecases

/**
 * The user watched a status. It is marked seen locally and reported to the server (once, when
 * a connection is available). Own and expired statuses are ignored.
 */
interface MarkStatusAsViewedUseCase {
    suspend operator fun invoke(statusId: String)
}
