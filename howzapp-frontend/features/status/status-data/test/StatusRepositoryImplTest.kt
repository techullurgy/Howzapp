package com.techullurgy.howzapp.feature.status.data

import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.feature.status.data.repos.StatusApi
import com.techullurgy.howzapp.feature.status.data.repos.StatusLocalRepository
import com.techullurgy.howzapp.feature.status.data.repos.StatusRepositoryImpl
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatusRepositoryImplTest {

    private val dto = StatusDto(
        statusId = "server_1",
        userId = "me",
        content = StatusContentDto.TextStatusDto("Hi", 1),
        createdAt = 2_000,
        expiresAt = 2_000 + 86_400_000
    )

    @Test
    fun `when fetching the feed then the since time goes as epoch millis and statuses map to domain`() = runTest {
        val api = mock<StatusApi> {
            everySuspend { getStatusFeed(5_000) } returns Result.success(listOf(dto))
            everySuspend { getStatusFeed(0) } returns Result.success(emptyList())
        }
        val repo = StatusRepositoryImpl(mock(), api)

        val fetched = repo.fetchStatusFeed(Instant.fromEpochMilliseconds(5_000)).getOrThrow()
        val all = repo.fetchStatusFeed(null).getOrThrow()

        assertEquals(listOf("server_1"), fetched.map { it.id })
        assertEquals(Instant.fromEpochMilliseconds(2_000), fetched.single().createdAt)
        assertTrue(all.isEmpty())
    }

    @Test
    fun `when creating a status then the entry id is the batch id and the result counts as seen`() = runTest {
        val api = mock<StatusApi> {
            everySuspend { createStatus("o1", StatusContentDto.TextStatusDto("Hi", 1)) } returns Result.success(dto)
        }
        val repo = StatusRepositoryImpl(mock(), api)
        val entry = StatusOutboxEntry(
            "o1", StatusContent.Text("Hi", 1), null, StatusOutboxStatus.PENDING, null,
            Instant.fromEpochMilliseconds(1), Instant.fromEpochMilliseconds(1)
        )

        val created = repo.createStatusOnServer(entry).getOrThrow()

        assertEquals("server_1", created.id)
        assertTrue(created.seenByMe)
    }

    @Test
    fun `when the server fails to create a status then the failure is returned`() = runTest {
        val api = mock<StatusApi> {
            everySuspend { createStatus(any(), any()) } returns Result.failure(RuntimeException("503"))
        }
        val entry = StatusOutboxEntry(
            "o1", StatusContent.Text("Hi", 1), null, StatusOutboxStatus.PENDING, null,
            Instant.fromEpochMilliseconds(1), Instant.fromEpochMilliseconds(1)
        )

        assertTrue(StatusRepositoryImpl(mock(), api).createStatusOnServer(entry).isFailure)
    }

    @Test
    fun `when fetching viewers then they map to domain viewers`() = runTest {
        val api = mock<StatusApi> {
            everySuspend { getViewers("s1") } returns Result.success(listOf(StatusViewerDto("bob", 9_000)))
        }

        val viewers = StatusRepositoryImpl(mock(), api).fetchViewers("s1").getOrThrow()

        assertEquals(listOf(StatusViewer("bob", Instant.fromEpochMilliseconds(9_000))), viewers)
    }

    @Test
    fun `when posting an outbox entry is rejected as busy then nothing reaches the server`() = runTest {
        val local = mock<StatusLocalRepository> { everySuspend { enqueueOutboxEntryIfIdle(any()) } returns false }
        val api = mock<StatusApi>()
        val entry = StatusOutboxEntry(
            "o1", StatusContent.Text("Hi", 1), null, StatusOutboxStatus.PENDING, null,
            Instant.fromEpochMilliseconds(1), Instant.fromEpochMilliseconds(1)
        )

        val queued = StatusRepositoryImpl(local, api).enqueueOutboxEntryIfIdle(entry)

        assertEquals(false, queued)
        verifySuspend(VerifyMode.not) { api.createStatus(any(), any()) }
    }
}
