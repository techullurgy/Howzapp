@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.data.repos

import com.techullurgy.howzapp.feature.status.data.mappers.toDomain
import com.techullurgy.howzapp.feature.status.data.mappers.toDto
import com.techullurgy.howzapp.feature.status.data.mappers.toStatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Singleton
import kotlin.time.Instant

@Singleton(binds = [StatusRepository::class])
internal class StatusRepositoryImpl(
    private val localRepository: StatusLocalRepository,
    private val statusApi: StatusApi,
) : StatusRepository {

    override fun observeStatuses(): Flow<List<StatusItem>> = localRepository.observeStatuses()

    override suspend fun saveNewStatuses(statuses: List<StatusItem>) = localRepository.saveNewStatuses(statuses)

    override suspend fun findStatus(statusId: String): StatusItem? = localRepository.findStatus(statusId)

    override suspend fun markStatusSeen(statusId: String) = localRepository.markStatusSeen(statusId)

    override suspend fun obtainLatestStatusCreatedAt(): Instant? = localRepository.findLatestStatusCreatedAt()

    override fun observeEarliestExpiry(): Flow<Instant?> = localRepository.observeEarliestExpiry()

    override suspend fun deleteExpiredStatuses(now: Instant): Int = localRepository.deleteExpiredStatuses(now)

    override suspend fun fetchStatusFeed(since: Instant?): Result<List<StatusItem>> =
        statusApi.getStatusFeed(since?.toEpochMilliseconds() ?: 0L)
            .map { statuses -> statuses.map { it.toStatusItem() } }

    override fun observeViewers(statusId: String): Flow<List<StatusViewer>> = localRepository.observeViewers(statusId)

    override suspend fun saveViewers(statusId: String, viewers: List<StatusViewer>) =
        localRepository.saveViewers(statusId, viewers)

    override suspend fun fetchViewers(statusId: String): Result<List<StatusViewer>> =
        statusApi.getViewers(statusId).map { viewers -> viewers.map { it.toDomain() } }

    override suspend fun queueViewReceipt(receipt: StatusViewReceipt): Boolean =
        localRepository.queueViewReceipt(receipt)

    override fun observeUnsentViewReceipts(): Flow<List<StatusViewReceipt>> =
        localRepository.observeUnsentViewReceipts()

    override suspend fun sendViewReceipt(receipt: StatusViewReceipt): Result<Unit> =
        statusApi.sendViewReceipt(receipt)

    override suspend fun markViewReceiptSent(statusId: String) = localRepository.markViewReceiptSent(statusId)

    override suspend fun enqueueOutboxEntryIfIdle(entry: StatusOutboxEntry): Boolean =
        localRepository.enqueueOutboxEntryIfIdle(entry)

    override fun observeIncompleteOutboxEntry(): Flow<StatusOutboxEntry?> = localRepository.observeOutboxEntry()

    override suspend fun updateOutboxStatus(id: String, status: StatusOutboxStatus) =
        localRepository.updateOutboxStatus(id, status)

    override suspend fun updateOutboxUploadProgress(id: String, progress: Float?) =
        localRepository.updateOutboxUploadProgress(id, progress)

    override suspend fun markOutboxMediaUploaded(id: String, content: StatusContent) =
        localRepository.markOutboxMediaUploaded(id, content)

    /** The posted status is the signed-in user's own, so it counts as seen. */
    override suspend fun createStatusOnServer(entry: StatusOutboxEntry): Result<StatusItem> =
        statusApi.createStatus(entry.id, entry.content.toDto(mediaId = entry.id))
            .map { it.toStatusItem(seenByMe = true) }

    override suspend fun completeOutboxEntry(id: String, created: StatusItem) =
        localRepository.completeOutboxEntry(id, created)

    override suspend fun retryFailedOutboxEntry(id: String): Boolean = localRepository.retryFailedOutboxEntry(id)

    override suspend fun discardFailedOutboxEntry(id: String): Boolean = localRepository.discardFailedOutboxEntry(id)
}
