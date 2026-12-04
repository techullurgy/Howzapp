package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import kotlinx.coroutines.flow.flowOf
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.usecases.DiscardFailedStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObservePendingStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RetryFailedStatusUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeStatusFeed
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeUsers
import com.techullurgy.howzapp.feature.status.presentation.impl.FixedClock
import com.techullurgy.howzapp.feature.status.presentation.impl.Now
import com.techullurgy.howzapp.feature.status.presentation.impl.item
import com.techullurgy.howzapp.feature.status.presentation.impl.textContent
import com.techullurgy.howzapp.feature.status.presentation.impl.user
import com.techullurgy.howzapp.feature.status.presentation.impl.userStatuses

@OptIn(ExperimentalCoroutinesApi::class)
class StatusEntryListViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val me = user("me", "Me", UserExistType.OWNER)
    private val pending = MutableStateFlow<StatusOutboxEntry?>(null)
    private val retried = mutableListOf<String>()
    private val discarded = mutableListOf<String>()

    private val users = FakeUsers(user("alice"), user("bob"), me)

    private fun viewModel(feed: FakeStatusFeed, owner: User? = me) = StatusEntryListViewModel(
        observeStatusFeedUseCase = feed.observeFeed,
        observePendingStatusUseCase = object : ObservePendingStatusUseCase {
            override fun invoke(): Flow<StatusOutboxEntry?> = pending
        },
        observeUsersUseCase = users,
        observeOwnerUserUseCase = object : ObserveOwnerUserUseCase {
            override fun invoke(): Flow<User?> = flowOf(owner)
        },
        retryFailedStatusUseCase = object : RetryFailedStatusUseCase {
            override suspend fun invoke(outboxId: String): Boolean { retried += outboxId; return true }
        },
        discardFailedStatusUseCase = object : DiscardFailedStatusUseCase {
            override suspend fun invoke(outboxId: String): Boolean { discarded += outboxId; return true }
        },
        clock = FixedClock
    )

    @Test
    fun `before the first emission the list is loading`() = runTest {
        assertTrue(viewModel(FakeStatusFeed()).state.value.isLoading)
    }

    @Test
    fun `when the feed arrives then own recent and viewed sections are built`() = runTest {
        val vm = viewModel(
            FakeStatusFeed(
                listOf(
                    userStatuses("alice", item("a1", "alice", hoursAgo = 1, seen = false)),
                    userStatuses("me", item("m1", "me", hoursAgo = 2, seen = true)),
                    userStatuses("bob", item("b1", "bob", hoursAgo = 3, seen = true)),
                )
            )
        )
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("me", state.mine.entry?.userId)
        assertEquals(listOf("Alice"), state.recent.map { it.name })
        assertEquals(listOf("Bob"), state.viewed.map { it.name })
        assertEquals("1h ago", state.recent.single().timeText)
    }

    @Test
    fun `when a contact's status is watched then they move from recent to viewed`() = runTest {
        val feed = FakeStatusFeed(listOf(userStatuses("alice", item("a1", "alice", seen = false))))
        val vm = viewModel(feed)
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()
        assertEquals(1, vm.state.value.recent.size)

        feed.feed.value = listOf(userStatuses("alice", item("a1", "alice", seen = true)))
        runCurrent()

        assertTrue(vm.state.value.recent.isEmpty())
        assertEquals(1, vm.state.value.viewed.size)
    }

    @Test
    fun `when a status is being posted then the own row shows it`() = runTest {
        val vm = viewModel(FakeStatusFeed())
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        pending.value = StatusOutboxEntry("o1", textContent(), null, StatusOutboxStatus.FAILED, null, Now, Now)
        runCurrent()

        assertTrue(vm.state.value.mine.pending!!.failed)
    }

    @Test
    fun `retry and discard go to their use cases`() = runTest {
        val vm = viewModel(FakeStatusFeed())

        vm.onRetry("o1")
        vm.onDiscard("o2")
        runCurrent()

        assertEquals(listOf("o1"), retried)
        assertEquals(listOf("o2"), discarded)
    }
}
