package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.status.domain.api.models.CreateStatusResult
import com.techullurgy.howzapp.feature.status.domain.api.models.LocalStatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusDraft
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultCreateStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultDiscardFailedStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultMarkStatusAsViewedUseCase
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultRefreshStatusViewersUseCase
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultRetryFailedStatusUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class UseCasesTest {

    private val now = Instant.fromEpochMilliseconds(5_000_000)
    private val clock = object : Clock { override fun now() = now }

    // --- Create ---

    private fun create(repo: FakeStatusRepository): DefaultCreateStatusUseCase {
        var n = 0
        return DefaultCreateStatusUseCase(repo, clock) { "id_${++n}" }
    }

    @Test
    fun `when creating a text status then it is queued as pending without a file`() = runTest {
        val repo = FakeStatusRepository()

        val result = create(repo)(StatusDraft.Text("  Hello  ", backgroundColor = 0xFF123456))

        assertEquals(CreateStatusResult.Queued("id_1"), result)
        val entry = repo.outbox.value!!
        assertEquals(StatusContent.Text("Hello", 0xFF123456), entry.content)
        assertEquals(StatusOutboxStatus.PENDING, entry.status)
        assertNull(entry.localMediaIdentifier)
        assertEquals(now, entry.createdAt)
    }

    @Test
    fun `when creating an image status then its media points at the local file until uploaded`() = runTest {
        val repo = FakeStatusRepository()

        create(repo)(
            StatusDraft.Image(LocalStatusMedia("content://img/1", "image/png", 2_048, 640, 480), caption = " Sunset ")
        )

        val entry = repo.outbox.value!!
        assertEquals("content://img/1", entry.localMediaIdentifier)
        val content = assertIs<StatusContent.Image>(entry.content)
        assertEquals("content://img/1", content.media.url)
        assertEquals("Sunset", content.caption)
        assertEquals(640, content.media.width)
    }

    @Test
    fun `when creating a video status then its duration is kept`() = runTest {
        val repo = FakeStatusRepository()

        create(repo)(StatusDraft.Video(LocalStatusMedia("file://v", "video/mp4", 9_999), durationSeconds = 18))

        val content = assertIs<StatusContent.Video>(repo.outbox.value!!.content)
        assertEquals(18, content.durationSeconds)
        assertNull(content.caption)
    }

    @Test
    fun `when creating an audio status then its recording is queued for upload`() = runTest {
        val repo = FakeStatusRepository()

        create(repo)(StatusDraft.Audio(LocalStatusMedia("/cache/a.m4a", "audio/mp4", 4_096), durationSeconds = 12))

        val entry = repo.outbox.value!!
        val content = assertIs<StatusContent.Audio>(entry.content)
        assertEquals(12, content.durationSeconds)
        assertEquals("/cache/a.m4a", content.media.url)
        assertEquals("/cache/a.m4a", entry.localMediaIdentifier)
    }

    @Test
    fun `when a status is still in progress then another one is not queued`() = runTest {
        val repo = FakeStatusRepository()
        val useCase = create(repo)

        val first = useCase(StatusDraft.Text("one", 1))
        val second = useCase(StatusDraft.Text("two", 2))

        assertIs<CreateStatusResult.Queued>(first)
        assertEquals(CreateStatusResult.AlreadyInProgress, second)
        assertEquals("one", (repo.outbox.value!!.content as StatusContent.Text).text)
    }

    @Test
    fun `when the previous status failed then a new one is still blocked until it is discarded`() = runTest {
        val repo = FakeStatusRepository()
        val useCase = create(repo)
        useCase(StatusDraft.Text("one", 1))
        repo.updateOutboxStatus("id_1", StatusOutboxStatus.FAILED)

        assertEquals(CreateStatusResult.AlreadyInProgress, useCase(StatusDraft.Text("two", 2)))

        assertTrue(DefaultDiscardFailedStatusUseCase(repo)("id_1"))
        assertIs<CreateStatusResult.Queued>(useCase(StatusDraft.Text("two", 2)))
    }

    @Test
    fun `when the draft is invalid then it is rejected`() = runTest {
        val useCase = create(FakeStatusRepository())

        assertFailsWith<IllegalArgumentException> { useCase(StatusDraft.Text("   ", 1)) }
        assertFailsWith<IllegalArgumentException> { useCase(StatusDraft.Text("x".repeat(701), 1)) }
        assertFailsWith<IllegalArgumentException> {
            useCase(StatusDraft.Video(LocalStatusMedia("f", "video/mp4", 1), durationSeconds = 31))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase(StatusDraft.Video(LocalStatusMedia("f", "video/mp4", 1), durationSeconds = 0))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase(StatusDraft.Audio(LocalStatusMedia("f", "audio/mp4", 1), durationSeconds = 31))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase(StatusDraft.Audio(LocalStatusMedia("f", "audio/mp4", 1), durationSeconds = 0))
        }
    }

    @Test
    fun `when retrying a failed status then it goes back to pending`() = runTest {
        val repo = FakeStatusRepository()
        repo.outbox.value = outboxEntry("o1", StatusOutboxStatus.FAILED)
        val retry = DefaultRetryFailedStatusUseCase(repo)

        assertFalse(retry("other"))
        assertTrue(retry("o1"))
        assertEquals(StatusOutboxStatus.PENDING, repo.outbox.value!!.status)
        assertFalse(retry("o1"))
    }

    // --- Mark as viewed ---

    private fun markViewed(repo: FakeStatusRepository) = DefaultMarkStatusAsViewedUseCase(repo, clock)

    @Test
    fun `when someone else's status is watched then it is marked seen and a receipt is queued once`() = runTest {
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("s1", "alice", createdAt = now - 1.hours))
        }
        val useCase = markViewed(repo)

        useCase("s1")
        useCase("s1")

        assertTrue(repo.statuses.value.single().seenByMe)
        val receipt = repo.receipts.value.single()
        assertEquals("s1", receipt.statusId)
        assertEquals("alice", receipt.ownerId)
        assertEquals(now, receipt.viewedAt)
    }

    @Test
    fun `when an own status is watched then nothing is reported`() = runTest {
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("mine", "me", createdAt = now - 1.hours, seen = true))
        }

        markViewed(repo)("mine")

        assertTrue(repo.receipts.value.isEmpty())
    }

    @Test
    fun `when the status is unknown or expired then nothing happens`() = runTest {
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("old", "alice", createdAt = now - 25.hours))
        }
        val useCase = markViewed(repo)

        useCase("old")
        useCase("missing")

        assertTrue(repo.receipts.value.isEmpty())
        assertFalse(repo.statuses.value.single().seenByMe)
    }

    // --- Viewers ---

    @Test
    fun `when refreshing viewers then the fetched ones are stored`() = runTest {
        val repo = FakeStatusRepository().apply {
            fetchViewersResult = Result.success(listOf(StatusViewer("bob", now)))
        }

        val users = FakeUserLookup()
        val result = DefaultRefreshStatusViewersUseCase(repo, users)("s1")

        assertTrue(result.isSuccess)
        assertEquals(listOf(listOf(UserId("bob"))), users.requested)
        assertEquals(listOf(StatusViewer("bob", now)), repo.viewers.value["s1"])
    }

    @Test
    fun `when fetching viewers fails then nothing is stored and the failure is returned`() = runTest {
        val repo = FakeStatusRepository().apply { fetchViewersResult = Result.failure(RuntimeException("offline")) }

        val result = DefaultRefreshStatusViewersUseCase(repo, FakeUserLookup())("s1")

        assertTrue(result.isFailure)
        assertTrue(repo.viewers.value.isEmpty())
    }
}
