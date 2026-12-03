package com.techullurgy.howzapp.feature.chats.domain.api.models

/** What the UI shows for one received media. */
sealed interface MediaDownloadStatus {
    /** Not on this device; the user (or the Automatic setting) can download it. */
    data object NotDownloaded : MediaDownloadStatus

    /** Not on this device and this platform cannot download (desktop): offer nothing. */
    data object Unsupported : MediaDownloadStatus

    data object Queued : MediaDownloadStatus

    /** [progress] is 0..1, or null while the size is not known yet. */
    data class Downloading(val progress: Float?) : MediaDownloadStatus

    /** [localPath] is the absolute path of the file; it is what players and viewers open. */
    data class Downloaded(val localPath: String) : MediaDownloadStatus

    data class Failed(val reason: String?) : MediaDownloadStatus
}

enum class MediaDownloadMode {
    /** Received media is downloaded without asking. */
    AUTOMATIC,

    /** Media is downloaded only when the user asks. */
    MANUAL
}

enum class MediaDownloadState { QUEUED, DOWNLOADING, DOWNLOADED, FAILED }

/**
 * The stored download state of a media. [relativePath] is relative to the app's media directory
 * (see MediaStorage), never absolute.
 */
data class MediaDownloadRecord(
    val mediaId: String,
    val conversationId: String,
    val state: MediaDownloadState,
    val progress: Float?,
    val relativePath: String,
    val failureReason: String? = null,
)
