package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import kotlinx.coroutines.flow.Flow

/**
 * Starts downloading a received media into the app's private storage (also used to retry a failed
 * one). Returns false when nothing was started: the platform cannot download, or the media has no
 * remote url. Returns true when it is downloading or already on the device.
 */
interface DownloadMediaUseCase {
    suspend operator fun invoke(conversationId: String, media: Media): Boolean
}

/** Stops a download (or discards a failed one); the media goes back to not downloaded. */
interface CancelMediaDownloadUseCase {
    suspend operator fun invoke(mediaId: String)
}

/** The media's download state; Downloaded only while the file is really on the device. */
interface ObserveMediaDownloadUseCase {
    operator fun invoke(mediaId: String): Flow<MediaDownloadStatus>
}

interface ObserveMediaDownloadModeUseCase {
    operator fun invoke(): Flow<MediaDownloadMode>
}

interface SetMediaDownloadModeUseCase {
    suspend operator fun invoke(mode: MediaDownloadMode)
}
