package com.techullurgy.howzapp.feature.chats.presentation.impl

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.MarkMessagesAsReadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.RetryFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationOutboxMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveForPagedMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveUnreadMessagesCountUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.MessagesList
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ChatContentViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ConversationMediator
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MessagesListTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val conversationId = "conv_1"
    private val meId = UserId("user_me")
    private val otherId = UserId("user_other")

    private val meUser = User(
        userId = meId,
        profileUrl = null,
        userExistType = UserExistType.OWNER,
        contact = "Me",
        name = "Me",
        onlineStatus = UserOnlineStatus.Online
    )
    private val otherUser = User(
        userId = otherId,
        profileUrl = null,
        userExistType = UserExistType.CONTACT,
        contact = "Alice",
        name = "Alice",
        onlineStatus = UserOnlineStatus.Online
    )

    private class InMemoryRoomPagingSource(
        private val itemsProvider: () -> List<ConversationMessage>
    ) : PagingSource<Int, ConversationMessage>() {
        override fun getRefreshKey(state: PagingState<Int, ConversationMessage>): Int? {
            return state.anchorPosition
        }

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ConversationMessage> {
            val all = itemsProvider()
            val (start, end) = when (params) {
                is LoadParams.Prepend -> {
                    val endIdx = params.key.coerceIn(0, all.size)
                    val startIdx = (endIdx - params.loadSize).coerceAtLeast(0)
                    startIdx to endIdx
                }
                else -> {
                    val startIdx = (params.key ?: 0).coerceIn(0, all.size)
                    val endIdx = (startIdx + params.loadSize).coerceAtMost(all.size)
                    startIdx to endIdx
                }
            }
            val slice = all.subList(start, end)
            return LoadResult.Page(
                data = slice,
                prevKey = if (start > 0) start else null,
                nextKey = if (end < all.size) end else null
            )
        }
    }

    private fun createMessages(
        count: Int,
        unreadFromSeq: Int = Int.MAX_VALUE
    ): MutableList<ConversationMessage> {
        val baseTime = 1_700_000_000_000L
        // Stored in DESC order (newest at index 0, oldest at index count - 1)
        return (count downTo 1).map { seq ->
            val isUnread = seq >= unreadFromSeq
            ConversationMessage(
                id = ConversationMessageId("msg_$seq"),
                conversationId = ConversationId(conversationId),
                seqNo = seq.toLong(),
                senderId = if (isUnread) otherId else meId,
                content = TextMessage("Message #$seq"),
                timestamp = Instant.fromEpochMilliseconds(baseTime + seq * 60_000L),
                status = if (isUnread) null else MessageDeliveryStatus.READ,
                isRead = if (isUnread) false else true
            )
        }.toMutableList()
    }

    private fun createViewModel(
        messagesStore: MutableList<ConversationMessage>,
        unreadCountFlow: MutableStateFlow<Int>,
        firstUnreadOffset: Int?,
        resolveOffsetMap: Map<String, Int> = emptyMap(),
        onPagingSourceCreated: (PagingSource<Int, ConversationMessage>) -> Unit = {}
    ): ChatContentViewModel {
        val obtainUser = mock<ObtainUserFromUserIdUseCase> {
            everySuspend { invoke(meId) } returns meUser
            everySuspend { invoke(otherId) } returns otherUser
        }
        val observeUnread = mock<ObserveUnreadMessagesCountUseCase> {
            every { invoke(conversationId) } returns unreadCountFlow
        }
        val getFirstUnreadOffset = mock<GetFirstUnreadOffsetUseCase> {
            everySuspend { invoke(conversationId) } returns firstUnreadOffset
        }
        val resolveMessageOffset = mock<ResolveMessageOffsetUseCase> {
            everySuspend { invoke(any(), any()) } calls { scope ->
                resolveOffsetMap[scope.args[1] as String]
            }
        }
        val observePagedMessages = mock<ObserveForPagedMessagesUseCase> {
            every { invoke(any(), any()) } calls { scope ->
                val initialOffset = scope.args[1] as Int
                Pager(
                    config = PagingConfig(
                        pageSize = 20,
                        prefetchDistance = 5,
                        initialLoadSize = 20,
                        enablePlaceholders = false
                    ),
                    initialKey = initialOffset,
                    pagingSourceFactory = {
                        InMemoryRoomPagingSource { messagesStore.toList() }.also(onPagingSourceCreated)
                    }
                ).flow
            }
        }

        return ChatContentViewModel(
            obtainUserFromUserIdUseCase = obtainUser,
            observeUnreadMessagesCountUseCase = observeUnread,
            observeForPagedMessagesUseCase = observePagedMessages,
            getFirstUnreadOffsetUseCase = getFirstUnreadOffset,
            resolveMessageOffsetUseCase = resolveMessageOffset,
            observeConversationOutboxMessagesUseCase = mock<ObserveConversationOutboxMessagesUseCase> {
                every { invoke(any()) } returns flowOf(emptyList())
            },
            retryFailedOutboxMessageUseCase = mock<RetryFailedOutboxMessageUseCase>(),
            deleteFailedOutboxMessageUseCase = mock<DeleteFailedOutboxMessageUseCase>(),
            markMessagesAsReadUseCase = mock<MarkMessagesAsReadUseCase>(),
            mediator = ConversationMediator(),
            conversationId = conversationId
        )
    }

    @Test
    fun `when all messages are read then opens at latest message at bottom`() = runComposeUiTest {
        val store = createMessages(count = 50)
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(0),
            firstUnreadOffset = null
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("Message #50").assertIsDisplayed()
    }

    @Test
    fun `when unread messages exceed 4x loadSize then jumps directly to unread separator without loading newer pages first`() = runComposeUiTest {
        // 350 total messages, messages #51..#350 are unread (300 unread > 4 * pageSize(20))
        // In DESC order, #51 (oldest unread) is at offset 299
        val store = createMessages(count = 350, unreadFromSeq = 51)
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(300),
            firstUnreadOffset = 299
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("300 Unread Messages").assertIsDisplayed()
        onNodeWithText("Message #51").assertIsDisplayed()
        onNodeWithText("Message #350").assertDoesNotExist()
    }

    @Test
    fun `when new message arrives via websocket or sync then invalidates and renders at bottom`() = runComposeUiTest {
        val store = createMessages(count = 10)
        var currentPagingSource: PagingSource<Int, ConversationMessage>? = null
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(0),
            firstUnreadOffset = null,
            onPagingSourceCreated = { currentPagingSource = it }
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("Message #10").assertIsDisplayed()

        // Simulate WebSocket/Sync inserting a new message into Room
        store.add(
            0,
            ConversationMessage(
                id = ConversationMessageId("msg_11"),
                conversationId = ConversationId(conversationId),
                seqNo = 11L,
                senderId = otherId,
                content = TextMessage("Live WebSocket Message #11"),
                timestamp = Instant.fromEpochMilliseconds(1_700_000_000_000L + 11 * 60_000L),
                status = null,
                isRead = true
            )
        )
        currentPagingSource?.invalidate()

        waitForIdle()
        onNodeWithText("Live WebSocket Message #11").assertIsDisplayed()
    }

    @Test
    fun `when jumping to old reply message then loads target message window`() = runComposeUiTest {
        val store = createMessages(count = 300)
        // Message #10 is at DESC offset 290
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(0),
            firstUnreadOffset = null,
            resolveOffsetMap = mapOf("msg_10" to 290)
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("Message #300").assertIsDisplayed()

        viewModel.jumpToMessage("msg_10")
        waitForIdle()

        onNodeWithText("Message #10").assertIsDisplayed()
    }

    @Test
    fun `when messages span multiple days and unread boundary then renders date and combined separators`() = runComposeUiTest {
        val now = Clock.System.now()
        val yesterday = now - 1.days
        val store = mutableListOf(
            ConversationMessage(
                id = ConversationMessageId("msg_2"),
                conversationId = ConversationId(conversationId),
                seqNo = 2L,
                senderId = otherId,
                content = TextMessage("Today Unread"),
                timestamp = now,
                status = null,
                isRead = false
            ),
            ConversationMessage(
                id = ConversationMessageId("msg_1"),
                conversationId = ConversationId(conversationId),
                seqNo = 1L,
                senderId = otherId,
                content = TextMessage("Yesterday Read"),
                timestamp = yesterday,
                status = null,
                isRead = true
            )
        )
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(1),
            firstUnreadOffset = 0
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("Today").assertIsDisplayed()
        onNodeWithText("1 Unread Messages").assertIsDisplayed()
        onNodeWithText("Yesterday").assertIsDisplayed()
        onNodeWithText("Today Unread").assertIsDisplayed()
        onNodeWithText("Yesterday Read").assertIsDisplayed()
    }

    @Test
    fun `when short conversation reaches top of history then displays e2ee system banner`() = runComposeUiTest {
        val store = createMessages(count = 2)
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(0),
            firstUnreadOffset = null
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText(
            "The messages in this chat are end-to-end encrypted. Only you and the members of this chat can view the messages. Tap here for more info"
        ).assertIsDisplayed()
    }

    @Test
    fun `when scrolling down from unread anchor then prepends newer messages locally`() = runComposeUiTest {
        // 50 total messages, #21..#50 are unread (30 unread).
        // Oldest unread (#21) is at DESC offset 29, so initial window [29..48] skips newer #50 (#0).
        val store = createMessages(count = 50, unreadFromSeq = 21)
        val viewModel = createViewModel(
            messagesStore = store,
            unreadCountFlow = MutableStateFlow(30),
            firstUnreadOffset = 29
        )

        setContent {
            AppTheme {
                val messages = viewModel.messages.collectAsLazyPagingItems()
                MessagesList(messages = messages)
            }
        }

        waitForIdle()
        onNodeWithText("Message #21").assertIsDisplayed()
        onNodeWithText("Message #50").assertDoesNotExist()

        // In reverseLayout = true, swiping up scrolls down toward newer messages (PREPEND)
        repeat(6) {
            onRoot().performTouchInput { swipeUp() }
            waitForIdle()
        }

        onNodeWithText("Message #50").assertIsDisplayed()
    }
}
