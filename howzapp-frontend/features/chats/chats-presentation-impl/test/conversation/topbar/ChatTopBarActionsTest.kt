package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeConversation
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.settle
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ChatTopBarActionsTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val mine = ChatPreview.message(TextMessage("hi"), ChatPreview.you(), id = "m1")
    private val theirs = ChatPreview.message(TextMessage("yo"), ChatPreview.other(), id = "m2")

    private class Setup(val vm: ChatTopBarViewModel, val mediator: ConversationMediator, val actions: FakeMessageActions)

    private fun TestScope.setup(): Setup {
        val mediator = ConversationMediator()
        val actions = FakeMessageActions()
        val vm = ChatTopBarViewModel(
            FakeObserveUsers(),
            FakeConversation(Conversation.Direct("c1", "u2")),
            object : ObserveUserPresenceUseCase {
                override fun invoke(userId: UserId): Flow<UserOnlineStatus> = flowOf(UserOnlineStatus.None)
            },
            actions.star,
            actions.delete,
            actions.deleteForMe,
            mediator,
            "c1",
            now = { mine.timestamp },
        )
        backgroundScope.launch { vm.state.collect {} }
        settle()
        return Setup(vm, mediator, actions)
    }

    @Test
    fun `star stars the selection, or unstars it when all are starred, and ends selection`() = runTest {
        val s = setup()
        s.mediator.toggleMessageSelection(mine)
        s.mediator.toggleMessageSelection(theirs.copy(starred = true))
        settle()
        s.vm.toggleStarOnSelection()
        settle()

        s.mediator.toggleMessageSelection(mine.copy(starred = true))
        settle()
        s.vm.toggleStarOnSelection()
        settle()

        assertEquals(listOf("star m1, m2", "unstar m1"), s.actions.calls)
        assertFalse(s.vm.state.value.isSelectionMode)
    }

    @Test
    fun `delete asks first, then deletes your messages for everyone`() = runTest {
        val s = setup()
        s.mediator.toggleMessageSelection(mine)
        settle()

        s.vm.requestDeleteSelection()
        settle()
        assertTrue(s.vm.state.value.isConfirmingDelete)
        assertEquals(emptyList(), s.actions.calls)

        s.vm.confirmDeleteSelection()
        settle()
        assertEquals(listOf("delete m1"), s.actions.calls)
        assertFalse(s.vm.state.value.isConfirmingDelete)
        assertFalse(s.vm.state.value.isSelectionMode)
    }

    @Test
    fun `others' messages can only be deleted for you, and a failure goes to the composer's error`() = runTest {
        val s = setup()
        s.mediator.toggleMessageSelection(theirs)
        settle()
        s.vm.requestDeleteSelection()
        settle()
        assertTrue(s.vm.state.value.isConfirmingDelete)
        assertFalse(s.vm.state.value.actions.canDeleteForEveryone)
        s.vm.confirmDeleteSelection()
        settle()
        assertEquals(emptyList(), s.actions.calls, "not for everyone")
        s.vm.deleteSelectionForMe()
        settle()
        assertEquals(listOf("hide m2"), s.actions.calls)
        assertFalse(s.vm.state.value.isSelectionMode)

        s.actions.result = MessageActionResult.Failed(MessageActionError.NoConnection)
        s.mediator.toggleMessageSelection(mine)
        settle()
        s.vm.requestDeleteSelection()
        s.vm.confirmDeleteSelection()
        settle()
        assertEquals("No connection. Nothing was changed.", s.mediator.actionError.value)
    }

    @Test
    fun `editing your poll opens the poll editor`() = runTest {
        val s = setup()
        val requests = mutableListOf<com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest>()
        backgroundScope.launch { s.mediator.navigationRequests.collect { requests += it } }
        settle()
        val poll = ChatPreview.message(
            com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage(
                "Q",
                listOf(
                    com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption("a", "A", emptyList()),
                    com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption("b", "B", emptyList()),
                ),
                false
            ),
            ChatPreview.you(),
            id = "p1"
        )
        s.mediator.toggleMessageSelection(poll)
        settle()
        s.vm.editSelection()
        settle()

        assertEquals(listOf<Any>(com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest.OpenEditPoll("p1")), requests)
        assertNull(s.mediator.editTarget.value)
    }

    @Test
    fun `edit puts your text message into the composer and ends selection`() = runTest {
        val s = setup()
        s.mediator.toggleMessageSelection(mine)
        settle()
        s.vm.editSelection()
        settle()

        assertEquals(mine, s.mediator.editTarget.value)
        assertNull(s.mediator.replyToMessage.value)
        assertFalse(s.vm.state.value.isSelectionMode)
    }
}
