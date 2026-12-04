package com.techullurgy.howzapp.server.status.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import java.time.Instant

interface StatusRepository {
    /** False when the owner already has a status with this `localBatchId` (a retried creation). */
    suspend fun insert(status: Status): Boolean

    suspend fun findById(id: StatusId): Status?

    suspend fun findByBatch(owner: UserId, localBatchId: String): Status?

    /** Active statuses (`expiresAt > now`) of [owners] created after [since], oldest first, at most [limit]. */
    suspend fun feed(owners: Set<UserId>, since: Instant, now: Instant, limit: Int): List<Status>

    /** Removes a status and its views. */
    suspend fun delete(id: StatusId)

    /** Removes statuses (and their views) that expired before [cutoff]; returns how many. */
    suspend fun deleteExpiredBefore(cutoff: Instant, limit: Int): Int
}

interface ViewRepository {
    /** Records a view; false when [view]'s viewer had already watched that status. */
    suspend fun addIfAbsent(view: StatusView): Boolean

    /** Viewers of a status, earliest first. */
    suspend fun viewersOf(id: StatusId): List<StatusView>
}

/**
 * This service's copy of the contact lists (from the user service's `user.contact-added` / `-removed` events), so a
 * feed needs no call to the user service.
 */
interface ContactGraph {
    suspend fun add(owner: UserId, contact: UserId)

    suspend fun remove(owner: UserId, contact: UserId)

    /** Users with [userId] in their contacts whom [userId] also has: who sees [userId]'s statuses, and whose [userId] sees. */
    suspend fun mutualContactsOf(userId: UserId): Set<UserId>

    suspend fun areMutual(a: UserId, b: UserId): Boolean
}

fun interface StatusNotifier {
    suspend fun notify(notifications: List<StatusNotification>)
}
