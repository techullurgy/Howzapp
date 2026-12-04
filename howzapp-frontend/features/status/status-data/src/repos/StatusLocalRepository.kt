package com.techullurgy.howzapp.feature.status.data.repos

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** The status feature's local database, in domain terms. */
internal interface StatusLocalRepository {
    fun observeStatuses(): Flow<List<StatusItem>>
    suspend fun saveNewStatuses(statuses: List<StatusItem>)
    suspend fun findStatus(statusId: String): StatusItem?
    suspend fun markStatusSeen(statusId: String)
    suspend fun findLatestStatusCreatedAt(): Instant?
    fun observeEarliestExpiry(): Flow<Instant?>
    suspend fun deleteExpiredStatuses(now: Instant): Int

    fun observeViewers(statusId: String): Flow<List<StatusViewer>>

    /** Viewers of a status this device does not have are dropped. */
    suspend fun saveViewers(statusId: String, viewers: List<StatusViewer>)

    suspend fun queueViewReceipt(receipt: StatusViewReceipt): Boolean
    fun observeUnsentViewReceipts(): Flow<List<StatusViewReceipt>>
    suspend fun markViewReceiptSent(statusId: String)

    suspend fun enqueueOutboxEntryIfIdle(entry: StatusOutboxEntry): Boolean
    fun observeOutboxEntry(): Flow<StatusOutboxEntry?>
    suspend fun updateOutboxStatus(id: String, status: StatusOutboxStatus)
    suspend fun updateOutboxUploadProgress(id: String, progress: Float?)
    suspend fun markOutboxMediaUploaded(id: String, content: StatusContent)
    suspend fun completeOutboxEntry(id: String, created: StatusItem)
    suspend fun retryFailedOutboxEntry(id: String): Boolean
    suspend fun discardFailedOutboxEntry(id: String): Boolean
}
