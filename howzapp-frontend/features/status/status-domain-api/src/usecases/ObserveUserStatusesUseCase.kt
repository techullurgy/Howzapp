package com.techullurgy.howzapp.feature.status.domain.api.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import kotlinx.coroutines.flow.Flow

/** One user's active statuses, or null when they have none (any more). */
interface ObserveUserStatusesUseCase {
    operator fun invoke(userId: String): Flow<UserStatuses?>
}
