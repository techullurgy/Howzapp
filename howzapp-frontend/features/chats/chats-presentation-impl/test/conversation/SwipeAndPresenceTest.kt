package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatLastSeen
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.previewText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.downsample
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.formatFileSize
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.SwipeToReply
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.toWaves
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ConversationUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ChatTopAppBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ChatTopBarViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionTopBar
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class SwipeAndPresenceTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val peer = User(
        userId = UserId("u2"),
        profileUrl = null,
        userExistType = UserExistType.CONTACT,
        contact = "+91",
        name = "Alice",
        onlineStatus = UserOnlineStatus.None
    )

    // --- Swipe to reply ---

    @Test
    fun `when a message is swiped left then it replies once and swiping right does nothing`() = runComposeUiTest {
        var replies = 0
        setContent {
            AppTheme {
                SwipeToReply(onReply = { replies++ }, enabled = true) {
                    AppText("Swipe me")
                }
            }
        }

        onNodeWithText("Swipe me").performTouchInput { swipeRight() }
        waitForIdle()
        assertEquals(0, replies)

        onNodeWithText("Swipe me").performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(1, replies)

        // It springs back, so a second swipe replies again.
        onNodeWithText("Swipe me").performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(2, replies)
    }

    @Test
    fun `when swiping is disabled then a left swipe does not reply`() = runComposeUiTest {
        var replies = 0
        setContent {
            AppTheme {
                SwipeToReply(onReply = { replies++ }, enabled = false) { AppText("Selected") }
            }
        }

        onNodeWithText("Selected").performTouchInput { swipeLeft() }
        waitForIdle()

        assertEquals(0, replies)
    }

    @Test
    fun `when more than one message is selected then the reply action is hidden`() = runComposeUiTest {
        setContent {
            AppTheme { SelectionTopBar(selectedCount = 2, actions = SelectionActions(), onClose = {}, onReply = {}) }
        }

        onNodeWithText("2").assertIsDisplayed()
        onNodeWithContentDescription("Reply").assertDoesNotExist()
    }

    // --- Presence ---

    @Test
    fun `when the peer's presence changes then the top bar state follows it`() = runTest {
        val presence = MutableStateFlow<UserOnlineStatus>(UserOnlineStatus.Online)
        val vm = ChatTopBarViewModel(
            observeUsersUseCase = FakeObserveUsers(peer),
            observeConversationUseCase = mock<ObserveConversationUseCase> {
                every { invoke("conv_1") } returns flowOf(Conversation.Direct("conv_1", "u2"))
            },
            observeUserPresenceUseCase = mock<ObserveUserPresenceUseCase> { every { invoke(UserId("u2")) } returns presence },
            starMessagesUseCase = FakeMessageActions().star,
            deleteMessagesUseCase = FakeMessageActions().delete,
            deleteMessagesForMeUseCase = FakeMessageActions().deleteForMe,
            mediator = ConversationMediator(),
            conversationId = "conv_1"
        )
        val job = launch { vm.state.collect {} }
        runCurrent()

        fun status() = (vm.state.value.conversation as ConversationUiItem.Direct).to.onlineStatus
        assertEquals(UserOnlineStatus.Online, status())

        presence.value = UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(5_000))
        runCurrent()
        assertEquals(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(5_000)), status())
        job.cancel()
    }

    @Test
    fun `when the peer is online or was last seen then the top bar says so`() = runComposeUiTest {
        val conversation = MutableStateFlow<ConversationUiItem>(
            ConversationUiItem.Direct("conv_1", peer.copy(onlineStatus = UserOnlineStatus.Online))
        )
        setContent {
            AppTheme {
                ChatTopAppBar(conversation = conversation.value.let { it })
            }
        }
        onNodeWithText("Online").assertIsDisplayed()
    }

    @Test
    fun `when formatting last seen then uses today yesterday or the date`() {
        val utc = TimeZone.UTC
        val now = Instant.parse("2026-12-02T18:00:00Z")

        assertEquals("last seen today at 10:45", formatLastSeen(Instant.parse("2026-12-02T10:45:00Z"), now, utc))
        assertEquals("last seen yesterday at 21:03", formatLastSeen(Instant.parse("2026-12-01T21:03:00Z"), now, utc))
        assertEquals("last seen 3 Nov at 08:05", formatLastSeen(Instant.parse("2026-11-03T08:05:00Z"), now, utc))
        assertEquals("last seen 3 Nov 2025 at 08:05", formatLastSeen(Instant.parse("2025-11-03T08:05:00Z"), now, utc))
    }

    // --- Small UI helpers ---

    @Test
    fun `when helpers format values then output is human readable`() {
        assertEquals("0:07", formatDuration(7_400))
        assertEquals("2:05", formatDuration(125_000))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("2 KB", formatFileSize(2_048))
        assertEquals("1.5 MB", formatFileSize(1_572_864))
        assertEquals("Hello", TextMessage("Hello").previewText())
    }

    @Test
    fun `when recorded levels are shaped into waves then they are downsampled and spread over the note`() {
        val levels = List(100) { it }
        val bars = levels.downsample(10)
        assertEquals(10, bars.size)
        assertTrue(bars.zipWithNext().all { (a, b) -> a <= b })

        val waves = listOf(0, 50, 100).toWaves(durationMs = 3_000)
        assertEquals(listOf(0L, 1_000L, 2_000L), waves.map { it.first })
        assertEquals(listOf(0.1f, 0.5f, 1f), waves.map { it.second })
        assertTrue(emptyList<Int>().toWaves(1_000).isEmpty())
    }
}
