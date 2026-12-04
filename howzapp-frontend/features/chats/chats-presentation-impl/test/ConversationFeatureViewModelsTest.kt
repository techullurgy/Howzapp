package com.techullurgy.howzapp.feature.chats.presentation.impl

import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import androidx.lifecycle.SavedStateHandle
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.paging.PagingData
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.MarkMessagesAsReadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationOutboxMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveForPagedMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveUnreadMessagesCountUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.ChatContentViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.toPendingMessageUiItems
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ChatTopBarViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationFeatureViewModelsTest {

    private val conversationId = "conv_1"

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun message(id: String) = MessageUiItem(
        id = id,
        conversationId = conversationId,
        seqNo = 1,
        owner = OwnerMetadata.Person.Other(SenderUi("u2", "Alice", "", null), OwnerMetadata.MessageReadStatus.READ),
        content = TextMessage("Hi"),
        timestamp = Instant.fromEpochMilliseconds(1_000),
        reactions = emptyList(),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false
    )

    // --- Composer ---

    /** Types into the draft the way the text field does, then lets snapshot observers see it. */
    private fun ChatInputViewModel.type(text: String) {
        draft.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun `when text is sent then the draft and reply clear after it is queued with the reply id`() = runTest {
        val sent = mutableListOf<MessageDraft>()
        val send = mock<SendMessageUseCase> {
            everySuspend { invoke(any(), any()) } calls { sent += it.args[1] as MessageDraft; "out_1" }
        }
        val mediator = ConversationMediator()
        val vm = ChatInputViewModel(send, FakeMessageActions().edit, mediator, conversationId, SavedStateHandle())
        val job = launch { vm.state.collect {} }

        mediator.selectReplyTarget(message("msg_7"))
        vm.type("Hello")
        runCurrent()
        assertTrue(vm.state.value.canSendText)

        vm.onSendText()
        runCurrent()

        assertEquals(listOf<MessageDraft>(MessageDraft.Text("Hello", replyTo = "msg_7")), sent)
        assertEquals("", vm.draft.text.toString())
        Snapshot.sendApplyNotifications() // the cleared draft reaches the state's snapshotFlow
        runCurrent()
        assertFalse(vm.state.value.canSendText)
        assertNull(vm.state.value.replyTo)
        job.cancel()
    }

    @Test
    fun `when queueing fails then the draft is kept and an error is shown`() = runTest {
        val send = mock<SendMessageUseCase> {
            everySuspend { invoke(any(), any()) } calls { throw IllegalStateException("disk full") }
        }
        val vm = ChatInputViewModel(send, FakeMessageActions().edit, ConversationMediator(), conversationId, SavedStateHandle())
        val job = launch { vm.state.collect {} }

        vm.type("Hello")
        vm.onSendText()
        runCurrent()

        assertEquals("Hello", vm.draft.text.toString())
        assertNotNull(vm.state.value.error)
        vm.onDismissError()
        runCurrent()
        assertNull(vm.state.value.error)
        job.cancel()
    }

    @Test
    fun `when the draft is blank then nothing is sent`() = runTest {
        val send = mock<SendMessageUseCase>()
        val vm = ChatInputViewModel(send, FakeMessageActions().edit, ConversationMediator(), conversationId, SavedStateHandle())

        vm.type("   ")
        vm.onSendText()
        runCurrent()

        verifySuspend(VerifyMode.not) { send.invoke(any(), any()) }
    }

    // --- Pending messages ---

    private fun outbox(
        id: String,
        timestampMs: Long,
        status: MessageOutboxStatus = MessageOutboxStatus.PENDING,
        uploads: Map<com.techullurgy.howzapp.core.domain.UploadId, MessageUploadStatus> = emptyMap(),
    ) = OutboxMessage(
        id = id,
        conversationId = ConversationId(conversationId),
        batchId = "batch_$id",
        timestamp = Instant.fromEpochMilliseconds(timestampMs),
        payload = OutboxMessageContent(TextMessage(id), uploads),
        status = status
    )

    @Test
    fun `when an earlier message failed then later ones wait newest first`() {
        val items = listOf(
            outbox("o3", 3_000),
            outbox("o1", 1_000),
            outbox("o2", 2_000, status = MessageOutboxStatus.FAILED),
        ).toPendingMessageUiItems()

        assertEquals(listOf("o3", "o2", "o1"), items.map { it.outboxId })
        assertEquals(
            listOf(PendingSendState.WaitingForEarlier, PendingSendState.Failed, PendingSendState.Sending),
            items.map { it.state }
        )
        assertTrue(items.all {
            (it.message.owner as OwnerMetadata.Person.You).deliveryStatus == OwnerMetadata.MessageReceiverStatus.PENDING
        })
    }

    @Test
    fun `when files are uploading then shows their average progress`() {
        val item = listOf(
            outbox(
                "o1", 1_000,
                uploads = mapOf(
                    com.techullurgy.howzapp.core.domain.UploadId("a") to MessageUploadStatus.Uploading(40f),
                    com.techullurgy.howzapp.core.domain.UploadId("b") to MessageUploadStatus.Completed("u"),
                )
            )
        ).toPendingMessageUiItems().single()

        assertEquals(PendingSendState.Uploading(70), item.state)
    }

    // --- Selection & reply ---

    @Test
    fun `when exactly one message is selected then the top bar can reply to it`() = runTest {
        val mediator = ConversationMediator()
        val topBar = ChatTopBarViewModel(
            observeUsersUseCase = FakeObserveUsers(),
            observeConversationUseCase = mock<ObserveConversationUseCase> {
                every { invoke(conversationId) } returns flowOf(Conversation.Direct(conversationId, "u2"))
            },
            observeUserPresenceUseCase = mock<ObserveUserPresenceUseCase> {
                every { invoke(any()) } returns flowOf(UserOnlineStatus.None)
            },
            starMessagesUseCase = FakeMessageActions().star,
            deleteMessagesUseCase = FakeMessageActions().delete,
            deleteMessagesForMeUseCase = FakeMessageActions().deleteForMe,
            mediator = mediator,
            conversationId = conversationId
        )
        val job = launch { topBar.state.collect {} }

        mediator.toggleMessageSelection(message("m1"))
        runCurrent()
        assertTrue(topBar.state.value.canReplyToSelection)

        mediator.toggleMessageSelection(message("m2"))
        runCurrent()
        assertFalse(topBar.state.value.canReplyToSelection)

        mediator.toggleMessageSelection(message("m2"))
        topBar.replyToSelection()
        runCurrent()

        assertEquals("m1", mediator.replyToMessage.value?.id)
        assertFalse(topBar.state.value.isSelectionMode)
        job.cancel()
    }

    // --- Read receipts ---

    @Test
    fun `when newer incoming messages are seen then marks read once per new high point`() = runTest {
        val markRead = mock<MarkMessagesAsReadUseCase> {
            everySuspend { invoke(any(), any()) } returns Unit
        }
        val content = ChatContentViewModel(
            obtainUserFromUserIdUseCase = mock(),
            observeUsersUseCase = FakeObserveUsers(),
            observeConversationUseCase = mock<ObserveConversationUseCase> { every { invoke(conversationId) } returns flowOf(null) },
            observeUnreadMessagesCountUseCase = mock<ObserveUnreadMessagesCountUseCase> {
                every { invoke(conversationId) } returns flowOf(0)
            },
            observeForPagedMessagesUseCase = mock<ObserveForPagedMessagesUseCase> {
                every { invoke(conversationId, any()) } returns flowOf(PagingData.empty())
            },
            getFirstUnreadOffsetUseCase = mock<GetFirstUnreadOffsetUseCase> {
                everySuspend { invoke(conversationId) } returns 0
            },
            resolveMessageOffsetUseCase = mock<ResolveMessageOffsetUseCase>(),
            observeConversationOutboxMessagesUseCase = mock<ObserveConversationOutboxMessagesUseCase> {
                every { invoke(conversationId) } returns flowOf(emptyList())
            },
            markMessagesAsReadUseCase = markRead,
            mediator = ConversationMediator(),
            conversationId = conversationId
        )

        content.onIncomingMessagesSeen(5)
        content.onIncomingMessagesSeen(3) // scrolled back up: nothing new
        content.onIncomingMessagesSeen(9)
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { markRead.invoke(conversationId, 5) }
        verifySuspend(VerifyMode.not) { markRead.invoke(conversationId, 3) }
        verifySuspend(VerifyMode.exactly(1)) { markRead.invoke(conversationId, 9) }
    }
}
