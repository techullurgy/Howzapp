package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.events.ChatEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import com.techullurgy.howzapp.feature.chats.domain.impl.FakeUserLookup
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultConversationSyncTriggerObserverTest {

    private fun fakeMessage(id: String) = ConversationMessage(
        id = ConversationMessageId(id),
        conversationId = ConversationId("conv_1"),
        seqNo = 1L,
        senderId = UserId("other"),
        content = TextMessage("Hi"),
        timestamp = Instant.fromEpochMilliseconds(1000L),
        status = MessageDeliveryStatus.DELIVERED
    )

    @Test
    fun `when connected then triggers catch up sync automatically`() = runTest {
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
        val eventsFlow = MutableSharedFlow<ChatEvent.Incoming>()

        val chatSyncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
            every { events } returns eventsFlow
        }
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1"))
            everySuspend { findConversation("conv_1") } returns Conversation.Direct("conv_1", "peer_1")
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 5L
            everySuspend { syncConversationFromServer("conv_1", 5L) } returns Result.success(emptyList())
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask> {
            everySuspend { invoke(any(), any()) } returns Unit
        }

        val observer = DefaultConversationSyncTriggerObserver(
            scope = backgroundScope,
            conversationRepository = repo,
            chatSyncManager = chatSyncManager,
            saveMessagesToLocalDatabaseTask = saveTask,
            resolveUsersUseCase = FakeUserLookup()
        )

        observer.observe()
        runCurrent()
        verifySuspend(VerifyMode.not) { repo.syncHandshake() }

        connectionState.value = AppConnectionState.Connected
        runCurrent()
        verifySuspend(VerifyMode.exactly(1)) { repo.syncHandshake() }
    }

    @Test
    fun `when ReceivedRequiredEvent arrives then queues delivery receipt with deterministic id`() = runTest {
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
        val eventsFlow = MutableSharedFlow<ChatEvent.Incoming>()

        val chatSyncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
            every { events } returns eventsFlow
        }
        val savedAcks = mutableListOf<PendingMessageAcks>()
        val repo = mock<ConversationRepository> {
            everySuspend { findMessageInConversation("conv_1", "msg_9") } returns fakeMessage("msg_9")
            everySuspend { isPendingAckAvailable("conv_1", "msg_9", MessageAcks.DeliveryReceipt) } returns false
            everySuspend { savePendingMessageAck(any()) } calls { scope ->
                savedAcks.add(scope.args[0] as PendingMessageAcks)
            }
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        val observer = DefaultConversationSyncTriggerObserver(
            scope = backgroundScope,
            conversationRepository = repo,
            chatSyncManager = chatSyncManager,
            saveMessagesToLocalDatabaseTask = saveTask,
            resolveUsersUseCase = FakeUserLookup()
        )

        observer.observe()
        runCurrent()

        eventsFlow.emit(
            ChatEvent.Incoming.ReceivedRequiredEvent(
                conversationId = "conv_1",
                messageId = "msg_9",
                timestamp = Instant.fromEpochMilliseconds(1234L)
            )
        )
        runCurrent()

        assertEquals(1, savedAcks.size)
        assertEquals("conv_1", savedAcks[0].conversationId)
        assertEquals("msg_9", savedAcks[0].messageId)
        assertEquals(MessageAcks.DeliveryReceipt, savedAcks[0].ack)
    }

    @Test
    fun `when ReadRequiredEvent arrives then queues read receipt with deterministic id`() = runTest {
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
        val eventsFlow = MutableSharedFlow<ChatEvent.Incoming>()

        val chatSyncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
            every { events } returns eventsFlow
        }
        val savedAcks = mutableListOf<PendingMessageAcks>()
        val repo = mock<ConversationRepository> {
            everySuspend { findMessageInConversation("conv_1", "msg_10") } returns fakeMessage("msg_10")
            everySuspend { isPendingAckAvailable("conv_1", "msg_10", MessageAcks.ReadReceipt) } returns false
            everySuspend { savePendingMessageAck(any()) } calls { scope ->
                savedAcks.add(scope.args[0] as PendingMessageAcks)
            }
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        val observer = DefaultConversationSyncTriggerObserver(
            scope = backgroundScope,
            conversationRepository = repo,
            chatSyncManager = chatSyncManager,
            saveMessagesToLocalDatabaseTask = saveTask,
            resolveUsersUseCase = FakeUserLookup()
        )

        observer.observe()
        runCurrent()

        eventsFlow.emit(
            ChatEvent.Incoming.ReadRequiredEvent(
                conversationId = "conv_1",
                messageId = "msg_10",
                timestamp = Instant.fromEpochMilliseconds(5678L)
            )
        )
        runCurrent()

        assertEquals(1, savedAcks.size)
        assertEquals("conv_1", savedAcks[0].conversationId)
        assertEquals("msg_10", savedAcks[0].messageId)
        assertEquals(MessageAcks.ReadReceipt, savedAcks[0].ack)
    }

    @Test
    fun `when SyncTriggerEvent arrives then syncs conversations and saves messages`() = runTest {
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
        val eventsFlow = MutableSharedFlow<ChatEvent.Incoming>()

        val chatSyncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
            every { events } returns eventsFlow
        }
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1"))
            everySuspend { findConversation("conv_1") } returns Conversation.Direct("conv_1", "peer_1")
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 10L
            everySuspend { syncConversationFromServer("conv_1", 10L) } returns Result.success(emptyList())
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask> {
            everySuspend { invoke(any(), any()) } returns Unit
        }

        val observer = DefaultConversationSyncTriggerObserver(
            scope = backgroundScope,
            conversationRepository = repo,
            chatSyncManager = chatSyncManager,
            saveMessagesToLocalDatabaseTask = saveTask,
            resolveUsersUseCase = FakeUserLookup()
        )

        observer.observe()
        runCurrent()

        eventsFlow.emit(ChatEvent.Incoming.SyncTriggerEvent)
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { repo.syncHandshake() }
        verifySuspend(VerifyMode.exactly(1)) { repo.syncConversationFromServer("conv_1", 10L) }
    }
}
