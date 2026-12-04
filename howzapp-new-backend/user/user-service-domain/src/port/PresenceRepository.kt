package com.techullurgy.howzapp.server.user.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.Presence

interface PresenceRepository {
    suspend fun findByIds(userIds: Collection<UserId>): List<Presence>

    /**
     * Stores [presence] unless a newer one (by `updatedAt`) is stored already, so late or repeated events are
     * ignored. Returns whether it was stored.
     */
    suspend fun saveIfNewer(presence: Presence): Boolean
}
