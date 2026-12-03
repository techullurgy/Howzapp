package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultObserveStatusFeedUseCase
import com.techullurgy.howzapp.feature.status.domain.impl.usecases.DefaultObserveUserStatusesUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class DefaultObserveStatusFeedUseCaseTest {

    @Test
    fun `when users have statuses then the most recently updated user comes first`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("a1", "alice", createdAt = now - 5.hours),
                statusItem("b1", "bob", createdAt = now - 2.hours),
                statusItem("a2", "alice", createdAt = now - 1.hours),
                statusItem("c1", "cara", createdAt = now - 3.hours),
            )
        }

        val feed = DefaultObserveStatusFeedUseCase(repo, clock)().first()

        assertEquals(listOf("alice", "bob", "cara"), feed.map { it.userId })
    }

    @Test
    fun `when a user has several statuses then they are in the order they were posted`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("late", "alice", createdAt = now - 1.hours),
                statusItem("early", "alice", createdAt = now - 4.hours),
                statusItem("mid", "alice", createdAt = now - 2.hours),
            )
        }

        val feed = DefaultObserveStatusFeedUseCase(repo, clock)().first()

        assertEquals(listOf("early", "mid", "late"), feed.single().items.map { it.id })
    }

    @Test
    fun `when a stored status is already expired then it is not in the feed`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("old", "alice", createdAt = now - 25.hours),
                statusItem("fresh", "bob", createdAt = now - 1.hours),
            )
        }

        val feed = DefaultObserveStatusFeedUseCase(repo, clock)().first()

        assertEquals(listOf("bob"), feed.map { it.userId })
    }

    @Test
    fun `when a status reaches 24 hours while observed then it leaves the feed at that moment`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("a1", "alice", createdAt = now - 23.hours - 50.minutes), // expires in 10 min
                statusItem("b1", "bob", createdAt = now - 1.hours),
            )
        }
        val emissions = mutableListOf<List<String>>()
        val job = launch {
            DefaultObserveStatusFeedUseCase(repo, clock)().collect { feed -> emissions += feed.map { it.userId } }
        }

        runCurrent()
        assertEquals(listOf(listOf("bob", "alice")), emissions)

        advanceTimeBy(9.minutes)
        runCurrent()
        assertEquals(1, emissions.size)

        advanceTimeBy(1.minutes + 1_000.milliseconds)
        runCurrent()
        assertEquals(listOf("bob"), emissions.last())
        job.cancel()
    }

    @Test
    fun `when the last status expires then the feed becomes empty`() = runTest {
        val clock = VirtualClock(testScheduler)
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("a1", "alice", createdAt = clock.now() - 23.hours - 59.minutes))
        }
        val emissions = mutableListOf<List<UserStatuses>>()
        val job = launch { DefaultObserveStatusFeedUseCase(repo, clock)().collect { emissions += it } }

        runCurrent()
        assertEquals(1, emissions.last().size)

        advanceTimeBy(2.minutes)
        runCurrent()
        assertEquals(emptyList(), emissions.last())
        job.cancel()
    }

    @Test
    fun `when a new status is stored then the feed updates`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(statusItem("a1", "alice", createdAt = now - 3.hours))
        }
        val emissions = mutableListOf<List<String>>()
        val job = launch {
            DefaultObserveStatusFeedUseCase(repo, clock)().collect { feed -> emissions += feed.map { it.userId } }
        }
        runCurrent()

        repo.saveNewStatuses(listOf(statusItem("b1", "bob", createdAt = now - 1.hours)))
        runCurrent()

        assertEquals(listOf("bob", "alice"), emissions.last())
        job.cancel()
    }

    @Test
    fun `when observing one user then only their statuses are returned and null once they have none`() = runTest {
        val clock = VirtualClock(testScheduler)
        val now = clock.now()
        val repo = FakeStatusRepository().apply {
            statuses.value = listOf(
                statusItem("a1", "alice", createdAt = now - 1.hours),
                statusItem("b1", "bob", createdAt = now - 1.hours),
            )
        }
        val feed = DefaultObserveStatusFeedUseCase(repo, clock)
        val useCase = DefaultObserveUserStatusesUseCase(feed)

        assertEquals(listOf("a1"), useCase("alice").first()!!.items.map { it.id })
        assertNull(useCase("dave").first())
    }
}
