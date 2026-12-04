package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.MessageActionsRepositoryImpl
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MessageActionsRepositoryImplTest {

    private val message = MessageRef("c1", "m7", 7)

    private fun error(result: Result<*>) = (result.exceptionOrNull() as MessageActionException).error

    @Test
    fun `an accepted change fetches the message again`() = runTest {
        val api = mock<ConversationApi> {
            everySuspend { editMessage("c1", "m7", "new") } returns Result.success(Unit)
            everySuspend { starMessage("c1", "m7", true) } returns Result.success(Unit)
            everySuspend { votePoll("c1", "m7", listOf("a")) } returns Result.success(Unit)
            everySuspend { deleteMessage("c1", "m7") } returns Result.success(Unit)
        }
        val conversations = mock<ConversationRepository> {
            everySuspend { refreshMessage("c1", 7) } returns Result.success(Unit)
        }
        val repo = MessageActionsRepositoryImpl(api, conversations)

        assertTrue(repo.edit(message, "new").isSuccess)
        assertTrue(repo.star(message, true).isSuccess)
        assertTrue(repo.votePoll(message, listOf("a")).isSuccess)
        assertTrue(repo.deleteForEveryone(message).isSuccess)
        verifySuspend(VerifyMode.exactly(4)) { conversations.refreshMessage("c1", 7) }
    }

    @Test
    fun `a refused change is not refetched and says why`() = runTest {
        val api = mock<ConversationApi> {
            everySuspend { editMessage(any(), any(), any()) } returns Result.failure(HttpException(403))
            everySuspend { deleteMessage(any(), any()) } returns Result.failure(HttpException(422))
            everySuspend { starMessage(any(), any(), any()) } returns Result.failure(HttpException(400))
            everySuspend { votePoll(any(), any(), any()) } returns Result.failure(IOException("offline"))
        }
        val conversations = mock<ConversationRepository>()
        val repo = MessageActionsRepositoryImpl(api, conversations)

        assertEquals(
            listOf(MessageActionError.NotAllowed, MessageActionError.NotAllowed, MessageActionError.Rejected, MessageActionError.NoConnection),
            listOf(repo.edit(message, "x"), repo.deleteForEveryone(message), repo.star(message, true), repo.votePoll(message, emptyList())).map(::error)
        )
        verifySuspend(VerifyMode.not) { conversations.refreshMessage(any(), any()) }
    }
}
