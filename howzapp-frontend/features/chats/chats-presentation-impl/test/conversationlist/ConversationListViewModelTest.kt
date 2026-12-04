package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationSummariesUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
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
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationListViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun user(id: String, name: String, type: UserExistType = UserExistType.CONTACT) =
        User(UserId(id), null, type, "+91 $id", name, UserOnlineStatus.None)

    private val owner = user("me", "Me", UserExistType.OWNER)
    private val users = listOf(user("alice", "Alice"), user("bob", "Bob")).associateBy { it.userId.id }

    private fun summary(id: String, to: String, sender: String, text: String, unread: Int = 0) = ConversationSummary(
        conversation = Conversation.Direct(id, to),
        lastMessage = ConversationMessage(
            id = ConversationMessageId("m_$id"), conversationId = ConversationId(id), seqNo = 1,
            senderId = UserId(sender), content = TextMessage(text), timestamp = Clock.System.now(), status = null
        ),
        unreadCount = unread
    )

    private fun viewModel(
        summaries: kotlinx.coroutines.flow.Flow<List<ConversationSummary>>,
        ownerUser: User? = owner,
        storedUsers: FakeObserveUsers = FakeObserveUsers(*users.values.toTypedArray()),
    ) = ConversationListViewModel(
        observeConversationSummariesUseCase = mock<ObserveConversationSummariesUseCase> {
            every { invoke() } returns summaries
        },
        observeUsersUseCase = storedUsers,
        observeOwnerUserUseCase = mock<ObserveOwnerUserUseCase> {
            every { invoke() } returns flowOf(ownerUser)
        }
    )

    @Test
    fun `before the first emission the screen is loading`() = runTest {
        val vm = viewModel(MutableSharedFlow())

        assertTrue(vm.state.value.isLoading)
        assertTrue(vm.state.value.items.isEmpty())
    }

    @Test
    fun `when summaries arrive then items show the names previews and unread counts`() = runTest {
        val vm = viewModel(
            flowOf(listOf(
                summary("c1", to = "alice", sender = "alice", text = "Hi", unread = 2),
                summary("c2", to = "bob", sender = "me", text = "Bye"),
            ))
        )
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Alice", "Bob"), state.items.map { it.title })
        assertEquals(listOf("Hi", "You: Bye"), state.items.map { it.preview.run { if (sender != null) "$sender: $text" else text } })
        assertEquals(listOf(2, 0), state.items.map { it.unreadCount })
    }

    @Test
    fun `when a user's name is stored later then the item shows it without a new summary`() = runTest {
        val stored = FakeObserveUsers()
        val vm = viewModel(flowOf(listOf(summary("c1", to = "carol", sender = "carol", text = "Hi"))), storedUsers = stored)
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()
        val before = vm.state.value.items.single().title

        stored.store(user("carol", "Carol"))
        runCurrent()

        assertTrue(before != "Carol")
        assertEquals("Carol", vm.state.value.items.single().title)
    }

    @Test
    fun `when there are no conversations then loading ends with an empty list`() = runTest {
        val vm = viewModel(flowOf(emptyList()))
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        assertFalse(vm.state.value.isLoading)
        assertTrue(vm.state.value.items.isEmpty())
    }

    @Test
    fun `when a new summary list is emitted then the items follow it`() = runTest {
        val source = MutableSharedFlow<List<ConversationSummary>>(replay = 1)
        val vm = viewModel(source)
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        source.emit(listOf(summary("c1", "alice", "alice", "first", unread = 1)))
        runCurrent()
        assertEquals(1, vm.state.value.items.single().unreadCount)

        source.emit(listOf(summary("c1", "alice", "alice", "second", unread = 2), summary("c2", "bob", "bob", "new")))
        runCurrent()
        assertEquals(listOf("c1", "c2"), vm.state.value.items.map { it.conversationId })
        assertEquals("second", vm.state.value.items.first().preview.text)
    }

    @Test
    fun `when the owner is not stored then my messages are not shown as You`() = runTest {
        val vm = viewModel(flowOf(listOf(summary("c1", "alice", "me", "Bye"))), ownerUser = null)
        backgroundScope.launch { vm.state.collect { } }
        runCurrent()

        assertEquals(null, vm.state.value.items.single().preview.sender)
    }
}
