package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.sync.StatusSyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** A clock that follows the test scheduler's virtual time. */
internal class VirtualClock(
    private val scheduler: TestCoroutineScheduler,
    private val start: Instant = Instant.fromEpochMilliseconds(1_000_000),
) : Clock {
    override fun now(): Instant = start + scheduler.currentTime.milliseconds
}

internal fun media(url: String = "https://cdn/m.jpg") = StatusMedia(url, null, "image/jpeg", 100, 10, 10)

internal fun statusItem(
    id: String,
    userId: String = "u1",
    createdAt: Instant,
    seen: Boolean = false,
    content: StatusContent = StatusContent.Text("Hi", 0xFF112233),
) = StatusItem(
    id = id,
    userId = userId,
    content = content,
    createdAt = createdAt,
    expiresAt = createdAt + StatusRules.Lifetime,
    seenByMe = seen
)

internal fun outboxEntry(
    id: String = "o1",
    status: StatusOutboxStatus = StatusOutboxStatus.PENDING,
    content: StatusContent = StatusContent.Text("Hi", 0xFF112233),
    localMediaIdentifier: String? = null,
    createdAt: Instant = Instant.fromEpochMilliseconds(1_000_000),
) = StatusOutboxEntry(id, content, localMediaIdentifier, status, null, createdAt, createdAt)

/** An in-memory [StatusRepository] that records the writes the domain makes. */
internal class FakeStatusRepository : StatusRepository {
    val statuses = MutableStateFlow<List<StatusItem>>(emptyList())
    val viewers = MutableStateFlow<Map<String, List<StatusViewer>>>(emptyMap())
    val receipts = MutableStateFlow<List<StatusViewReceipt>>(emptyList())
    val sentReceiptIds = mutableListOf<String>()
    val outbox = MutableStateFlow<StatusOutboxEntry?>(null)

    var feedResult: Result<List<StatusItem>> = Result.success(emptyList())
    var lastFeedSince: Instant? = null
    var fetchViewersResult: Result<List<StatusViewer>> = Result.success(emptyList())
    var sendReceiptResult: Result<Unit> = Result.success(Unit)
    var createResult: (StatusOutboxEntry) -> Result<StatusItem> = { Result.failure(IllegalStateException("no server")) }

    val createdOnServer = mutableListOf<StatusOutboxEntry>()
    val sentReceipts = mutableListOf<StatusViewReceipt>()
    val statusUpdates = mutableListOf<Pair<String, StatusOutboxStatus>>()
    val progressUpdates = mutableListOf<Float?>()
    var deletedExpiredAt = mutableListOf<Instant>()

    override fun observeStatuses(): Flow<List<StatusItem>> = statuses

    override suspend fun saveNewStatuses(statuses: List<StatusItem>) {
        this.statuses.update { current ->
            current + statuses.filter { new -> current.none { it.id == new.id } }
        }
    }

    override suspend fun findStatus(statusId: String): StatusItem? = statuses.value.firstOrNull { it.id == statusId }

    override suspend fun markStatusSeen(statusId: String) {
        statuses.update { list -> list.map { if (it.id == statusId) it.copy(seenByMe = true) else it } }
    }

    override suspend fun obtainLatestStatusCreatedAt(): Instant? = statuses.value.maxOfOrNull { it.createdAt }

    override fun observeEarliestExpiry(): Flow<Instant?> = statuses.map { list -> list.minOfOrNull { it.expiresAt } }

    override suspend fun deleteExpiredStatuses(now: Instant): Int {
        deletedExpiredAt += now
        val before = statuses.value.size
        statuses.update { list -> list.filter { it.expiresAt > now } }
        return before - statuses.value.size
    }

    override suspend fun fetchStatusFeed(since: Instant?): Result<List<StatusItem>> {
        lastFeedSince = since
        return feedResult
    }

    override fun observeViewers(statusId: String): Flow<List<StatusViewer>> =
        viewers.map { it[statusId].orEmpty() }

    override suspend fun saveViewers(statusId: String, viewers: List<StatusViewer>) {
        this.viewers.update { it + (statusId to (it[statusId].orEmpty() + viewers)) }
    }

    override suspend fun fetchViewers(statusId: String): Result<List<StatusViewer>> = fetchViewersResult

    override suspend fun queueViewReceipt(receipt: StatusViewReceipt): Boolean {
        if (receipts.value.any { it.statusId == receipt.statusId } || receipt.statusId in sentReceiptIds) return false
        receipts.update { it + receipt }
        return true
    }

    override fun observeUnsentViewReceipts(): Flow<List<StatusViewReceipt>> = receipts

    override suspend fun sendViewReceipt(receipt: StatusViewReceipt): Result<Unit> {
        sentReceipts += receipt
        return sendReceiptResult
    }

    override suspend fun markViewReceiptSent(statusId: String) {
        sentReceiptIds += statusId
        receipts.update { list -> list.filterNot { it.statusId == statusId } }
    }

    override suspend fun enqueueOutboxEntryIfIdle(entry: StatusOutboxEntry): Boolean {
        if (outbox.value != null) return false
        outbox.value = entry
        return true
    }

    override fun observeIncompleteOutboxEntry(): Flow<StatusOutboxEntry?> = outbox

    override suspend fun updateOutboxStatus(id: String, status: StatusOutboxStatus) {
        statusUpdates += id to status
        outbox.update { it?.copy(status = status) }
    }

    override suspend fun updateOutboxUploadProgress(id: String, progress: Float?) {
        progressUpdates += progress
        outbox.update { it?.copy(uploadProgress = progress) }
    }

    override suspend fun markOutboxMediaUploaded(id: String, content: StatusContent) {
        outbox.update { it?.copy(content = content, localMediaIdentifier = null, uploadProgress = null) }
    }

    override suspend fun createStatusOnServer(entry: StatusOutboxEntry): Result<StatusItem> {
        createdOnServer += entry
        return createResult(entry)
    }

    override suspend fun completeOutboxEntry(id: String, created: StatusItem) {
        statuses.update { it + created }
        outbox.value = null
    }

    override suspend fun retryFailedOutboxEntry(id: String): Boolean {
        val current = outbox.value ?: return false
        if (current.id != id || current.status != StatusOutboxStatus.FAILED) return false
        outbox.value = current.copy(status = StatusOutboxStatus.PENDING)
        return true
    }

    override suspend fun discardFailedOutboxEntry(id: String): Boolean {
        val current = outbox.value ?: return false
        if (current.id != id || current.status != StatusOutboxStatus.FAILED) return false
        outbox.value = null
        return true
    }
}

internal class FakeStatusSyncManager(
    initial: AppConnectionState = AppConnectionState.Connected,
) : StatusSyncManager {
    override val connectionState: StateFlow<AppConnectionState>
        field = MutableStateFlow(initial)

    override val events: Flow<StatusEvent.Incoming>
        field = MutableSharedFlow<StatusEvent.Incoming>(extraBufferCapacity = 16)

    fun setConnection(state: AppConnectionState) { connectionState.value = state }

    fun emit(event: StatusEvent.Incoming) { events.tryEmit(event) }
}

/** A [ResolveUsersUseCase] that stores everyone except [unreachable] and records every request. */
internal class FakeUserLookup(private val unreachable: Set<String> = emptySet()) : ResolveUsersUseCase {
    val requested = mutableListOf<List<UserId>>()

    override suspend fun invoke(userIds: List<UserId>): List<User> {
        requested += userIds
        return userIds.filterNot { it.id in unreachable }.map {
            User(it, profileUrl = null, userExistType = UserExistType.OTHER, contact = "+1555${it.id}", name = it.id, onlineStatus = UserOnlineStatus.None)
        }
    }
}
