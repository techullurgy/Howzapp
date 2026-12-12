package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeStatusFeed
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeUsers
import com.techullurgy.howzapp.feature.status.presentation.impl.FixedClock
import com.techullurgy.howzapp.feature.status.presentation.impl.item
import com.techullurgy.howzapp.feature.status.presentation.impl.textContent
import com.techullurgy.howzapp.feature.status.presentation.impl.user
import com.techullurgy.howzapp.feature.status.presentation.impl.userStatuses
import com.techullurgy.howzapp.feature.status.presentation.impl.videoMedia

@OptIn(ExperimentalCoroutinesApi::class)
class UserStatusViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Setup(
        val vm: UserStatusViewModel,
        val feed: FakeStatusFeed,
        val events: MutableList<UserStatusEvent>,
    )

    private fun TestScope.setup(
        userId: String = "alice",
        vararg statuses: UserStatuses,
        users: FakeUsers = FakeUsers(user("alice")),
    ): Setup {
        val feed = FakeStatusFeed(statuses.toList())
        val vm = UserStatusViewModel(feed.observeUser, users.observeOne, userId, FixedClock)
        val events = mutableListOf<UserStatusEvent>()
        backgroundScope.launch { vm.events.collect { events += it } }
        runCurrent()
        return Setup(vm, feed, events)
    }

    private fun alice(vararg items: com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem) =
        userStatuses("alice", *items)

    private val UserStatusViewModel.currentId get() = state.value.currentItem?.id

    // --- Where to start ---

    @Test
    fun `when some statuses are new then the page starts at the first unseen one`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3, seen = true), item("b", hoursAgo = 2), item("c", hoursAgo = 1)))

        s.vm.onActivated()

        assertEquals("b", s.vm.currentId)
        assertEquals(1, s.vm.state.value.currentIndex)
    }

    @Test
    fun `when everything was seen then the page starts from the first status`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3, seen = true), item("b", hoursAgo = 2, seen = true)))

        s.vm.onActivated()

        assertEquals("a", s.vm.currentId)
    }

    @Test
    fun `when coming back to the user then it starts again from the first unseen status`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3), item("b", hoursAgo = 2), item("c", hoursAgo = 1)))
        s.vm.onActivated()
        s.vm.onNextItem()
        s.vm.onNextItem()
        assertEquals("c", s.vm.currentId)

        // Watching marked a and b as seen; c is the only new one.
        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3, seen = true), item("b", hoursAgo = 2, seen = true), item("c", hoursAgo = 1)))
        s.vm.onDeactivated()
        s.vm.onActivated()
        assertEquals("c", s.vm.currentId)

        // Once c was seen as well, the next visit starts from the beginning.
        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3, seen = true), item("b", hoursAgo = 2, seen = true), item("c", hoursAgo = 1, seen = true)))
        s.vm.onDeactivated()
        s.vm.onActivated()
        assertEquals("a", s.vm.currentId)
    }

    @Test
    fun `when watching then marking statuses seen does not move the page`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3), item("b", hoursAgo = 2)))
        s.vm.onActivated()
        assertEquals("a", s.vm.currentId)

        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3, seen = true), item("b", hoursAgo = 2)))

        assertEquals("a", s.vm.currentId)
    }

    // --- Moving between statuses and users ---

    @Test
    fun `when tapping next then the page moves on and past the last status hands over to the next user`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 2), item("b", hoursAgo = 1)))
        s.vm.onActivated()

        s.vm.onNextItem()
        assertEquals("b", s.vm.currentId)
        assertTrue(s.events.isEmpty())

        s.vm.onNextItem()
        runCurrent()
        assertEquals(listOf<UserStatusEvent>(UserStatusEvent.NextUser), s.events)
        assertEquals("b", s.vm.currentId)
    }

    @Test
    fun `when tapping previous then the page moves back and before the first status hands over to the previous user`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 2, seen = true), item("b", hoursAgo = 1)))
        s.vm.onActivated()
        assertEquals("b", s.vm.currentId)

        s.vm.onPreviousItem()
        assertEquals("a", s.vm.currentId)
        assertTrue(s.events.isEmpty())

        s.vm.onPreviousItem()
        runCurrent()
        assertEquals(listOf<UserStatusEvent>(UserStatusEvent.PreviousUser), s.events)
    }

    @Test
    fun `when asked to restart then the restart count changes`() = runTest {
        val s = setup("alice", alice(item("a")))
        val before = s.vm.state.value.restartCount

        s.vm.restartCurrentItem()

        assertEquals(before + 1, s.vm.state.value.restartCount)
    }

    // --- Expiry while open ---

    @Test
    fun `when the showing status expires then the page moves to the one that took its place`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3), item("b", hoursAgo = 2), item("c", hoursAgo = 1)))
        s.vm.onActivated()
        s.vm.onNextItem()
        assertEquals("b", s.vm.currentId)

        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3), item("c", hoursAgo = 1)))

        assertEquals("c", s.vm.currentId)
        assertEquals(2, s.vm.state.value.items.size)
    }

    @Test
    fun `when the last status expires then the page falls back to the one before it`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3), item("b", hoursAgo = 2)))
        s.vm.onActivated()
        s.vm.onNextItem()

        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3)))

        assertEquals("a", s.vm.currentId)
    }

    @Test
    fun `when a status that is not showing expires then the page stays where it is`() = runTest {
        val s = setup("alice", alice(item("a", hoursAgo = 3), item("b", hoursAgo = 2)))
        s.vm.onActivated()
        assertEquals("a", s.vm.currentId)

        s.feed.feed.value = listOf(alice(item("a", hoursAgo = 3)))

        assertEquals("a", s.vm.currentId)
        assertEquals(1, s.vm.state.value.items.size)
    }

    @Test
    fun `when every status expires while the page is current then it moves on to the next user`() = runTest {
        val s = setup("alice", alice(item("a")))
        s.vm.onActivated()

        s.feed.feed.value = emptyList()
        runCurrent()

        assertEquals(listOf<UserStatusEvent>(UserStatusEvent.NextUser), s.events)
        assertNull(s.vm.currentId)
    }

    @Test
    fun `when every status expires while the page is not current then nothing is emitted`() = runTest {
        val s = setup("alice", alice(item("a")))

        s.feed.feed.value = emptyList()
        runCurrent()

        assertTrue(s.events.isEmpty())
    }

    // --- Content ---

    @Test
    fun `when statuses are mapped then each gets its duration and how long ago it was posted`() = runTest {
        val s = setup(
            "alice",
            alice(
                item("img", hoursAgo = 3, content = StatusContent.Image(
                    com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia("u", null, "image/png", 1, null, null), null)
                ),
                item("vid", hoursAgo = 2, content = StatusContent.Video(videoMedia(), durationSeconds = 12, caption = null)),
                item("txt", hoursAgo = 0, content = textContent("x".repeat(100))),
            )
        )

        val items = s.vm.state.value.items

        assertEquals(listOf(10_000L, 12_000L, 10_000L), items.map { it.durationMs })
        assertEquals(listOf("3h ago", "2h ago", "just now"), items.map { it.postedText })
    }

    // --- The user ---

    @Test
    fun `when the user is the signed-in one then they are shown as You`() = runTest {
        val s = setup("me", userStatuses("me", item("m1", userId = "me")), users = FakeUsers(user("me", type = UserExistType.OWNER)))

        val user = s.vm.state.value.user!!

        assertEquals("You", user.displayName)
        assertTrue(user.isOwn)
    }

    @Test
    fun `when the user is a contact then their name is shown and an unknown user shows the id`() = runTest {
        val known = setup("alice", alice(item("a")))
        assertEquals("Alice", known.vm.state.value.user!!.displayName)
        assertEquals(false, known.vm.state.value.user!!.isOwn)

        val unknown = setup("zed", userStatuses("zed", item("z", userId = "zed")), users = FakeUsers())
        assertEquals("zed", unknown.vm.state.value.user!!.displayName)
    }

    // --- Feed order ---

    @Test
    fun `when the viewer opens then the users are in the feed's order and it starts on the requested one`() = runTest {
        val feed = FakeStatusFeed(
            listOf(userStatuses("bob", item("b", "bob")), userStatuses("alice", item("a", "alice")), userStatuses("cara", item("c", "cara")))
        )

        val vm = StatusFeedViewModel(feed.observeFeed, "alice")
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()

        val ready = assertIs<StatusFeedUiState.Ready>(vm.state.value)
        assertEquals(listOf("bob", "alice", "cara"), ready.userIds)
        assertEquals(1, ready.startPage)
    }

    @Test
    fun `when no user is requested or the user has no statuses then it starts on the first`() = runTest {
        val feed = FakeStatusFeed(listOf(userStatuses("bob", item("b", "bob")), userStatuses("alice", item("a", "alice"))))

        val blank = StatusFeedViewModel(feed.observeFeed, "")
        val unknown = StatusFeedViewModel(feed.observeFeed, "nobody")
        backgroundScope.launch { blank.state.collect {} }
        backgroundScope.launch { unknown.state.collect {} }
        runCurrent()

        assertEquals(0, (blank.state.value as StatusFeedUiState.Ready).startPage)
        assertEquals(0, (unknown.state.value as StatusFeedUiState.Ready).startPage)
    }

    @Test
    fun `when there are no statuses then the viewer is empty`() = runTest {
        val vm = StatusFeedViewModel(FakeStatusFeed().observeFeed, "")
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()

        assertEquals(StatusFeedUiState.Empty, vm.state.value)
    }

    @Test
    fun `when the feed changes while the viewer is open then the pages keep their order`() = runTest {
        val feed = FakeStatusFeed(listOf(userStatuses("bob", item("b", "bob")), userStatuses("alice", item("a", "alice"))))
        val vm = StatusFeedViewModel(feed.observeFeed, "")
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()

        feed.feed.value = listOf(userStatuses("alice", item("a2", "alice", hoursAgo = 0)), userStatuses("cara", item("c", "cara")))
        runCurrent()

        assertEquals(listOf("bob", "alice"), (vm.state.value as StatusFeedUiState.Ready).userIds)
    }
}
