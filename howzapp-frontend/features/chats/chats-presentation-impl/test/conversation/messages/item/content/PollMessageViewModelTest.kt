package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.ownerOf
import com.techullurgy.howzapp.feature.chats.presentation.impl.settle
import com.techullurgy.howzapp.feature.chats.presentation.impl.testUser
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PollMessageViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val me = testUser("me", "Me", UserExistType.OWNER)
    private fun poll(multiple: Boolean, vararg mine: String) = PollMessage(
        "Lunch?",
        listOf("a", "b", "c").map { id -> PollOption(id, id.uppercase(), if (id in mine) listOf(UserId("me"), UserId("bob")) else listOf(UserId("bob"))) },
        multipleAnswers = multiple,
    )

    private fun viewModel(actions: FakeMessageActions, mediator: ConversationMediator = ConversationMediator()) =
        PollMessageViewModel(ownerOf(me), FakeObserveUsers(me, testUser("bob")), actions.vote, actions.closePoll, mediator, MessageRef("c1", "p1", 4))

    @Test
    fun `your stored votes are your choice, one answer replaces it and tapping it again removes it`() = runTest {
        val actions = FakeMessageActions()
        val vm = viewModel(actions)
        backgroundScope.launch { vm.state.collect {} }
        settle()
        assertEquals(setOf("b"), vm.state.value.myChoice(poll(false, "b")))

        vm.onEvent(PollMessageEvent.OptionTapped(poll(false, "b"), "c"))
        settle()
        vm.onEvent(PollMessageEvent.OptionTapped(poll(false, "c"), "c"))
        settle()

        assertEquals(listOf("vote p1 c", "vote p1 "), actions.calls)
    }

    @Test
    fun `with several answers a tap toggles one option`() = runTest {
        val actions = FakeMessageActions()
        val vm = viewModel(actions)
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onEvent(PollMessageEvent.OptionTapped(poll(true, "a"), "c"))
        settle()
        vm.onEvent(PollMessageEvent.OptionTapped(poll(true, "a", "c"), "a"))
        settle()

        assertEquals(listOf("vote p1 a, c", "vote p1 c"), actions.calls)
    }

    @Test
    fun `a failed vote goes back to the stored choice and says why, votes show names`() = runTest {
        val mediator = ConversationMediator()
        val vm = viewModel(FakeMessageActions(MessageActionResult.Failed(MessageActionError.NoConnection)), mediator)
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onEvent(PollMessageEvent.OptionTapped(poll(false), "a"))
        settle()
        assertNull(vm.state.value.pendingChoice)
        assertEquals("No connection. Nothing was changed.", mediator.actionError.value)

        vm.onEvent(PollMessageEvent.ShowVotes(poll(false, "a")))
        settle()
        assertTrue(vm.state.value.isShowingVotes)
        assertEquals(mapOf(UserId("me") to "You", UserId("bob") to "Bob"), vm.state.value.voterNames)
    }

    @Test
    fun `closing asks first, then closes, and a refusal says why`() = runTest {
        val mediator = ConversationMediator()
        val actions = FakeMessageActions()
        val vm = viewModel(actions, mediator)
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onEvent(PollMessageEvent.CloseTapped)
        settle()
        assertTrue(vm.state.value.isConfirmingClose)
        vm.onEvent(PollMessageEvent.CloseDismissed)
        settle()
        assertEquals(emptyList(), actions.calls)

        actions.result = MessageActionResult.Failed(MessageActionError.NotAllowed)
        vm.onEvent(PollMessageEvent.CloseTapped)
        vm.onEvent(PollMessageEvent.CloseConfirmed)
        settle()
        assertEquals(listOf("close p1"), actions.calls)
        assertEquals("That message can't be changed anymore.", mediator.actionError.value)
    }
}
