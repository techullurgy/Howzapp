package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.api.usecases.MarkStatusAsViewedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusViewersUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveUserStatusesUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RefreshStatusViewersUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.plugin.module.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeMediaPlayer
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeStatusFeed
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeStatusInteractions
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeUsers
import com.techullurgy.howzapp.feature.status.presentation.impl.di.StatusPresentationModule
import com.techullurgy.howzapp.feature.status.presentation.impl.item
import com.techullurgy.howzapp.feature.status.presentation.impl.textContent
import com.techullurgy.howzapp.feature.status.presentation.impl.user
import com.techullurgy.howzapp.feature.status.presentation.impl.userStatuses
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory

/**
 * The status viewer end to end: the real [StatusPresentationModule] (so the ViewModels are built
 * by Koin with their injected parameters) over fake use cases.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class StatusViewerFeatureUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        koinApps.forEach { it.close() }
        koinApps.clear()
        Dispatchers.resetMain()
    }

    private val koinApps = mutableListOf<KoinApplication>()

    private class Harness(
        val feed: FakeStatusFeed,
        val interactions: FakeStatusInteractions = FakeStatusInteractions(),
        val users: FakeUsers = FakeUsers(user("alice"), user("bob"), user("me", name = "Me", type = UserExistType.OWNER)),
        val closed: MutableList<Unit> = mutableListOf(),
    )

    private fun ComposeUiTest.setViewer(harness: Harness, startUserId: String? = null) {
        // An isolated Koin per test: the global one would keep the first test's fakes.
        val koinApp = koinApplication {
            module<StatusPresentationModule>()
            modules(
                module {
                    single<ObserveStatusFeedUseCase> { harness.feed.observeFeed }
                    single<ObserveUserStatusesUseCase> { harness.feed.observeUser }
                    single<ObtainUserFromUserIdUseCase> { harness.users.obtain }
                    single<ObserveUsersUseCase> { harness.users }
                    single<ObserveUserUseCase> { harness.users.observeOne }
                    single<MarkStatusAsViewedUseCase> { harness.interactions.markViewed }
                    single<ObserveStatusViewersUseCase> { harness.interactions.observeViewers }
                    single<RefreshStatusViewersUseCase> { harness.interactions.refreshViewers }
                }
            )
        }
        koinApps += koinApp
        setContent {
            KoinIsolatedContext(context = koinApp) {
                AppTheme {
                    CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer() }) {
                        StatusViewerScreen(startUserId = startUserId, onClose = { harness.closed += Unit })
                    }
                }
            }
        }
        // The first status shows once the feed ViewModel has loaded the users.
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithTag("status_gesture_layer").fetchSemanticsNodes().isNotEmpty()
        }
        waitForIdle()
    }

    private fun ComposeUiTest.tapRight() {
        onNodeWithTag("status_gesture_layer").performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.9f, centerY)) }
        waitForIdle()
    }

    private fun ComposeUiTest.tapLeft() {
        onNodeWithTag("status_gesture_layer").performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.1f, centerY)) }
        waitForIdle()
    }

    private fun feedOf(vararg statuses: UserStatuses) = FakeStatusFeed(statuses.toList())

    // --- Start and order ---

    @Test
    fun `when the viewer opens then it shows the most recent user first starting at their new status`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("alice", item("a1", "alice", hoursAgo = 3, seen = true, content = textContent("Old one")), item("a2", "alice", hoursAgo = 1, content = textContent("New one"))),
            userStatuses("bob", item("b1", "bob", hoursAgo = 5, content = textContent("Bob's"))),
        )
        setViewer(Harness(feed))

        onNodeWithText("New one").assertIsDisplayed()
        onNodeWithTag("status_header_name").assertTextEquals("Alice")
        // Two statuses: the first (already seen) is full, the second just starts.
        onNodeWithTag("status_progress_0").assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
        onNodeWithTag("status_progress_1").assertIsDisplayed() // the new one is running, so it is not asserted exactly
    }

    @Test
    fun `when opened on a given user then that user's statuses are shown`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("alice", item("a1", "alice", hoursAgo = 1, content = textContent("Alice's"))),
            userStatuses("bob", item("b1", "bob", hoursAgo = 2, content = textContent("Bob's"))),
        )
        setViewer(Harness(feed), startUserId = "bob")

        onNodeWithText("Bob's").assertIsDisplayed()
        onNodeWithTag("status_header_name").assertTextEquals("Bob")
    }

    @Test
    fun `when every status of a user was seen then it starts from their first`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses(
                "alice",
                item("a1", "alice", hoursAgo = 3, seen = true, content = textContent("First")),
                item("a2", "alice", hoursAgo = 1, seen = true, content = textContent("Second")),
            )
        )
        setViewer(Harness(feed))

        onNodeWithText("First").assertIsDisplayed()
    }

    @Test
    fun `when a status is shown then it is reported as watched`() = runComposeUiTest {
        val harness = Harness(feedOf(userStatuses("alice", item("a1", "alice", content = textContent("Hi")))))
        setViewer(harness)

        assertEquals(listOf("a1"), harness.interactions.viewed)
    }

    // --- Tap navigation ---

    @Test
    fun `when tapping right then the next status is shown and tapping left goes back`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses(
                "alice",
                item("a1", "alice", hoursAgo = 3, content = textContent("One")),
                item("a2", "alice", hoursAgo = 2, content = textContent("Two")),
                item("a3", "alice", hoursAgo = 1, content = textContent("Three")),
            )
        )
        setViewer(Harness(feed))
        onNodeWithText("One").assertIsDisplayed()

        tapRight()
        onNodeWithText("Two").assertIsDisplayed()
        onNodeWithTag("status_progress_0").assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))

        tapRight()
        onNodeWithText("Three").assertIsDisplayed()

        tapLeft()
        onNodeWithText("Two").assertIsDisplayed()
    }

    @Test
    fun `when tapping right on a user's last status then the next user is shown from their new status`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("alice", item("a1", "alice", hoursAgo = 1, content = textContent("Alice only"))),
            userStatuses(
                "bob",
                item("b1", "bob", hoursAgo = 4, seen = true, content = textContent("Bob seen")),
                item("b2", "bob", hoursAgo = 3, content = textContent("Bob new")),
            ),
        )
        setViewer(Harness(feed))
        onNodeWithText("Alice only").assertIsDisplayed()

        tapRight()

        onNodeWithText("Bob new").assertIsDisplayed()
        onNodeWithTag("status_header_name").assertTextEquals("Bob")
    }

    @Test
    fun `when tapping left on a user's first status then the previous user is shown`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("alice", item("a1", "alice", hoursAgo = 1, content = textContent("Alice status"))),
            userStatuses("bob", item("b1", "bob", hoursAgo = 3, content = textContent("Bob status"))),
        )
        setViewer(Harness(feed), startUserId = "bob")
        onNodeWithText("Bob status").assertIsDisplayed()

        tapLeft()

        onNodeWithText("Alice status").assertIsDisplayed()
    }

    @Test
    fun `when tapping left on the very first status then it plays again and nothing closes`() = runComposeUiTest {
        val harness = Harness(feedOf(userStatuses("alice", item("a1", "alice", content = textContent("Only")))))
        setViewer(harness)

        tapLeft()

        onNodeWithText("Only").assertIsDisplayed()
        assertTrue(harness.closed.isEmpty())
    }

    @Test
    fun `when the last status of the last user is done then the viewer closes`() = runComposeUiTest {
        val harness = Harness(feedOf(userStatuses("alice", item("a1", "alice", content = textContent("Only")))))
        setViewer(harness)

        tapRight()

        assertEquals(1, harness.closed.size)
    }

    // --- Swipe navigation ---

    @Test
    fun `when swiping from right to left then the next user is shown and swiping back returns`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("alice", item("a1", "alice", hoursAgo = 1, content = textContent("Alice status"))),
            userStatuses("bob", item("b1", "bob", hoursAgo = 3, content = textContent("Bob status"))),
        )
        setViewer(Harness(feed))
        onNodeWithText("Alice status").assertIsDisplayed()

        onNodeWithTag("status_gesture_layer").performTouchInput { swipeLeft() }
        waitForIdle()
        onNodeWithText("Bob status").assertIsDisplayed()
        onAllNodesWithTag("status_gesture_layer").assertCountEquals(1)

        onNodeWithTag("status_gesture_layer").performTouchInput { swipeRight() }
        waitForIdle()
        onNodeWithText("Alice status").assertIsDisplayed()
    }

    // --- Own statuses ---

    @Test
    fun `when watching an own status then the eye shows how many watched and other statuses have none`() = runComposeUiTest {
        val feed = feedOf(
            userStatuses("me", item("m1", "me", hoursAgo = 1, seen = true, content = textContent("Mine"))),
            userStatuses("alice", item("a1", "alice", hoursAgo = 2, content = textContent("Hers"))),
        )
        val harness = Harness(feed)
        harness.interactions.viewersOf("m1").value = listOf(
            StatusViewer("alice", kotlin.time.Instant.fromEpochMilliseconds(1)),
            StatusViewer("bob", kotlin.time.Instant.fromEpochMilliseconds(2)),
        )
        setViewer(harness)

        onNodeWithTag("status_header_name").assertTextEquals("You")
        onNodeWithTag("status_viewers_count", useUnmergedTree = true).assertTextEquals("2")
        onNodeWithContentDescription("Viewed by 2").assertIsDisplayed()
        assertEquals(listOf("m1"), harness.interactions.refreshed)

        tapRight() // to Alice's status
        onNodeWithText("Hers").assertIsDisplayed()
        onAllNodesWithTag("status_viewers_button").assertCountEquals(0)
        // An own status is never reported as watched.
        assertEquals(listOf("a1"), harness.interactions.viewed.filter { it != "m1" })
    }

    // --- States ---

    @Test
    fun `when there are no statuses then the viewer says so and closes on tap`() = runComposeUiTest {
        var closed = 0
        setContent { AppTheme { StatusViewerContent(StatusFeedUiState.Empty, onClose = { closed++ }) } }

        onNodeWithText("No status updates").assertIsDisplayed()
        onNodeWithText("No status updates").performTouchInput { click() }

        assertEquals(1, closed)
    }
}
