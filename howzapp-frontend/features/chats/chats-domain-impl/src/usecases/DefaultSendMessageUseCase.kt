package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.LocalMedia
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * Turns a draft into a PENDING outbox entry. Each attached file becomes an upload whose id is
 * also the media id, so PendingToReadyOutboxConverterTask can swap the local file for its
 * public url once uploaded. Media urls point at the local file until then.
 */
@Factory
internal class DefaultSendMessageUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    private val clock: Clock = Clock.System,
    private val newId: () -> String = { Uuid.random().toString() },
) : SendMessageUseCase {

    override suspend operator fun invoke(conversationId: String, draft: MessageDraft): String {
        val batchId = newId()
        val uploads = mutableListOf<MessageUpload>()

        fun LocalMedia.toMedia(): Media {
            val uploadId = newId()
            uploads += MessageUpload(batchId = batchId, uploadId = uploadId, identifier = identifier)
            return Media(
                id = MediaId(uploadId),
                url = identifier,
                thumbnailUrl = null,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                width = width,
                height = height
            )
        }

        val payload: MessageContent = when (draft) {
            is MessageDraft.Text -> {
                require(draft.text.isNotBlank()) { "A text message cannot be blank" }
                TextMessage(draft.text.trim())
            }
            is MessageDraft.Images -> {
                require(draft.images.isNotEmpty()) { "An image message needs at least one image" }
                ImageMessage(
                    medias = draft.images.map { it.toMedia() },
                    caption = draft.caption?.trim()?.ifBlank { null }
                )
            }
            is MessageDraft.Video -> VideoMessage(
                media = draft.video.toMedia(),
                caption = draft.caption?.trim()?.ifBlank { null },
                durationSeconds = draft.durationSeconds
            )
            is MessageDraft.Document -> DocumentMessage(
                media = draft.file.toMedia(),
                fileName = draft.fileName,
                fileSize = draft.file.sizeBytes,
                mimeType = draft.file.mimeType
            )
            is MessageDraft.Poll -> {
                val options = draft.options.map { it.trim() }.filter { it.isNotEmpty() }
                require(draft.question.isNotBlank()) { "A poll needs a question" }
                require(options.size in PollLimits.MIN_OPTIONS..PollLimits.MAX_OPTIONS) {
                    "A poll needs ${PollLimits.MIN_OPTIONS} to ${PollLimits.MAX_OPTIONS} options"
                }
                PollMessage(
                    question = draft.question.trim(),
                    options = options.mapIndexed { i, title -> PollOption(id = "option_${i + 1}", title = title, voters = emptyList()) },
                    multipleAnswers = draft.multipleAnswers
                )
            }
            is MessageDraft.Voice -> VoiceMessage(
                media = draft.recording.toMedia(),
                durationSeconds = draft.durationSeconds,
                waveForm = draft.waveForm
            )
        }

        val now = clock.now()
        val entry = MessageOutboxEntry(
            id = newId(),
            conversationId = conversationId,
            batchId = batchId,
            timestamp = now,
            payload = payload,
            status = MessageOutboxStatus.PENDING,
            updateTime = now,
            replyTo = draft.replyTo
        )

        conversationRepository.enqueueOutboxMessage(entry, uploads)
        return entry.id
    }
}
