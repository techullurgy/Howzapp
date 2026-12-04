package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.compose.ui.graphics.vector.ImageVector
import com.techullurgy.howzapp.core.presentation.theme.icons.download
import com.techullurgy.howzapp.core.presentation.theme.icons.retry
import com.techullurgy.howzapp.core.presentation.theme.icons.stop
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus

/** True while the media is not on the device and the user can act on it (download, cancel, retry). */
internal val MediaDownloadStatus.needsAction: Boolean
    get() = when (this) {
        MediaDownloadStatus.NotDownloaded, MediaDownloadStatus.Queued, is MediaDownloadStatus.Downloading, is MediaDownloadStatus.Failed -> true
        is MediaDownloadStatus.Downloaded, MediaDownloadStatus.Unsupported -> false
    }

/** The icon of the action available in this state: download, stop (cancel) or retry; null when there is none. */
internal fun MediaDownloadStatus.actionIcon(): ImageVector? = when (this) {
    MediaDownloadStatus.NotDownloaded -> download
    MediaDownloadStatus.Queued, is MediaDownloadStatus.Downloading -> stop
    is MediaDownloadStatus.Failed -> retry
    is MediaDownloadStatus.Downloaded, MediaDownloadStatus.Unsupported -> null
}

internal fun MediaDownloadStatus.actionDescription(): String? = when (this) {
    MediaDownloadStatus.NotDownloaded -> "Download"
    MediaDownloadStatus.Queued, is MediaDownloadStatus.Downloading -> "Cancel download"
    is MediaDownloadStatus.Failed -> "Retry download"
    is MediaDownloadStatus.Downloaded, MediaDownloadStatus.Unsupported -> null
}

/** "Downloading 40%" style text for a media row's subtitle; null when nothing is downloading. */
internal fun MediaDownloadStatus.progressText(): String? = when (this) {
    MediaDownloadStatus.Queued -> "Waiting to download"
    is MediaDownloadStatus.Downloading -> progress?.let { "Downloading ${(it * 100).toInt()}%" } ?: "Downloading"
    is MediaDownloadStatus.Failed -> "Download failed"
    else -> null
}
