package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.LocalMedia
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import dev.mokkery.answering.calls
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class DefaultSendMessageUseCaseTest {

    private val now = Instant.fromEpochMilliseconds(1_000)
    private val fixedClock = object : Clock {
        override fun now(): Instant = now
    }

    private class Captured {
        var entry: MessageOutboxEntry? = null
        var uploads: List<MessageUpload> = emptyList()
    }

    private fun useCase(captured: Captured): DefaultSendMessageUseCase {
        var counter = 0
        val repo = mock<ConversationRepository> {
            everySuspend { enqueueOutboxMessage(any(), any()) } calls { scope ->
                captured.entry = scope.args[0] as MessageOutboxEntry
                @Suppress("UNCHECKED_CAST")
                captured.uploads = scope.args[1] as List<MessageUpload>
            }
        }
        return DefaultSendMessageUseCase(repo, fixedClock) { "id_${++counter}" }
    }

    @Test
    fun `when sending text then queues a pending entry without uploads and keeps the reply`() = runTest {
        val captured = Captured()

        val outboxId = useCase(captured)("conv_1", MessageDraft.Text("  Hello  ", replyTo = "msg_9"))

        val entry = captured.entry!!
        assertEquals(outboxId, entry.id)
        assertEquals("conv_1", entry.conversationId)
        assertEquals(TextMessage("Hello"), entry.payload)
        assertEquals(MessageOutboxStatus.PENDING, entry.status)
        assertEquals(now, entry.timestamp)
        assertEquals("msg_9", entry.replyTo)
        assertTrue(captured.uploads.isEmpty())
    }

    @Test
    fun `when sending images then each image becomes an upload whose id is the media id`() = runTest {
        val captured = Captured()
        val images = listOf(
            LocalMedia("content://img/1", "image/jpeg", 100),
            LocalMedia("content://img/2", "image/png", 200),
        )

        useCase(captured)("conv_1", MessageDraft.Images(images, caption = " "))

        val payload = captured.entry!!.payload as ImageMessage
        assertEquals(null, payload.caption)
        assertEquals(payload.medias.map { it.id.id }, captured.uploads.map { it.uploadId })
        assertEquals(listOf("content://img/1", "content://img/2"), captured.uploads.map { it.identifier })
        assertEquals(listOf("content://img/1", "content://img/2"), payload.medias.map { it.url })
        assertTrue(captured.uploads.all { it.batchId == captured.entry!!.batchId && it.status == null })
    }

    @Test
    fun `when sending a voice note then keeps duration and waveform`() = runTest {
        val captured = Captured()

        useCase(captured)(
            "conv_1",
            MessageDraft.Voice(LocalMedia("/cache/rec.m4a", "audio/mp4", 300), durationSeconds = 7, waveForm = listOf(1, 5, 2))
        )

        val payload = captured.entry!!.payload as VoiceMessage
        assertEquals(7, payload.durationSeconds)
        assertEquals(listOf(1, 5, 2), payload.waveForm)
        assertEquals(1, captured.uploads.size)
    }

    @Test
    fun `when the draft is empty then nothing is queued`() = runTest {
        val captured = Captured()

        assertFailsWith<IllegalArgumentException> { useCase(captured)("conv_1", MessageDraft.Text("   ")) }
        assertFailsWith<IllegalArgumentException> { useCase(captured)("conv_1", MessageDraft.Images(emptyList())) }
        assertEquals(null, captured.entry)
    }

    @Test
    fun `a poll is queued with trimmed options, numbered ids and no votes, and needs a question and two options`() = runTest {
        val captured = Captured()

        useCase(captured)("conv_1", MessageDraft.Poll(" Lunch? ", listOf(" Pizza ", "", "Sushi"), multipleAnswers = true))

        assertEquals(
            PollMessage(
                "Lunch?",
                listOf(PollOption("option_1", "Pizza", emptyList()), PollOption("option_2", "Sushi", emptyList())),
                multipleAnswers = true
            ),
            captured.entry!!.payload
        )
        assertEquals(emptyList(), captured.uploads)
        kotlin.test.assertFailsWith<IllegalArgumentException> { useCase(Captured())("conv_1", MessageDraft.Poll("Q", listOf("Only one", " "), false)) }
        kotlin.test.assertFailsWith<IllegalArgumentException> { useCase(Captured())("conv_1", MessageDraft.Poll(" ", listOf("A", "B"), false)) }
    }
}
