@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.data.repos.impl

import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.status.data.mappers.toDomain
import com.techullurgy.howzapp.feature.status.data.mappers.toEntity
import com.techullurgy.howzapp.feature.status.data.mappers.toStatusItem
import com.techullurgy.howzapp.feature.status.data.mappers.toStored
import com.techullurgy.howzapp.feature.status.data.repos.StatusLocalRepository
import com.techullurgy.howzapp.feature.status.db.dao.StatusDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusOutboxDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewReceiptDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewerDao
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock
import kotlin.time.Instant

@Singleton(binds = [StatusLocalRepository::class])
internal class StatusLocalRepositoryImpl(
    @Provided private val statusDao: StatusDao,
    @Provided private val viewerDao: StatusViewerDao,
    @Provided private val receiptDao: StatusViewReceiptDao,
    @Provided private val outboxDao: StatusOutboxDao,
    @Provided private val database: Database,
    private val clock: Clock = Clock.System,
) : StatusLocalRepository {

    override fun observeStatuses(): Flow<List<StatusItem>> =
        statusDao.observeAll().map { rows -> rows.map { it.toStatusItem() } }.distinctUntilChanged()

    override suspend fun saveNewStatuses(statuses: List<StatusItem>) {
        if (statuses.isEmpty()) return
        database.withWriteTransaction {
            val known = statuses.map { it.id }
                .chunked(ID_CHUNK)
                .flatMap { statusDao.findExistingIds(it) }
                .toSet()
            statusDao.upsertAll(statuses.filter { it.id !in known }.map { it.toEntity() })
        }
    }

    override suspend fun findStatus(statusId: String): StatusItem? = statusDao.find(statusId)?.toStatusItem()

    override suspend fun markStatusSeen(statusId: String) = statusDao.markSeen(statusId)

    override suspend fun findLatestStatusCreatedAt(): Instant? = statusDao.findLatestCreatedAt()

    override fun observeEarliestExpiry(): Flow<Instant?> = statusDao.observeEarliestExpiry()

    override suspend fun deleteExpiredStatuses(now: Instant): Int = statusDao.deleteExpired(now)

    override fun observeViewers(statusId: String): Flow<List<StatusViewer>> =
        viewerDao.observeViewers(statusId).map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun saveViewers(statusId: String, viewers: List<StatusViewer>) {
        if (viewers.isEmpty()) return
        database.withWriteTransaction {
            if (statusDao.find(statusId) != null) {
                viewerDao.upsertAll(viewers.map { it.toEntity(statusId) })
            }
        }
    }

    override suspend fun queueViewReceipt(receipt: StatusViewReceipt): Boolean =
        receiptDao.insertIfAbsent(receipt.toEntity()) != NOT_INSERTED

    override fun observeUnsentViewReceipts(): Flow<List<StatusViewReceipt>> =
        receiptDao.observeUnsent().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun markViewReceiptSent(statusId: String) = receiptDao.markSent(statusId)

    override suspend fun enqueueOutboxEntryIfIdle(entry: StatusOutboxEntry): Boolean =
        database.withWriteTransaction {
            if (outboxDao.countIncomplete() > 0) {
                false
            } else {
                outboxDao.upsert(entry.toEntity())
                true
            }
        }

    override fun observeOutboxEntry(): Flow<StatusOutboxEntry?> =
        outboxDao.observeIncomplete().map { it?.toDomain() }

    override suspend fun updateOutboxStatus(id: String, status: StatusOutboxStatus) =
        outboxDao.updateStatus(id, status.toStored(), clock.now())

    override suspend fun updateOutboxUploadProgress(id: String, progress: Float?) =
        outboxDao.updateUploadProgress(id, progress)

    override suspend fun markOutboxMediaUploaded(id: String, content: StatusContent) =
        outboxDao.updateUploaded(id, content.toStored(), clock.now())

    override suspend fun completeOutboxEntry(id: String, created: StatusItem) {
        database.withWriteTransaction {
            statusDao.upsertAll(listOf(created.toEntity()))
            outboxDao.delete(id)
        }
    }

    override suspend fun retryFailedOutboxEntry(id: String): Boolean =
        outboxDao.resetFailedToPending(id, clock.now()) > 0

    override suspend fun discardFailedOutboxEntry(id: String): Boolean = outboxDao.deleteFailed(id) > 0

    private companion object {
        const val ID_CHUNK = 500
        const val NOT_INSERTED = -1L
    }
}
