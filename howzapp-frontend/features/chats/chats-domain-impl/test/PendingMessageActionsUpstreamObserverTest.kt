package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MessageActionsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class PendingMessageActionsUpstreamObserverTest {

    private fun action(id: String, kind: PendingMessageActionKind, vararg options: String) =
        PendingMessageAction(MessageRef("c1", id, id.removePrefix("m").toLong()), kind, options.toList(), Instant.fromEpochMilliseconds(1))

    private class Server(private val answers: Map<String, MessageActionError?>) : MessageActionsRepository {
        val sent = mutableListOf<String>()
        private fun answer(call: String, m: MessageRef): Result<Unit> {
            sent += "$call ${m.messageId}"
            return answers[m.messageId]?.let { Result.failure(MessageActionException(it)) } ?: Result.success(Unit)
        }
        override suspend fun edit(message: MessageRef, text: String) = error("not queued")
        override suspend fun deleteForEveryone(message: MessageRef) = error("not queued")
        override suspend fun star(message: MessageRef, starred: Boolean) = answer(if (starred) "star" else "unstar", message)
        override suspend fun votePoll(message: MessageRef, optionIds: List<String>) = answer("vote$optionIds", message)
        override suspend fun deleteForMe(message: MessageRef) = answer("hide", message)
        override suspend fun closePoll(message: MessageRef) = error("not queued")
        override suspend fun editPoll(message: MessageRef, question: String, options: List<PollOptionEdit>) = error("not queued")
    }

    @Test
    fun `sends in order, drops refused ones and refetches them, stops at a lost connection`() = runTest {
        val completed = mutableListOf<String>()
        val refreshed = mutableListOf<Long>()
        val repo = mock<ConversationRepository> {
            everySuspend { completePendingMessageAction(any()) } calls { completed += (it.args[0] as PendingMessageAction).key }
            everySuspend { refreshMessage(any(), any()) } calls { refreshed += it.args[1] as Long; Result.success(Unit) }
        }
        val server = Server(mapOf("m2" to MessageActionError.NotAllowed, "m4" to MessageActionError.NoConnection))
        val observer = DefaultPendingMessageActionsUpstreamObserver(this, repo, server, mock<ChatSyncManager>())

        observer.sendAll(
            listOf(
                action("m1", PendingMessageActionKind.Star),
                action("m2", PendingMessageActionKind.Vote, "a"),
                action("m3", PendingMessageActionKind.Hide),
                action("m4", PendingMessageActionKind.Unstar),
                action("m5", PendingMessageActionKind.Star),
            )
        )

        assertEquals(listOf("star m1", "vote[a] m2", "hide m3", "unstar m4"), server.sent)
        assertEquals(listOf("m1|star", "m2|vote", "m3|hide"), completed)
        assertEquals(listOf(2L), refreshed)
    }
}
