package com.techullurgy.howzapp.feature.users.domain.api.repositories

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.coroutines.flow.Flow

interface UserPresenceRepository {
    /**
     * [userId]'s presence while collected: the last known value at once, a fresh server snapshot
     * on every (re)connection, and live changes after that.
     */
    fun observePresence(userId: UserId): Flow<UserOnlineStatus>
}
