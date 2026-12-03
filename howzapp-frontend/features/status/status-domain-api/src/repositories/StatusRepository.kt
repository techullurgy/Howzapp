package com.techullurgy.howzapp.feature.status.domain.api.repositories

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface StatusRepository {

    // --- Statuses (local) ---

    /** Every stored status, oldest first. Expired ones are removed shortly after they expire. */
    fun observeStatuses(): Flow<List<StatusItem>>

    /** Stores the statuses this device does not have yet; known ones are left untouched. */
    suspend fun saveNewStatuses(statuses: List<StatusItem>)

    suspend fun findStatus(statusId: String): StatusItem?

    suspend fun markStatusSeen(statusId: String)

    suspend fun obtainLatestStatusCreatedAt(): Instant?

    /** The soonest expiry among stored statuses; null when none is stored. */
    fun observeEarliestExpiry(): Flow<Instant?>

    /** @return how many statuses were deleted. */
    suspend fun deleteExpiredStatuses(now: Instant): Int

    // --- Statuses (server) ---

    /** Active statuses created after [since] (all active ones when null). */
    suspend fun fetchStatusFeed(since: Instant?): Result<List<StatusItem>>

    // --- Viewers of the signed-in user's statuses ---

    /** Newest viewer first. */
    fun observeViewers(statusId: String): Flow<List<StatusViewer>>

    suspend fun saveViewers(statusId: String, viewers: List<StatusViewer>)

    suspend fun fetchViewers(statusId: String): Result<List<StatusViewer>>

    // --- "I watched it" receipts ---

    /** @return false when a receipt for this status was already queued (or sent). */
    suspend fun queueViewReceipt(receipt: StatusViewReceipt): Boolean

    fun observeUnsentViewReceipts(): Flow<List<StatusViewReceipt>>

    suspend fun sendViewReceipt(receipt: StatusViewReceipt): Result<Unit>

    suspend fun markViewReceiptSent(statusId: String)

    // --- Creating a status ---

    /**
     * Stores [entry] unless another status is still being created (PENDING or FAILED), in one
     * transaction.
     * @return false when another status is in progress and nothing was stored.
     */
    suspend fun enqueueOutboxEntryIfIdle(entry: StatusOutboxEntry): Boolean

    /** The status being created, or null. Re-emits after every outbox write. */
    fun observeIncompleteOutboxEntry(): Flow<StatusOutboxEntry?>

    suspend fun updateOutboxStatus(id: String, status: StatusOutboxStatus)

    suspend fun updateOutboxUploadProgress(id: String, progress: Float?)

    /** The file is uploaded; [content] carries its public url and nothing is left to upload. */
    suspend fun markOutboxMediaUploaded(id: String, content: StatusContent)

    /** Posts the entry; the result is the status as the server stored it, owned by the signed-in user. */
    suspend fun createStatusOnServer(entry: StatusOutboxEntry): Result<StatusItem>

    /** Stores the posted status and completes the entry together. */
    suspend fun completeOutboxEntry(id: String, created: StatusItem)

    /** @return false when there is no FAILED entry with this id. */
    suspend fun retryFailedOutboxEntry(id: String): Boolean

    /** @return false when there is no FAILED entry with this id. */
    suspend fun discardFailedOutboxEntry(id: String): Boolean
}
