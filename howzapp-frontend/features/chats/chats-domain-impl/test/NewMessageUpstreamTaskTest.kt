package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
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
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class NewMessageUpstreamTaskTest {

    private val entry = MessageOutboxEntry(
        id = "out_1",
        conversationId = "conv_1",
        batchId = "batch_1",
        timestamp = Instant.fromEpochMilliseconds(1000L),
        payload = TextMessage("Hello"),
        status = MessageOutboxStatus.READY,
        updateTime = Instant.fromEpochMilliseconds(1000L)
    )

    @Test
    fun `when sendMessage succeeds then saves returned message locally`() = runTest {
        val sentMessage = ConversationMessage(
            id = ConversationMessageId("msg_1"),
            conversationId = ConversationId("conv_1"),
            seqNo = 10L,
            senderId = UserId("u1"),
            content = TextMessage("Hello"),
            timestamp = Instant.fromEpochMilliseconds(1000L),
            status = MessageDeliveryStatus.SENT
        )

        val repo = mock<ConversationRepository> {
            everySuspend { sendMessage("conv_1", "batch_1", TextMessage("Hello")) } returns Result.success(sentMessage)
            everySuspend { saveMessages(listOf(sentMessage)) } returns Unit
        }

        NewMessageUpstreamTask(repo).invoke(entry)

        verifySuspend(VerifyMode.exactly(1)) { repo.saveMessages(listOf(sentMessage)) }
    }

    @Test
    fun `when sendMessage fails then throws and does not save message`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend {
                sendMessage("conv_1", "batch_1", TextMessage("Hello"))
            } returns Result.failure(RuntimeException("Send failed"))
        }

        assertFailsWith<RuntimeException> {
            NewMessageUpstreamTask(repo).invoke(entry)
        }

        verifySuspend(VerifyMode.not) { repo.saveMessages(any()) }
    }
}
