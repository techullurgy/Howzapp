package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ToggleMessageReactionUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReactionEmojis
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.RetryFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNull
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MessageInteractionsViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val retry = mock<RetryFailedOutboxMessageUseCase> { everySuspend { invoke(any()) } returns true }
    private val delete = mock<DeleteFailedOutboxMessageUseCase> { everySuspend { invoke(any()) } returns true }
    private val liked = mutableListOf<Pair<String, String>>()
    private val toggleReaction = object : ToggleMessageReactionUseCase {
        override suspend fun invoke(conversationId: String, messageId: String, emoji: String): String? {
            liked += messageId to emoji
            return emoji
        }
    }
    private val mediator = ConversationMediator()
    private val viewModel = MessageInteractionsViewModel(retry, delete, toggleReaction, mediator)

    private fun message(id: String, deleted: Boolean = false) = MessageUiItem(
        id = id,
        conversationId = "conv_1",
        seqNo = 1L,
        owner = OwnerMetadata.Person.Other(SenderUi("u1", "Alice", "", null), OwnerMetadata.MessageReadStatus.READ),
        content = TextMessage("Hello"),
        timestamp = Instant.fromEpochMilliseconds(1_000L),
        reactions = emptyList(),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = deleted
    )

    @Test
    fun `when a message is double-tapped then the user's like on it is toggled`() = runTest {
        viewModel.onEvent(MessageEvent.DoubleTapped(message("m1")))
        runCurrent()

        assertEquals(listOf("m1" to MessageReactionEmojis.LIKE), liked)
    }

    @Test
    fun `when an unsent or deleted message is double-tapped then nothing is liked`() = runTest {
        viewModel.onEvent(MessageEvent.DoubleTapped(message("outbox_1")))
        viewModel.onEvent(MessageEvent.DoubleTapped(message("m1", deleted = true)))
        runCurrent()

        assertEquals(emptyList(), liked)
    }

    @Test
    fun `when messages are being selected then a double tap toggles selection instead of liking`() = runTest {
        viewModel.onEvent(MessageEvent.LongPressed(message("m1")))
        viewModel.onEvent(MessageEvent.DoubleTapped(message("m2")))
        runCurrent()

        assertEquals(setOf("m1", "m2"), viewModel.selectedMessageIds.value)
        assertEquals(emptyList(), liked)
    }

    @Test
    fun `when nothing is selected then a tap does not select`() {
        viewModel.onEvent(MessageEvent.Tapped(message("m1")))

        assertEquals(emptySet(), viewModel.selectedMessageIds.value)
    }

    @Test
    fun `when a message is long-pressed then it is selected and taps toggle selection`() {
        viewModel.onEvent(MessageEvent.LongPressed(message("m1")))
        assertEquals(setOf("m1"), viewModel.selectedMessageIds.value)

        viewModel.onEvent(MessageEvent.Tapped(message("m2")))
        assertEquals(setOf("m1", "m2"), viewModel.selectedMessageIds.value)

        viewModel.onEvent(MessageEvent.Tapped(message("m1")))
        viewModel.onEvent(MessageEvent.Tapped(message("m2")))
        assertEquals(emptySet(), viewModel.selectedMessageIds.value)
    }

    @Test
    fun `when a message is swiped then it becomes the reply target`() {
        assertNull(mediator.replyToMessage.value)

        viewModel.onEvent(MessageEvent.SwipedToReply(message("m1")))

        assertEquals("m1", mediator.replyToMessage.value?.id)
    }

    @Test
    fun `when a reply quote is clicked then the list is asked to jump to the original`() = runTest {
        val requested = mutableListOf<String>()
        val job = launch { mediator.scrollToMessageEvents.collect { requested += it } }
        runCurrent()

        viewModel.onEvent(MessageEvent.ReplyQuoteClicked("m0"))
        runCurrent()

        assertEquals(listOf("m0"), requested)
        job.cancel()
    }

    @Test
    fun `when retry or delete is clicked on an unsent message then its outbox entry is acted on`() = runTest {
        viewModel.onEvent(MessageEvent.RetryPendingClicked("o1"))
        viewModel.onEvent(MessageEvent.DeletePendingClicked("o2"))
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { retry.invoke("o1") }
        verifySuspend(VerifyMode.exactly(1)) { delete.invoke("o2") }
    }
}
