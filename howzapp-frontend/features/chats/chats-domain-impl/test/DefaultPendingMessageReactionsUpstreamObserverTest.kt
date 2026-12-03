package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultPendingMessageReactionsUpstreamObserverTest {

    private fun change(id: String, emoji: String?) = PendingMessageReaction(
        id = id,
        conversationId = "conv_1",
        messageId = "msg_1",
        emoji = emoji,
        createdAt = Instant.fromEpochMilliseconds(1_000L)
    )

    @Test
    fun `when connected then queued reaction changes are sent in order and the accepted ones marked done`() = runTest {
        val observerScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val sent = mutableListOf<String>()
        val repo = mock<ConversationRepository> {
            every { findIncompletedPendingMessageReactions() } returns MutableStateFlow(
                listOf(change("r1", "❤️"), change("r2", null))
            )
            everySuspend { sendPendingMessageReaction(any()) } calls {
                val reaction = it.args[0] as PendingMessageReaction
                sent += reaction.id
                if (reaction.id == "r1") Result.success(Unit) else Result.failure(IllegalStateException("offline"))
            }
            everySuspend { markPendingMessageReactionAsComplete(any()) } returns Unit
        }
        val syncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        }

        DefaultPendingMessageReactionsUpstreamObserver(observerScope, repo, syncManager).observe()
        runCurrent()

        assertEquals(listOf("r1", "r2"), sent)
        verifySuspend(VerifyMode.exactly(1)) { repo.markPendingMessageReactionAsComplete("r1") }
        verifySuspend(VerifyMode.not) { repo.markPendingMessageReactionAsComplete("r2") }
        observerScope.cancel()
    }

    @Test
    fun `when not connected then nothing is sent`() = runTest {
        val observerScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = mock<ConversationRepository> {
            every { findIncompletedPendingMessageReactions() } returns MutableStateFlow(listOf(change("r1", "❤️")))
        }
        val syncManager = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
        }

        DefaultPendingMessageReactionsUpstreamObserver(observerScope, repo, syncManager).observe()
        runCurrent()

        verifySuspend(VerifyMode.not) { repo.sendPendingMessageReaction(any()) }
        observerScope.cancel()
    }
}
