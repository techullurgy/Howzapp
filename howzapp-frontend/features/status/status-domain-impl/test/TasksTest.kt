package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.tasks.StatusMediaUploadTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.ExpiredStatusCleanupTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusFeedSyncTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusOutboxProcessTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusViewedEventHandlerTask
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class TasksTest {

    private fun owner(id: String?) = object : ObtainOwnerUserUseCase {
        override suspend fun invoke(): User? = id?.let {
            User(UserId(it), null, UserExistType.OWNER, "+91", "Me", UserOnlineStatus.None)
        }
    }

    // --- Feed sync ---

    @Test
    fun `when syncing then new statuses are stored and own ones count as seen`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            feedResult = Result.success(
                listOf(
                    statusItem("m1", "me", createdAt = now - 1.hours),
                    statusItem("a1", "alice", createdAt = now - 2.hours),
                )
            )
        }

        val users = FakeUserLookup()
        val result = StatusFeedSyncTask(repo, owner("me"), users, clock)()

        assertTrue(result.isSuccess)
        assertEquals(mapOf("m1" to true, "a1" to false), repo.statuses.value.associate { it.id to it.seenByMe })
        assertEquals(listOf(listOf(UserId("me"), UserId("alice"))), users.requested)
    }

    @Test
    fun `when syncing then only statuses after the newest stored one are requested`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("a1", "alice", createdAt = now - 5.hours),
                statusItem("a2", "alice", createdAt = now - 3.hours),
            )
        }

        StatusFeedSyncTask(repo, owner("me"), FakeUserLookup(), clock)()
        assertEquals(now - 3.hours, repo.lastFeedSince)

        val empty = FakeStatusRepository()
        StatusFeedSyncTask(empty, owner("me"), FakeUserLookup(), clock)()
        assertNull(empty.lastFeedSince)
    }

    @Test
    fun `when the server returns a status that expired already then it is not stored`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            feedResult = Result.success(listOf(statusItem("old", "alice", createdAt = clock.now() - 30.hours)))
        }

        StatusFeedSyncTask(repo, owner("me"), FakeUserLookup(), clock)()

        assertTrue(repo.statuses.value.isEmpty())
    }

    @Test
    fun `when the sync fails then nothing changes and the failure is reported`() = runTest {
        val repo = FakeStatusRepository().apply { feedResult = Result.failure(RuntimeException("offline")) }

        val result = StatusFeedSyncTask(repo, owner("me"), FakeUserLookup(), VirtualClock(testScheduler))()

        assertTrue(result.isFailure)
        assertTrue(repo.statuses.value.isEmpty())
    }

    @Test
    fun `when the owner is not stored yet then statuses are all stored as unseen`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            feedResult = Result.success(listOf(statusItem("m1", "me", createdAt = clock.now() - 1.hours)))
        }

        StatusFeedSyncTask(repo, owner(null), FakeUserLookup(), clock)()

        assertFalse(repo.statuses.value.single().seenByMe)
    }

    // --- Cleanup ---

    @Test
    fun `when cleaning up then expired statuses are deleted and fresh ones stay`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("old", "alice", createdAt = now - 25.hours),
                statusItem("fresh", "alice", createdAt = now - 1.hours),
            )
        }

        val deleted = ExpiredStatusCleanupTask(repo, clock)()

        assertEquals(1, deleted)
        assertEquals(listOf("fresh"), repo.statuses.value.map { it.id })
    }

    // --- Viewed event ---

    @Test
    fun `when somebody watched a status then they become one of its viewers`() = runTest {
        val repo = FakeStatusRepository()
        val at = VirtualClock(testScheduler).now()

        val users = FakeUserLookup()
        StatusViewedEventHandlerTask(repo, users)("s1", "bob", at)

        assertEquals(listOf(listOf(UserId("bob"))), users.requested)
        assertEquals("bob", repo.viewers.value["s1"]!!.single().userId)
        assertEquals(at, repo.viewers.value["s1"]!!.single().viewedAt)
    }

    // --- Posting ---

    private class FakeUploader(
        private val failTimes: Int = 0,
        private val url: String = "https://cdn/up.jpg",
    ) : StatusMediaUploadTask {
        var calls = 0
        override suspend fun invoke(uploadId: String, identifier: String, onProgress: suspend (Float) -> Unit): String {
            calls++
            if (calls <= failTimes) throw RuntimeException("upload failed")
            onProgress(0.5f)
            onProgress(1f)
            return url
        }
    }

    private fun FakeStatusRepository.respondWithCreated(userId: String = "me") {
        createResult = { entry ->
            Result.success(statusItem("server_${entry.id}", userId, createdAt = Instant0, seen = true, content = entry.content))
        }
    }

    @Test
    fun `when posting a text status then it is created and completed without an upload`() = runTest {
        val repo = FakeStatusRepository().apply { respondWithCreated() }
        val entry = outboxEntry("o1")
        repo.outbox.value = entry
        val uploader = FakeUploader()

        val posted = StatusOutboxProcessTask(repo, uploader)(entry)

        assertTrue(posted)
        assertEquals(0, uploader.calls)
        assertNull(repo.outbox.value)
        assertEquals("server_o1", repo.statuses.value.single().id)
    }

    @Test
    fun `when posting an image then it is uploaded first and created with the public url`() = runTest {
        val repo = FakeStatusRepository().apply { respondWithCreated() }
        val entry = outboxEntry(
            "o1",
            content = StatusContent.Image(media("content://local"), caption = "Hi"),
            localMediaIdentifier = "content://local"
        )
        repo.outbox.value = entry

        val posted = StatusOutboxProcessTask(repo, FakeUploader(url = "https://cdn/final.jpg"))(entry)

        assertTrue(posted)
        assertEquals(listOf<Float?>(0.5f, 1f), repo.progressUpdates)
        val sent = repo.createdOnServer.single()
        assertEquals("https://cdn/final.jpg", (sent.content as StatusContent.Image).media.url)
        assertNull(sent.localMediaIdentifier)
    }

    @Test
    fun `when an attempt fails then it is retried with a growing delay`() = runTest {
        val repo = FakeStatusRepository()
        var attempts = 0
        repo.createResult = { entry ->
            attempts++
            if (attempts < 3) Result.failure(RuntimeException("503"))
            else Result.success(statusItem("s", "me", createdAt = Instant0, seen = true, content = entry.content))
        }
        val entry = outboxEntry("o1")
        repo.outbox.value = entry

        val posted = StatusOutboxProcessTask(repo, FakeUploader())(entry)

        assertTrue(posted)
        assertEquals(3, attempts)
        assertEquals(1_000L + 2_000L, currentTime) // waited 1s then 2s
    }

    @Test
    fun `when an upload was done and the creation then fails then the retry does not upload again`() = runTest {
        val repo = FakeStatusRepository()
        var attempts = 0
        repo.createResult = { entry ->
            attempts++
            if (attempts == 1) Result.failure(RuntimeException("503"))
            else Result.success(statusItem("s", "me", createdAt = Instant0, seen = true, content = entry.content))
        }
        val entry = outboxEntry(
            "o1",
            content = StatusContent.Image(media("content://local"), null),
            localMediaIdentifier = "content://local"
        )
        repo.outbox.value = entry
        val uploader = FakeUploader()

        assertTrue(StatusOutboxProcessTask(repo, uploader)(entry))

        assertEquals(1, uploader.calls)
        assertEquals(2, attempts)
    }

    @Test
    fun `when every attempt fails then the entry is marked failed`() = runTest {
        val repo = FakeStatusRepository()
        val entry = outboxEntry("o1")
        repo.outbox.value = entry

        val posted = StatusOutboxProcessTask(repo, FakeUploader(), maxRetries = 2)(entry)

        assertFalse(posted)
        assertEquals(3, repo.createdOnServer.size)
        assertEquals(listOf("o1" to StatusOutboxStatus.FAILED), repo.statusUpdates)
        assertEquals(StatusOutboxStatus.FAILED, repo.outbox.value!!.status)
    }

    @Test
    fun `when the upload keeps failing then nothing is created`() = runTest {
        val repo = FakeStatusRepository()
        val entry = outboxEntry(
            "o1",
            content = StatusContent.Image(media("content://local"), null),
            localMediaIdentifier = "content://local"
        )
        repo.outbox.value = entry

        val posted = StatusOutboxProcessTask(repo, FakeUploader(failTimes = 99), maxRetries = 1)(entry)

        assertFalse(posted)
        assertTrue(repo.createdOnServer.isEmpty())
        assertEquals(StatusOutboxStatus.FAILED, repo.outbox.value!!.status)
    }

    private companion object {
        val Instant0 = kotlin.time.Instant.fromEpochMilliseconds(1_000_000)
    }
}
