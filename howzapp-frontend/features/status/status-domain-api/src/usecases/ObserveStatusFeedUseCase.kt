package com.techullurgy.howzapp.feature.status.domain.api.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import kotlinx.coroutines.flow.Flow

/**
 * The statuses to watch, one entry per user, most recently updated user first. Includes the
 * signed-in user. A status drops out of the feed the moment it reaches its 24 hours, without
 * waiting for the stored copy to be cleaned up.
 */
interface ObserveStatusFeedUseCase {
    operator fun invoke(): Flow<List<UserStatuses>>
}
