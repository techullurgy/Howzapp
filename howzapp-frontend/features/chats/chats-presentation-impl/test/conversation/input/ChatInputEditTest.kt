package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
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
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ChatInputEditTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val mine = ChatPreview.message(TextMessage("On my way"), ChatPreview.you(), id = "m1")
    private val sent = mutableListOf<MessageDraft>()
    private val send = object : SendMessageUseCase {
        override suspend fun invoke(conversationId: String, draft: MessageDraft): String = "o".also { sent += draft }
    }

    @Test
    fun `editing fills the draft, saving edits instead of sending and ends editing`() = runTest {
        val mediator = ConversationMediator()
        val actions = FakeMessageActions()
        val vm = ChatInputViewModel(send, actions.edit, mediator, "c1", SavedStateHandle())
        backgroundScope.launch { vm.state.collect {} }
        settle()

        mediator.selectEditTarget(mine)
        settle()
        assertEquals("On my way", vm.draft.text.toString())
        assertEquals(EditingMessage(mine.conversationId, "m1", mine.seqNo, "On my way"), vm.state.value.editing)

        vm.draft.setTextAndPlaceCursorAtEnd("On my way, 10 minutes")
        settle()
        vm.onSendText()
        settle()

        assertEquals(listOf("edit m1 On my way, 10 minutes"), actions.calls)
        assertEquals(emptyList(), sent)
        assertNull(vm.state.value.editing)
        assertEquals("", vm.draft.text.toString())
    }

    @Test
    fun `an unchanged edit just stops editing, a failed one keeps the text and says why`() = runTest {
        val mediator = ConversationMediator()
        val actions = FakeMessageActions(MessageActionResult.Failed(MessageActionError.NotAllowed))
        val vm = ChatInputViewModel(send, actions.edit, mediator, "c1", SavedStateHandle())
        backgroundScope.launch { vm.state.collect {} }

        mediator.selectEditTarget(mine)
        settle()
        vm.onSendText()
        settle()
        assertEquals(emptyList(), actions.calls)
        assertNull(vm.state.value.editing)

        mediator.selectEditTarget(mine)
        settle()
        vm.draft.setTextAndPlaceCursorAtEnd("Changed")
        settle()
        vm.onSendText()
        settle()
        assertEquals("That message can't be changed anymore.", vm.state.value.error)
        assertEquals("Changed", vm.draft.text.toString())
        assertEquals(EditingMessage(mine.conversationId, "m1", mine.seqNo, "On my way"), vm.state.value.editing)

        vm.onCancelEdit()
        settle()
        assertNull(vm.state.value.editing)
        assertEquals("", vm.draft.text.toString())
    }

    @Test
    fun `the attach menu's poll asks the screen to open the composer`() = runTest {
        val mediator = ConversationMediator()
        val requests = mutableListOf<ConversationNavigationRequest>()
        backgroundScope.launch { mediator.navigationRequests.collect { requests += it } }
        settle()
        val vm = ChatInputViewModel(send, FakeMessageActions().edit, mediator, "c1", SavedStateHandle())

        vm.onCreatePoll()
        settle()

        assertEquals(listOf<ConversationNavigationRequest>(ConversationNavigationRequest.OpenCreatePoll), requests)
    }

    @Test
    fun `an edit interrupted by process death comes back as an edit`() = runTest {
        val handle = SavedStateHandle()
        val mediator = ConversationMediator()
        val first = ChatInputViewModel(send, FakeMessageActions().edit, mediator, "c1", handle)
        backgroundScope.launch { first.state.collect {} }
        mediator.selectEditTarget(mine)
        settle()
        first.draft.setTextAndPlaceCursorAtEnd("On my way, 5 minutes")
        settle()

        val actions = FakeMessageActions()
        val restored = ChatInputViewModel(send, actions.edit, ConversationMediator(), "c1", handle)
        backgroundScope.launch { restored.state.collect {} }
        settle()

        assertEquals("m1", restored.state.value.editing?.messageId)
        // In the app the draft text comes back with the saved state too; here it is typed again.
        restored.draft.setTextAndPlaceCursorAtEnd("On my way, 5 minutes")
        settle()
        restored.onSendText()
        settle()
        assertEquals(listOf("edit m1 On my way, 5 minutes"), actions.calls)
        assertEquals(emptyList(), sent)
    }
}
