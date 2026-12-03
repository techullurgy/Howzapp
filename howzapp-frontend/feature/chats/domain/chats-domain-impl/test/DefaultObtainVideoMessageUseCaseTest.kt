package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DefaultObtainVideoMessageUseCaseTest {

    private val video = VideoMessage(Media(MediaId("m1"), "https://cdn/v.mp4", null, "video/mp4", 1_000, 10, 10), "Hi", 12)

    private fun message(content: MessageContent, deleted: Boolean = false) = ConversationMessage(
        id = ConversationMessageId("msg"), conversationId = ConversationId("c1"), seqNo = 1, senderId = UserId("u"),
        content = content, timestamp = Instant.fromEpochMilliseconds(1), status = null, deleted = deleted
    )

    private fun useCase(stored: ConversationMessage?) = DefaultObtainVideoMessageUseCase(
        mock<ConversationRepository> { everySuspend { findMessageInConversation("c1", "msg") } returns stored }
    )

    @Test
    fun `when the message is a video then its content is returned`() = runTest {
        assertEquals(video, useCase(message(video))("c1", "msg"))
    }

    @Test
    fun `when the message does not exist then null`() = runTest {
        assertNull(useCase(null)("c1", "msg"))
    }

    @Test
    fun `when the message is not a video then null`() = runTest {
        assertNull(useCase(message(TextMessage("hello")))("c1", "msg"))
    }

    @Test
    fun `when the video message was deleted then null`() = runTest {
        assertNull(useCase(message(video, deleted = true))("c1", "msg"))
    }
}
