package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageAction
import com.techullurgy.howzapp.feature.chats.data.mappers.toEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageTimeLimits
import com.techullurgy.howzapp.common.dto.MessageLimits
import com.techullurgy.howzapp.common.dto.PollOptionDto
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.ParticipantInfo
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageAcks
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageAcksStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageContent
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageContentDto
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageContentStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageUploadStatus
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageUploadStatusStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toOutboxEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toOutboxMessage
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationRepositoryImpl
import com.techullurgy.howzapp.feature.chats.data.repos.impl.ConversationLocalRepositoryImpl
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageOutboxDao
import com.techullurgy.howzapp.feature.chats.db.dao.MessageUploadsDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageAcksDao
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored
import com.techullurgy.howzapp.feature.chats.db.relations.OutboxMessageRelation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactCard
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class DataMappersAndLocalRepositoryTest {

    private val media = Media(MediaId("m1"), "https://cdn/m1", "https://cdn/t1", "image/jpeg", 1_024, 640, 480)

    /** One of every content type, so every mapper branch runs. */
    private val everyContent: List<MessageContent> = listOf(
        TextMessage("hi"),
        ImageMessage(listOf(media, media.copy(id = MediaId("m2"))), caption = "album"),
        VideoMessage(media, caption = null, durationSeconds = 9),
        VoiceMessage(media, durationSeconds = 4, waveForm = listOf(1, 2, 3)),
        AudioMessage(media, title = "Song", artist = null, durationSeconds = 120),
        DocumentMessage(media, fileName = "a.pdf", fileSize = 10, mimeType = "application/pdf"),
        GifMessage(media),
        StickerMessage(media, animated = true),
        LocationMessage(1.5, 2.5, address = "Somewhere", liveDurationSeconds = 60),
        ContactMessage(ContactCard("Bob", "+1", "Acme")),
        PollMessage("Q?", listOf(PollOption("o1", "Yes", listOf(UserId("u1")))), multipleAnswers = true),
        CallMessage(CallType.MISSED_VIDEO, 0),
        SystemMessage(SystemEvent.UserJoined(UserId("u1"))),
        SystemMessage(SystemEvent.UserLeft(UserId("u1"))),
        SystemMessage(SystemEvent.AdminPromoted(UserId("u1"))),
        SystemMessage(SystemEvent.AdminRemoved(UserId("u1"))),
        SystemMessage(SystemEvent.GroupNameChanged("a", "b")),
        SystemMessage(SystemEvent.GroupIconChanged("https://cdn/icon")),
    )

    // --- Mappers ---

    @Test
    fun `when content goes to the server and back then every type is unchanged`() {
        everyContent.forEach { content ->
            assertEquals(content, content.toMessageContentDto().toMessageContent(), "$content")
        }
    }

    @Test
    fun `when content is stored and read back then every type is unchanged`() {
        everyContent.forEach { content ->
            assertEquals(content, content.toMessageContentStored().toMessageContent(), "$content")
        }
    }

    @Test
    fun `when a message is stored and read back then all fields survive`() {
        val message = ConversationMessage(
            id = ConversationMessageId("msg_1"),
            conversationId = ConversationId("conv_1"),
            seqNo = 7,
            senderId = UserId("u1"),
            content = TextMessage("hi"),
            timestamp = Instant.fromEpochMilliseconds(1_000),
            status = MessageDeliveryStatus.READ,
            replyTo = ConversationMessageId("msg_0"),
            edited = true,
            isRead = false
        )

        assertEquals(message, message.toConversationMessageEntity().toConversationMessage())
    }

    @Test
    fun `when an outbox entry is stored and read back then batch status and reply survive`() {
        MessageOutboxStatus.entries.forEach { status ->
            val entry = MessageOutboxEntry(
                id = "o1",
                conversationId = "conv_1",
                batchId = "b1",
                timestamp = Instant.fromEpochMilliseconds(1_000),
                payload = TextMessage("hi"),
                status = status,
                updateTime = Instant.fromEpochMilliseconds(2_000),
                replyTo = "msg_9"
            )
            assertEquals(entry, entry.toOutboxEntity(updateTime = entry.updateTime).toMessageOutboxEntry())
        }
    }

    @Test
    fun `when upload statuses and acks are stored then they map both ways`() {
        listOf(
            MessageUploadStatus.Initiated,
            MessageUploadStatus.Uploading(12f),
            MessageUploadStatus.Completed("https://cdn/x"),
            MessageUploadStatus.Cancelled,
            MessageUploadStatus.Failed,
        ).forEach { assertEquals(it, it.toMessageUploadStatusStored().toMessageUploadStatus()) }

        MessageAcks.entries.forEach { assertEquals(it, it.toMessageAcksStored().toMessageAcks()) }
    }

    @Test
    fun `when an outbox relation maps for the UI then only started uploads report a status`() {
        val relation = OutboxMessageRelation(
            outbox = ConversationMessageOutboxEntity(
                id = "o1",
                conversationId = "conv_1",
                batchId = "b1",
                timestamp = Instant.fromEpochMilliseconds(1_000),
                payload = ImageMessage(listOf(media), null).toMessageContentStored(),
                status = MessageOutboxStatusStored.FAILED,
                replyTo = "msg_3"
            ),
            upload = listOf(
                MessageUploadsEntity("up_1", "conv_1", "b1", "content://1", MessageUploadStatusStored.Uploading(50f)),
                MessageUploadsEntity("up_2", "conv_1", "b1", "content://2", status = null),
            )
        )

        val outbox = relation.toOutboxMessage()

        assertEquals("o1", outbox.id)
        assertEquals("b1", outbox.batchId)
        assertEquals(MessageOutboxStatus.FAILED, outbox.status)
        assertEquals("msg_3", outbox.replyTo)
        assertEquals(listOf("up_1"), outbox.payload.uploadStatuses.keys.map { it.uploadId })
    }

    // --- Local repository ---

    private object PassThroughDatabase : Database {
        var transactions = 0
        override suspend fun <R> withWriteTransaction(block: suspend () -> R): R { transactions++; return block() }
        override suspend fun <R> withReadTransaction(block: suspend () -> R): R = block()
        override suspend fun clearAll() = Unit
    }

    @Test
    fun `a message hidden for me removes the stored copy instead of being saved`() = runTest {
        val deleted = mutableListOf<List<String>>()
        val upserted = mutableListOf<List<ConversationMessageEntity>>()
        val messageDao = mock<ConversationMessageDao> {
            @Suppress("UNCHECKED_CAST")
            everySuspend { deleteMessages(any(), any()) } calls { deleted += it.args[1] as List<String> }
            @Suppress("UNCHECKED_CAST")
            everySuspend { upsertAll(any()) } calls { upserted += it.args[0] as List<ConversationMessageEntity> }
        }
        val local = ConversationLocalRepositoryImpl(mock(), messageDao, mock(), mock(), mock(), mock(), mock(), PassThroughDatabase)
        fun message(id: String, hidden: Boolean) = ConversationMessage(
            id = ConversationMessageId(id), conversationId = ConversationId("conv_1"), seqNo = 1, senderId = UserId("u"),
            content = TextMessage(if (hidden) "" else "hi"), timestamp = Instant.fromEpochMilliseconds(1), status = null, hiddenForMe = hidden,
        )

        local.saveMessages(listOf(message("m1", hidden = true), message("m2", hidden = false)))

        assertEquals(listOf(listOf("m1")), deleted)
        assertEquals(listOf("m2"), upserted.single().map { it.id })
    }

    @Test
    fun `closed polls and hidden messages map from the server, pending changes round-trip, limits match the server's`() {
        val dto = MessageDto(
            messageId = "m1", conversationId = "c1", seqNo = 1, senderId = "u",
            content = MessageContentDto.PollMessageDto("Q", listOf(PollOptionDto("a", "A", listOf("u"))), false, closed = true),
            timestamp = 1, reactions = emptyList(), replyTo = null, forwarded = false, edited = false, starred = false,
            deleted = false, status = null, isRead = null, hiddenForMe = true,
        )
        val message = dto.toConversationMessage()
        assertTrue((message.content as PollMessage).closed)
        assertTrue(message.hiddenForMe)
        assertTrue((message.toConversationMessageEntity().toConversationMessage().content as PollMessage).closed)

        val action = PendingMessageAction(MessageRef("c1", "m1", 4), PendingMessageActionKind.Vote, listOf("a", "b"), Instant.fromEpochMilliseconds(7))
        assertEquals(action, action.toEntity().toPendingMessageAction())
        val none = action.copy(optionIds = emptyList())
        assertEquals(none, none.toEntity().toPendingMessageAction())

        assertEquals(MessageLimits.EDIT_WINDOW_MILLIS, MessageTimeLimits.EDIT_WINDOW.inWholeMilliseconds)
        assertEquals(MessageLimits.DELETE_FOR_EVERYONE_WINDOW_MILLIS, MessageTimeLimits.DELETE_FOR_EVERYONE_WINDOW.inWholeMilliseconds)
    }

    @Test
    fun `when a group is saved then members who left are removed`() = runTest {
        val removedFrom = mutableListOf<Pair<String, List<String>>>()
        val dao = mock<ConversationDao> {
            everySuspend { upsertConversation(any()) } returns Unit
            everySuspend { upsertGroupConversation(any()) } returns Unit
            everySuspend { upsertGroupParticipants(any()) } returns Unit
            @Suppress("UNCHECKED_CAST")
            everySuspend { deleteGroupParticipantsNotIn(any(), any()) } calls {
                removedFrom += (it.args[0] as String) to (it.args[1] as List<String>)
            }
        }
        val local = ConversationLocalRepositoryImpl(
            conversationDao = dao,
            messageDao = mock<ConversationMessageDao>(),
            outboxDao = mock<ConversationMessageOutboxDao>(),
            uploadsDao = mock<MessageUploadsDao>(),
            acksDao = mock<PendingMessageAcksDao>(),
            reactionsDao = mock(),
            actionsDao = mock(),
            database = PassThroughDatabase
        )
        val joined = Instant.fromEpochMilliseconds(0)

        local.saveConversation(
            Conversation.Group(
                conversationId = "group_1", title = "Trip", avatarUrl = null, createdAt = joined,
                participants = listOf(
                    ParticipantInfo("ann", joined, GroupParticipantType.ADMIN),
                    ParticipantInfo("bob", joined, GroupParticipantType.MEMBER),
                )
            )
        )

        assertEquals(listOf("group_1" to listOf("ann", "bob")), removedFrom)
    }

    @Test
    fun `when enqueuing a message then the entry and its uploads are written in one transaction`() = runTest {
        val writtenOutbox = mutableListOf<ConversationMessageOutboxEntity>()
        val writtenUploads = mutableListOf<MessageUploadsEntity>()
        val outboxDao = mock<ConversationMessageOutboxDao> {
            everySuspend { upsert(any()) } calls { writtenOutbox += it.args[0] as ConversationMessageOutboxEntity }
        }
        val uploadsDao = mock<MessageUploadsDao> {
            @Suppress("UNCHECKED_CAST")
            everySuspend { upsertAll(any()) } calls { writtenUploads += it.args[0] as List<MessageUploadsEntity> }
        }
        PassThroughDatabase.transactions = 0
        val local = ConversationLocalRepositoryImpl(
            conversationDao = mock<ConversationDao>(),
            messageDao = mock<ConversationMessageDao>(),
            outboxDao = outboxDao,
            uploadsDao = uploadsDao,
            acksDao = mock<PendingMessageAcksDao>(),
            reactionsDao = mock(),
            actionsDao = mock(),
            database = PassThroughDatabase
        )

        local.enqueueOutboxMessage(
            entry = MessageOutboxEntry(
                id = "o1", conversationId = "conv_1", batchId = "b1",
                timestamp = Instant.fromEpochMilliseconds(1_000), payload = TextMessage("x"),
                status = MessageOutboxStatus.PENDING, updateTime = Instant.fromEpochMilliseconds(1_000)
            ),
            uploads = listOf(MessageUpload(batchId = "b1", uploadId = "up_1", identifier = "content://1"))
        )

        assertEquals(1, PassThroughDatabase.transactions)
        assertEquals("b1", writtenOutbox.single().batchId)
        val upload = writtenUploads.single()
        assertEquals("conv_1", upload.conversationId)
        assertEquals("content://1", upload.identifier)
        assertEquals(null, upload.status)
    }

    private fun entity(seqNo: Long) = ConversationMessage(
        id = ConversationMessageId("msg_$seqNo"),
        conversationId = ConversationId("conv_1"),
        seqNo = seqNo,
        senderId = UserId("peer"),
        content = TextMessage("x"),
        timestamp = Instant.fromEpochMilliseconds(seqNo),
        status = null,
        isRead = false
    ).toConversationMessageEntity()

    @Test
    fun `when marking read then returns the unread messages and skips the update when none`() = runTest {
        var updates = 0
        val messageDao = mock<ConversationMessageDao> {
            everySuspend { findUnreadUpTo("conv_1", 5) } returns listOf(entity(4), entity(5))
            everySuspend { findUnreadUpTo("conv_1", 2) } returns emptyList<ConversationMessageEntity>()
            everySuspend { markReadUpTo(any(), any()) } calls { updates++; 2 }
        }
        val local = ConversationLocalRepositoryImpl(
            mock(), messageDao, mock(), mock(), mock(), mock(), mock(), PassThroughDatabase
        )

        assertEquals(listOf(4L, 5L), local.markMessagesAsRead("conv_1", 5).map { it.seqNo })
        assertTrue(local.markMessagesAsRead("conv_1", 2).isEmpty())
        assertEquals(1, updates)
    }

    @Test
    fun `when refreshing a message then fetches exactly that seqNo and stores it`() = runTest {
        val dto = MessageDto(
            messageId = "msg_7", conversationId = "conv_1", seqNo = 7, senderId = "u1",
            content = MessageContentDto.TextMessageDto("edited"), timestamp = 7_000,
            reactions = emptyList(), replyTo = null, forwarded = false, edited = true,
            starred = false, deleted = false, status = MessageDeliveryStatusDto.SENT, isRead = null
        )
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore("conv_1", beforeSeqNo = 8, loadSize = 1) } returns
                Result.success(MessageHistoryResponse("conv_1", listOf(dto)))
        }
        val saved = mutableListOf<ConversationMessage>()
        val local = mock<ConversationLocalRepository> {
            @Suppress("UNCHECKED_CAST")
            everySuspend { saveMessages(any()) } calls { saved += it.args[0] as List<ConversationMessage> }
        }

        val result = ConversationRepositoryImpl(local, api, PassThroughDatabase, NoUserLookup()).refreshMessage("conv_1", seqNo = 7)

        assertTrue(result.isSuccess)
        assertEquals(TextMessage("edited"), saved.single().content)
        verifySuspend(VerifyMode.exactly(1)) { api.getMessagesBefore("conv_1", 8, 1) }
    }
}
