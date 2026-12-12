package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.tasks.StatusMediaUploadTask
import com.techullurgy.howzapp.feature.status.domain.impl.observers.DefaultStatusExpiryObserver
import com.techullurgy.howzapp.feature.status.domain.impl.observers.DefaultStatusOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.status.domain.impl.observers.DefaultStatusSyncTriggerObserver
import com.techullurgy.howzapp.feature.status.domain.impl.observers.DefaultStatusViewReceiptsUpstreamObserver
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ObserversTest {

    private fun TestScope.owner() = object : ObtainOwnerUserUseCase {
        override suspend fun invoke() = User(UserId("me"), null, UserExistType.OWNER, "+91", "Me", UserOnlineStatus.None)
    }

    // --- Expiry ---

    @Test
    fun `when a status reaches 24 hours then it is deleted at that moment`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("soon", "alice", createdAt = clock.now() - 23.hours - 50.minutes),
                statusItem("later", "bob", createdAt = clock.now() - 1.hours),
            )
        }
        DefaultStatusExpiryObserver(backgroundScope, repo, clock).observe()

        runCurrent()
        assertEquals(listOf("soon", "later"), repo.statuses.value.map { it.id })

        advanceTimeBy(9.minutes)
        runCurrent()
        assertEquals(2, repo.statuses.value.size)

        advanceTimeBy(1.minutes + 1.seconds)
        runCurrent()
        assertEquals(listOf("later"), repo.statuses.value.map { it.id })
    }

    @Test
    fun `when a status expired while the app was closed then it is deleted when observing starts`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("gone", "alice", createdAt = clock.now() - 30.hours))
        }

        DefaultStatusExpiryObserver(backgroundScope, repo, clock).observe()
        runCurrent()

        assertTrue(repo.statuses.value.isEmpty())
    }

    @Test
    fun `when the next status to expire changes then the observer waits for the new one`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("a", "alice", createdAt = clock.now() - 1.hours))
        }
        DefaultStatusExpiryObserver(backgroundScope, repo, clock).observe()
        runCurrent()

        // An older status arrives that expires sooner.
        repo.saveNewStatuses(listOf(statusItem("b", "bob", createdAt = clock.now() - 23.hours - 30.minutes)))
        runCurrent()
        advanceTimeBy(31.minutes)
        runCurrent()

        assertEquals(listOf("a"), repo.statuses.value.map { it.id })
    }

    // --- Sync trigger ---

    @Test
    fun `when the connection comes up then the feed is synced`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            feedResult = Result.success(listOf(statusItem("a1", "alice", createdAt = clock.now() - 1.hours)))
        }
        val sync = FakeStatusSyncManager(AppConnectionState.Disconnected)
        DefaultStatusSyncTriggerObserver(backgroundScope, repo, sync, owner(), FakeUserLookup(), clock).observe()
        runCurrent()
        assertTrue(repo.statuses.value.isEmpty())

        sync.setConnection(AppConnectionState.Connected)
        runCurrent()

        assertEquals(listOf("a1"), repo.statuses.value.map { it.id })
    }

    @Test
    fun `when the server says somebody posted then the feed is synced`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository()
        val sync = FakeStatusSyncManager(AppConnectionState.Disconnected)
        DefaultStatusSyncTriggerObserver(backgroundScope, repo, sync, owner(), FakeUserLookup(), clock).observe()
        runCurrent()
        repo.feedResult = Result.success(listOf(statusItem("b1", "bob", createdAt = clock.now() - 1.hours)))

        sync.emit(StatusEvent.Incoming.SyncTriggerEvent)
        runCurrent()

        assertEquals(listOf("b1"), repo.statuses.value.map { it.id })
    }

    @Test
    fun `when somebody watched an own status then they are added to its viewers and a failure does not stop events`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply { feedResult = Result.failure(RuntimeException("offline")) }
        val sync = FakeStatusSyncManager(AppConnectionState.Disconnected)
        DefaultStatusSyncTriggerObserver(backgroundScope, repo, sync, owner(), FakeUserLookup(), clock).observe()
        runCurrent()

        sync.emit(StatusEvent.Incoming.SyncTriggerEvent) // fails
        sync.emit(StatusEvent.Incoming.StatusViewedEvent("s1", "bob", clock.now()))
        runCurrent()

        assertEquals("bob", repo.viewers.value["s1"]!!.single().userId)
    }

    // --- View receipts ---

    private fun receipt(id: String, at: kotlin.time.Instant) = StatusViewReceipt(id, "alice", at)

    @Test
    fun `when connected then unsent receipts are sent once and marked sent`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            receipts.value = listOf(receipt("s1", clock.now()), receipt("s2", clock.now()))
        }
        DefaultStatusViewReceiptsUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), clock).observe()

        runCurrent()

        assertEquals(listOf("s1", "s2"), repo.sentReceipts.map { it.statusId })
        assertEquals(listOf("s1", "s2"), repo.sentReceiptIds)
        assertTrue(repo.receipts.value.isEmpty())
    }

    @Test
    fun `when not connected then receipts wait until the connection is up`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply { receipts.value = listOf(receipt("s1", clock.now())) }
        val sync = FakeStatusSyncManager(AppConnectionState.Disconnected)
        DefaultStatusViewReceiptsUpstreamObserver(backgroundScope, repo, sync, clock).observe()

        runCurrent()
        assertTrue(repo.sentReceipts.isEmpty())

        sync.setConnection(AppConnectionState.Connected)
        runCurrent()
        assertEquals(listOf("s1"), repo.sentReceipts.map { it.statusId })
    }

    @Test
    fun `when sending a receipt fails then it stays unsent`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            receipts.value = listOf(receipt("s1", clock.now()))
            sendReceiptResult = Result.failure(RuntimeException("503"))
        }
        DefaultStatusViewReceiptsUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), clock).observe()

        runCurrent()

        assertTrue(repo.sentReceiptIds.isEmpty())
        assertEquals(1, repo.receipts.value.size)
    }

    @Test
    fun `when a receipt is older than the status lifetime then it is dropped without sending`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply { receipts.value = listOf(receipt("s1", clock.now() - 25.hours)) }
        DefaultStatusViewReceiptsUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), clock).observe()

        runCurrent()

        assertTrue(repo.sentReceipts.isEmpty())
        assertEquals(listOf("s1"), repo.sentReceiptIds)
    }

    // --- Outbox ---

    private class CountingUploader : StatusMediaUploadTask {
        var calls = 0
        override suspend fun invoke(uploadId: String, identifier: String, onProgress: suspend (Float) -> Unit): String {
            calls++
            onProgress(0.3f)
            onProgress(0.9f)
            return "https://cdn/up.jpg"
        }
    }

    @Test
    fun `when a status is pending and connected then it is posted and leaves the outbox`() = runTest {
        val repo = FakeStatusRepository().apply {
            createResult = { Result.success(statusItem("s1", "me", createdAt = VirtualClock(testScheduler).now(), seen = true)) }
            outbox.value = outboxEntry("o1")
        }
        DefaultStatusOutboxUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), CountingUploader()).observe()

        runCurrent()

        assertNull(repo.outbox.value)
        assertEquals(listOf("s1"), repo.statuses.value.map { it.id })
    }

    @Test
    fun `when the upload reports progress then the entry is processed only once`() = runTest {
        val repo = FakeStatusRepository().apply {
            createResult = { entry ->
                Result.success(statusItem("s1", "me", createdAt = VirtualClock(testScheduler).now(), seen = true, content = entry.content))
            }
            outbox.value = outboxEntry(
                "o1",
                content = StatusContent.Image(media("content://local"), null),
                localMediaIdentifier = "content://local"
            )
        }
        val uploader = CountingUploader()
        DefaultStatusOutboxUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), uploader).observe()

        runCurrent()

        assertEquals(1, uploader.calls)
        assertEquals(1, repo.createdOnServer.size)
    }

    @Test
    fun `when not connected then the pending status waits`() = runTest {
        val repo = FakeStatusRepository().apply { outbox.value = outboxEntry("o1") }
        val sync = FakeStatusSyncManager(AppConnectionState.Disconnected)
        DefaultStatusOutboxUpstreamObserver(backgroundScope, repo, sync, CountingUploader()).observe()

        runCurrent()
        assertTrue(repo.createdOnServer.isEmpty())

        repo.createResult = { Result.success(statusItem("s1", "me", createdAt = VirtualClock(testScheduler).now(), seen = true)) }
        sync.setConnection(AppConnectionState.Connected)
        runCurrent()
        assertNull(repo.outbox.value)
    }

    @Test
    fun `when posting failed then it waits for a retry and is posted again after it`() = runTest {
        val repo = FakeStatusRepository().apply { outbox.value = outboxEntry("o1") } // server unreachable
        DefaultStatusOutboxUpstreamObserver(backgroundScope, repo, FakeStatusSyncManager(), CountingUploader()).observe()

        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(StatusOutboxStatus.FAILED, repo.outbox.value!!.status)
        val attempts = repo.createdOnServer.size

        advanceTimeBy(60.seconds)
        runCurrent()
        assertEquals(attempts, repo.createdOnServer.size) // a FAILED entry is not retried on its own

        repo.createResult = { Result.success(statusItem("s1", "me", createdAt = VirtualClock(testScheduler).now(), seen = true)) }
        repo.retryFailedOutboxEntry("o1")
        runCurrent()

        assertNull(repo.outbox.value)
        assertEquals(listOf("s1"), repo.statuses.value.map { it.id })
    }
}
