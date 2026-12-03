package com.techullurgy.howzapp.feature.status.domain.api.usecases

/** Fetches the current viewers of one of the signed-in user's statuses from the server. */
interface RefreshStatusViewersUseCase {
    suspend operator fun invoke(statusId: String): Result<Unit>
}
