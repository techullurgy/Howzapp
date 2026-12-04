package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll

import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.settle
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CreatePollViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val sent = mutableListOf<Pair<String, MessageDraft>>()
    private val send = object : SendMessageUseCase {
        override suspend fun invoke(conversationId: String, draft: MessageDraft): String = "o".also { sent += conversationId to draft }
    }

    @Test
    fun `send needs a question and two different options, then queues the poll and closes`() = runTest {
        val vm = CreatePollViewModel(send, FakeMessageActions().find, FakeMessageActions().editPoll, SavedStateHandle(), CreatePollTarget("c1"))
        backgroundScope.launch { vm.state.collect {} }
        val closed = mutableListOf<Unit>()
        backgroundScope.launch { vm.closeEvents.collect { closed += it } }
        settle()
        assertFalse(vm.state.value.canSend)

        vm.question.setTextAndPlaceCursorAtEnd("Lunch?")
        vm.options[0].setTextAndPlaceCursorAtEnd("Pizza")
        vm.options[1].setTextAndPlaceCursorAtEnd("Pizza")
        settle()
        assertFalse(vm.state.value.canSend, "options must differ")

        vm.options[1].setTextAndPlaceCursorAtEnd("Sushi")
        vm.onMultipleAnswersChange(true)
        settle()
        assertTrue(vm.state.value.canSend)
        vm.onSend()
        settle()

        assertEquals<List<Pair<String, MessageDraft>>>(listOf("c1" to MessageDraft.Poll("Lunch?", listOf("Pizza", "Sushi"), multipleAnswers = true)), sent)
        assertEquals(1, closed.size)
    }

    @Test
    fun `there are always 2 to 12 option fields, and what is typed survives a new view model`() = runTest {
        val handle = SavedStateHandle()
        val vm = CreatePollViewModel(send, FakeMessageActions().find, FakeMessageActions().editPoll, handle, CreatePollTarget("c1"))
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onRemoveOption(0)
        assertEquals(2, vm.options.size)
        repeat(15) { vm.onAddOption() }
        settle()
        assertEquals(12, vm.options.size)
        assertFalse(vm.state.value.canAddOption)
        assertTrue(vm.state.value.canRemoveOption)
        vm.onRemoveOption(11)
        assertEquals(11, vm.options.size)
        vm.onMultipleAnswersChange(true)

        val again = CreatePollViewModel(send, FakeMessageActions().find, FakeMessageActions().editPoll, handle, CreatePollTarget("c1"))
        backgroundScope.launch { again.state.collect {} }
        settle()
        assertTrue(again.state.value.multipleAnswers)
    }

    @Test
    fun `editing a poll starts from it, keeps option ids and saves the edit`() = runTest {
        val actions = FakeMessageActions()
        actions.stored = com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage(
            id = com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId("p1"),
            conversationId = com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId("c1"),
            seqNo = 9,
            senderId = com.techullurgy.howzapp.feature.users.domain.api.models.UserId("me"),
            content = com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage(
                "Lunch?",
                listOf(
                    com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption("option_1", "Pizza", emptyList()),
                    com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption("option_2", "Sushi", emptyList()),
                ),
                multipleAnswers = true
            ),
            timestamp = kotlin.time.Instant.fromEpochMilliseconds(0),
            status = null,
        )
        val vm = CreatePollViewModel(send, actions.find, actions.editPoll, SavedStateHandle(), CreatePollTarget("c1", "p1"))
        backgroundScope.launch { vm.state.collect {} }
        val closed = mutableListOf<Unit>()
        backgroundScope.launch { vm.closeEvents.collect { closed += it } }
        settle()

        assertEquals("Lunch?", vm.question.text.toString())
        assertEquals(listOf("Pizza", "Sushi"), vm.options.map { it.text.toString() })
        assertTrue(vm.state.value.isEditing)
        assertTrue(vm.state.value.multipleAnswers)
        vm.onMultipleAnswersChange(false)
        settle()
        assertTrue(vm.state.value.multipleAnswers, "an existing poll keeps it")

        vm.onAddOption()
        vm.options[2].setTextAndPlaceCursorAtEnd("Tacos")
        vm.onRemoveOption(1)
        settle()
        vm.onSend()
        settle()

        assertEquals(listOf("editPoll p1@9 Lunch?: option_1=Pizza, null=Tacos"), actions.calls)
        assertEquals(emptyList(), sent)
        assertEquals(1, closed.size)
    }

    @Test
    fun `a closed or missing poll can't be edited`() = runTest {
        val vm = CreatePollViewModel(send, FakeMessageActions().find, FakeMessageActions().editPoll, SavedStateHandle(), CreatePollTarget("c1", "gone"))
        backgroundScope.launch { vm.state.collect {} }
        settle()

        assertEquals("This poll can't be edited any more.", vm.state.value.error)
        assertFalse(vm.state.value.canSend)
    }
}
