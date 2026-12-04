package com.techullurgy.howzapp.feature.status.domain.impl.tasks

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.tasks.StatusMediaUploadTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Posts the status being created: uploads its file (if any), creates it on the server and
 * stores it as the signed-in user's own status. Retries with a growing delay; when every attempt
 * failed the entry is marked FAILED, which blocks new statuses until it is retried or discarded.
 * A retry does not upload again a file that already uploaded.
 */
class StatusOutboxProcessTask(
    private val statusRepository: StatusRepository,
    private val uploadTask: StatusMediaUploadTask,
    private val maxRetries: Int = 3,
) {
    /** @return true when the status was posted, false when it ended up FAILED. */
    suspend operator fun invoke(entry: StatusOutboxEntry): Boolean {
        var current = entry
        var lastError: Throwable? = null

        for (attempt in 0..maxRetries) {
            try {
                current = uploadIfNeeded(current)
                val created = statusRepository.createStatusOnServer(current).getOrThrow()
                statusRepository.completeOutboxEntry(current.id, created)
                return true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < maxRetries) delay((1L shl attempt).seconds)
            }
        }

        lastError?.printStackTrace()
        statusRepository.updateOutboxStatus(entry.id, StatusOutboxStatus.FAILED)
        return false
    }

    private suspend fun uploadIfNeeded(entry: StatusOutboxEntry): StatusOutboxEntry {
        val identifier = entry.localMediaIdentifier ?: return entry

        val publicUrl = uploadTask(entry.id, identifier) { progress ->
            statusRepository.updateOutboxUploadProgress(entry.id, progress)
        }
        val uploaded = entry.content.withMediaUrl(publicUrl)
        statusRepository.markOutboxMediaUploaded(entry.id, uploaded)
        return entry.copy(content = uploaded, localMediaIdentifier = null, uploadProgress = null)
    }
}

internal fun StatusContent.withMediaUrl(url: String): StatusContent = when (this) {
    is StatusContent.Text -> this
    is StatusContent.Image -> copy(media = media.copy(url = url))
    is StatusContent.Video -> copy(media = media.copy(url = url))
    is StatusContent.Audio -> copy(media = media.copy(url = url))
}
