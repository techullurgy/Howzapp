package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

class MessageUpdatesHandlerTaskTest {

    @Test
    fun `when the updated message is stored locally then it is refreshed by its seqNo`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { findMessageInConversation("conv_1", "msg_1") } returns ConversationMessage(
                id = ConversationMessageId("msg_1"),
                conversationId = ConversationId("conv_1"),
                seqNo = 17L,
                senderId = UserId("u1"),
                content = TextMessage("old"),
                timestamp = Instant.fromEpochMilliseconds(1_000),
                status = null
            )
            everySuspend { refreshMessage("conv_1", 17L) } returns Result.success(Unit)
        }

        MessageUpdatesHandlerTask(repo).invoke("conv_1", "msg_1")

        verifySuspend(VerifyMode.exactly(1)) { repo.refreshMessage("conv_1", 17L) }
    }

    @Test
    fun `when the message is not stored locally then the update is dropped`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { findMessageInConversation("conv_1", "msg_1") } returns null
        }

        MessageUpdatesHandlerTask(repo).invoke("conv_1", "msg_1")

        verifySuspend(VerifyMode.not) { repo.refreshMessage(any(), any()) }
    }
}
