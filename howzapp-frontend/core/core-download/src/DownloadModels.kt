package com.techullurgy.howzapp.core.download

/**
 * @property relativePath where the file goes, relative to [MediaStorage] (no leading slash, no "..").
 * @property wifiOnly restricts the download to unmetered networks.
 */
data class DownloadRequest(
    val id: String,
    val url: String,
    val relativePath: String,
    val headers: Map<String, String> = emptyMap(),
    val wifiOnly: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "A download needs an id" }
        MediaPaths.requireValid(relativePath)
    }
}

enum class DownloadFailureReason {
    /** The platform has no download facility. */
    Unsupported,
    Network,
    Http,
    Storage,
    Unknown,
}

sealed interface DownloadState {
    data object Queued : DownloadState

    /** [progress] is 0..1, or null while the total size is not known yet. */
    data class Running(val progress: Float?) : DownloadState

    data class Completed(val relativePath: String) : DownloadState

    data class Failed(val reason: DownloadFailureReason, val message: String? = null) : DownloadState

    data object Cancelled : DownloadState

    val isFinished: Boolean get() = this is Completed || this is Failed || this is Cancelled
}

data class DownloadUpdate(val id: String, val state: DownloadState)
