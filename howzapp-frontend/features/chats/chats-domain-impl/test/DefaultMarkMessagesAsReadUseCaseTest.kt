package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DefaultMarkMessagesAsReadUseCaseTest {

    private fun message(id: String, seqNo: Long) = ConversationMessage(
        id = ConversationMessageId(id),
        conversationId = ConversationId("conv_1"),
        seqNo = seqNo,
        senderId = UserId("peer"),
        content = TextMessage(id),
        timestamp = Instant.fromEpochMilliseconds(seqNo),
        status = null,
        isRead = false
    )

    @Test
    fun `when messages become read then queues one read receipt per newly read message`() = runTest {
        val saved = mutableListOf<PendingMessageAcks>()
        val repo = mock<ConversationRepository> {
            everySuspend { markMessagesAsRead("conv_1", 12L) } returns listOf(message("m10", 10), message("m12", 12))
            everySuspend { isPendingAckAvailable("conv_1", "m10", MessageAcks.ReadReceipt) } returns false
            // m12's receipt was queued before (e.g. the server asked for it).
            everySuspend { isPendingAckAvailable("conv_1", "m12", MessageAcks.ReadReceipt) } returns true
            everySuspend { savePendingMessageAck(any()) } calls { saved += it.args[0] as PendingMessageAcks }
        }

        var n = 0
        DefaultMarkMessagesAsReadUseCase(repo) { "ack_${++n}" }("conv_1", upToSeqNo = 12L)

        assertEquals(
            listOf(PendingMessageAcks("ack_1", "conv_1", "m10", MessageAcks.ReadReceipt)),
            saved
        )
    }
}
