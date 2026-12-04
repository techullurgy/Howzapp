package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.repos.impl.ConversationLocalRepositoryImpl
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageReactionDao
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageReactionEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class MessageReactionDataTest {

    private val at = Instant.fromEpochMilliseconds(1_700_000_000_000L)

    private fun localRepository(messageDao: ConversationMessageDao, reactionsDao: PendingMessageReactionDao) =
        ConversationLocalRepositoryImpl(
            conversationDao = mock(),
            messageDao = messageDao,
            outboxDao = mock(),
            uploadsDao = mock(),
            acksDao = mock(),
            reactionsDao = reactionsDao,
            actionsDao = mock(),
            database = mock<Database>()
        )

    @Test
    fun `when reactions are updated then the stored message gets them and a missing message reports false`() = runTest {
        val written = mutableListOf<MessageReactionsStored>()
        val messageDao = mock<ConversationMessageDao> {
            everySuspend { updateReactions(any(), any(), any()) } calls { scope ->
                written += scope.args[2] as MessageReactionsStored
                if (scope.args[1] == "msg_1") 1 else 0
            }
        }
        val local = localRepository(messageDao, mock())

        val reactions = listOf(MessageReaction("❤️", UserId("me"), at))
        assertTrue(local.updateMessageReactions("conv_1", "msg_1", reactions))
        assertFalse(local.updateMessageReactions("conv_1", "missing", reactions))

        assertEquals(MessageReactionsStored(listOf(MessageReactionStored("❤️", "me", at))), written.first())
    }

    @Test
    fun `when a reaction change is queued then it is stored and read back unchanged`() = runTest {
        val saved = mutableListOf<PendingMessageReactionEntity>()
        val reactionsDao = mock<PendingMessageReactionDao> {
            everySuspend { upsert(any()) } calls { saved += it.args[0] as PendingMessageReactionEntity }
            every { observeIncomplete() } calls { flowOf(saved.toList()) }
        }
        val local = localRepository(mock(), reactionsDao)
        val change = PendingMessageReaction("r1", "conv_1", "msg_1", emoji = null, createdAt = at)

        local.savePendingReaction(change)

        assertEquals(listOf(change), local.observeIncompletePendingReactions().first())
    }
}
