package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultPendingMessageAcksUpstreamObserverTest {

    private fun ack(id: String, type: MessageAcks = MessageAcks.DeliveryReceipt) = PendingMessageAcks(
        id = id,
        conversationId = "conv_1",
        messageId = "msg_1",
        ack = type
    )

    @Test
    fun `when connected and pending acks arrive then sends each ack and marks complete`() = runTest {
        val observerScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val acksFlow = MutableStateFlow(
            listOf(ack("ack_1", MessageAcks.DeliveryReceipt), ack("ack_2", MessageAcks.ReadReceipt))
        )
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)

        val repo = mock<ConversationRepository> {
            every { findIncompletedPendingMessageAcks() } returns acksFlow
            everySuspend { sendPendingMessageAck(any()) } returns Result.success(Unit)
            everySuspend { markPendingMessageAckAsComplete(any()) } returns Unit
        }
        val syncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultPendingMessageAcksUpstreamObserver(observerScope, repo, syncManager).observe()
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { repo.sendPendingMessageAck(ack("ack_1", MessageAcks.DeliveryReceipt)) }
        verifySuspend(VerifyMode.exactly(1)) { repo.markPendingMessageAckAsComplete("ack_1") }
        verifySuspend(VerifyMode.exactly(1)) { repo.sendPendingMessageAck(ack("ack_2", MessageAcks.ReadReceipt)) }
        verifySuspend(VerifyMode.exactly(1)) { repo.markPendingMessageAckAsComplete("ack_2") }

        observerScope.cancel()
    }

    @Test
    fun `when sendPendingMessageAck fails then does not mark ack complete`() = runTest {
        val observerScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val acksFlow = MutableStateFlow(listOf(ack("ack_1")))
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)

        val repo = mock<ConversationRepository> {
            every { findIncompletedPendingMessageAcks() } returns acksFlow
            everySuspend { sendPendingMessageAck(any()) } returns Result.failure(RuntimeException("Network error"))
        }
        val syncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultPendingMessageAcksUpstreamObserver(observerScope, repo, syncManager).observe()
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { repo.sendPendingMessageAck(ack("ack_1")) }
        verifySuspend(VerifyMode.not) { repo.markPendingMessageAckAsComplete(any()) }

        observerScope.cancel()
    }

    @Test
    fun `when disconnected then does not send pending acks until connected`() = runTest {
        val observerScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val acksFlow = MutableStateFlow(listOf(ack("ack_1")))
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)

        val repo = mock<ConversationRepository> {
            every { findIncompletedPendingMessageAcks() } returns acksFlow
            everySuspend { sendPendingMessageAck(any()) } returns Result.success(Unit)
            everySuspend { markPendingMessageAckAsComplete(any()) } returns Unit
        }
        val syncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultPendingMessageAcksUpstreamObserver(observerScope, repo, syncManager).observe()
        runCurrent()

        verifySuspend(VerifyMode.not) { repo.sendPendingMessageAck(any()) }

        connectionState.value = AppConnectionState.Connected
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { repo.sendPendingMessageAck(ack("ack_1")) }
        verifySuspend(VerifyMode.exactly(1)) { repo.markPendingMessageAckAsComplete("ack_1") }

        observerScope.cancel()
    }
}
