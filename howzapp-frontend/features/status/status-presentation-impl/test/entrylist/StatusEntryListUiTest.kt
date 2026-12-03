package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components.StatusEntryListContent
import com.techullurgy.howzapp.feature.status.presentation.impl.user

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class StatusEntryListUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun entry(id: String, name: String, time: String = "5m ago", seen: Boolean = false) =
        StatusEntryUi(id, name, null, time, listOf(seen))

    private class Calls {
        val opened = mutableListOf<String>()
        val created = mutableListOf<StatusCreatorStart>()
        val retried = mutableListOf<String>()
        val discarded = mutableListOf<String>()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.show(state: StatusEntryListUiState, calls: Calls = Calls()) {
        setContent {
            AppTheme {
                StatusEntryListContent(
                    state = state,
                    onOpenStatus = { calls.opened += it },
                    onCreateStatus = { calls.created += it },
                    onRetry = { calls.retried += it },
                    onDiscard = { calls.discarded += it }
                )
            }
        }
    }

    @Test
    fun `list shows own row both sections and the entries`() = runComposeUiTest {
        show(
            StatusEntryListUiState(
                isLoading = false,
                mine = MyStatusUi(entry = entry("me", "My status", "just now")),
                recent = listOf(entry("alice", "Alice", "5m ago")),
                viewed = listOf(entry("bob", "Bob", "7h ago", seen = true)),
            )
        )

        onNodeWithText("My status").assertIsDisplayed()
        onNodeWithText("just now").assertIsDisplayed()
        onNodeWithText("Recent updates").assertIsDisplayed()
        onNodeWithText("Alice").assertIsDisplayed()
        onNodeWithText("Viewed updates").assertIsDisplayed()
        onNodeWithText("Bob").assertIsDisplayed()
    }

    @Test
    fun `a section without users is left out`() = runComposeUiTest {
        show(StatusEntryListUiState(isLoading = false, recent = listOf(entry("alice", "Alice"))))

        onNodeWithText("Recent updates").assertIsDisplayed()
        onNodeWithText("Viewed updates").assertDoesNotExist()
    }

    @Test
    fun `without own statuses the own row says there are no updates`() = runComposeUiTest {
        show(StatusEntryListUiState(isLoading = false))

        onNodeWithText("No updates yet").assertIsDisplayed()
    }

    @Test
    fun `while loading nothing is shown`() = runComposeUiTest {
        show(StatusEntryListUiState(isLoading = true))

        onNodeWithText("My status").assertDoesNotExist()
    }

    @Test
    fun `tapping an entry opens that user`() = runComposeUiTest {
        val calls = Calls()
        show(
            StatusEntryListUiState(isLoading = false, recent = listOf(entry("alice", "Alice")), viewed = listOf(entry("bob", "Bob", seen = true))),
            calls
        )

        onNodeWithText("Bob").performClick()

        assertEquals(listOf("bob"), calls.opened)
    }

    @Test
    fun `tapping the own row without statuses starts a new one with the camera`() = runComposeUiTest {
        val calls = Calls()
        show(StatusEntryListUiState(isLoading = false), calls)
        onNodeWithTag("my_status_row").performClick()
        assertEquals(emptyList(), calls.opened)
        assertEquals(listOf(StatusCreatorStart.CAMERA), calls.created)
    }

    @Test
    fun `tapping the own row with statuses opens them`() = runComposeUiTest {
        val calls = Calls()
        show(StatusEntryListUiState(isLoading = false, mine = MyStatusUi(entry = entry("me", "My status"))), calls)

        onNodeWithTag("my_status_row").performClick()

        assertEquals(listOf("me"), calls.opened)
    }

    @Test
    fun `a status being posted shows its progress`() = runComposeUiTest {
        show(StatusEntryListUiState(isLoading = false, mine = MyStatusUi(pending = PendingStatusUi("o1", "photo", 40, failed = false))))

        onNodeWithText("Posting photo… 40%").assertIsDisplayed()
    }

    @Test
    fun `a failed status offers retry and discard`() = runComposeUiTest {
        val calls = Calls()
        show(StatusEntryListUiState(isLoading = false, mine = MyStatusUi(pending = PendingStatusUi("o9", "video", null, failed = true))), calls)

        onNodeWithText("Couldn't post video").assertIsDisplayed()
        onNodeWithText("Retry").performClick()
        onNodeWithText("Discard").performClick()

        assertEquals(listOf("o9"), calls.retried)
        assertEquals(listOf("o9"), calls.discarded)
    }
}
