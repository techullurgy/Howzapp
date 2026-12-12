package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.core.download.DownloadState
import com.techullurgy.howzapp.core.download.DownloadUpdate
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository

/** Records a platform download update in the stored download state. Updates for unknown media are ignored. */
class MediaDownloadUpdatesTask(
    private val repository: MediaDownloadRepository,
) {
    suspend operator fun invoke(update: DownloadUpdate) {
        val record = repository.find(update.id) ?: return
        when (val state = update.state) {
            DownloadState.Queued ->
                repository.updateState(record.mediaId, MediaDownloadState.QUEUED, progress = null)
            is DownloadState.Running ->
                repository.updateState(record.mediaId, MediaDownloadState.DOWNLOADING, state.progress)
            is DownloadState.Completed ->
                repository.save(
                    record.copy(
                        state = MediaDownloadState.DOWNLOADED,
                        progress = 1f,
                        relativePath = state.relativePath,
                        failureReason = null
                    )
                )
            is DownloadState.Failed ->
                repository.updateState(
                    record.mediaId,
                    MediaDownloadState.FAILED,
                    progress = null,
                    failureReason = state.message ?: state.reason.name
                )
            DownloadState.Cancelled -> repository.delete(record.mediaId)
        }
    }
}
