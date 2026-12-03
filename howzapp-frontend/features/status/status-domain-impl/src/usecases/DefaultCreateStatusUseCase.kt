package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.CreateStatusResult
import com.techullurgy.howzapp.feature.status.domain.api.models.LocalStatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusDraft
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.CreateStatusUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * Turns a draft into a PENDING outbox entry whose media url points at the local file until
 * StatusOutboxProcessTask uploads it. The repository stores it only when no other status is
 * being created.
 */
@Factory
internal class DefaultCreateStatusUseCase(
    @Provided private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
    private val newId: () -> String = { Uuid.random().toString() },
) : CreateStatusUseCase {

    override suspend fun invoke(draft: StatusDraft): CreateStatusResult {
        val (content, localMedia) = when (draft) {
            is StatusDraft.Text -> {
                require(draft.text.isNotBlank()) { "A text status cannot be blank" }
                require(draft.text.length <= StatusRules.MaxTextLength) {
                    "A text status is at most ${StatusRules.MaxTextLength} characters"
                }
                StatusContent.Text(draft.text.trim(), draft.backgroundColor) to null
            }
            is StatusDraft.Image -> StatusContent.Image(
                media = draft.image.toMedia(),
                caption = draft.caption.cleaned()
            ) to draft.image
            is StatusDraft.Video -> {
                require(draft.durationSeconds in 1..StatusRules.MaxVideoDuration.inWholeSeconds) {
                    "A video status lasts 1 to ${StatusRules.MaxVideoDuration.inWholeSeconds} seconds"
                }
                StatusContent.Video(
                    media = draft.video.toMedia(),
                    durationSeconds = draft.durationSeconds,
                    caption = draft.caption.cleaned()
                ) to draft.video
            }
            is StatusDraft.Audio -> {
                require(draft.durationSeconds in 1..StatusRules.MaxAudioDuration.inWholeSeconds) {
                    "An audio status lasts 1 to ${StatusRules.MaxAudioDuration.inWholeSeconds} seconds"
                }
                StatusContent.Audio(
                    media = draft.audio.toMedia(),
                    durationSeconds = draft.durationSeconds
                ) to draft.audio
            }
        }

        val now = clock.now()
        val entry = StatusOutboxEntry(
            id = newId(),
            content = content,
            localMediaIdentifier = localMedia?.identifier,
            status = StatusOutboxStatus.PENDING,
            uploadProgress = null,
            createdAt = now,
            updateTime = now
        )

        return if (statusRepository.enqueueOutboxEntryIfIdle(entry)) {
            CreateStatusResult.Queued(entry.id)
        } else {
            CreateStatusResult.AlreadyInProgress
        }
    }

    private fun LocalStatusMedia.toMedia() = StatusMedia(
        url = identifier,
        thumbnailUrl = null,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        width = width,
        height = height
    )

    private fun String?.cleaned(): String? = this?.trim()?.ifBlank { null }
}
