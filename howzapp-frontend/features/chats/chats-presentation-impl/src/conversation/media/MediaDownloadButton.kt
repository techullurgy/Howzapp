package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.download
import com.techullurgy.howzapp.core.presentation.theme.icons.retry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus

/**
 * A round button laid over a media (image, video) that is not on the device: download, a progress
 * ring with a cancel icon while downloading, or retry after a failure. Draws nothing once there is
 * nothing to do. [sizeLabel] (e.g. "1.2 MB") is shown next to the download icon.
 */
@Composable
internal fun MediaDownloadButton(
    status: MediaDownloadStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeLabel: String? = null,
) {
    val icon = status.actionIcon() ?: return
    val shape = CircleShape
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(if (sizeLabel != null && status == MediaDownloadStatus.NotDownloaded) RoundedCornerShape(24.dp) else shape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
            AppIcon(
                imageVector = icon,
                contentDescription = status.actionDescription(),
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            when (status) {
                is MediaDownloadStatus.Downloading -> ProgressRing(status.progress)
                MediaDownloadStatus.Queued -> ProgressRing(null)
                else -> Unit
            }
        }
        if (sizeLabel != null && status == MediaDownloadStatus.NotDownloaded) {
            AppText(
                text = sizeLabel,
                style = TextStyle(color = Color.White, fontSize = 12.sp),
                modifier = Modifier.padding(end = 12.dp)
            )
        }
    }
}

private data class DownloadButtonPreviewState(val status: MediaDownloadStatus, val sizeLabel: String?)

private class DownloadButtonPreviewProvider : PreviewParameterProvider<DownloadButtonPreviewState> {
    override val values = sequenceOf(
        DownloadButtonPreviewState(MediaDownloadStatus.NotDownloaded, "2.4 MB"),
        DownloadButtonPreviewState(MediaDownloadStatus.NotDownloaded, null),
        DownloadButtonPreviewState(MediaDownloadStatus.Queued, null),
        DownloadButtonPreviewState(MediaDownloadStatus.Downloading(0.4f), null),
        DownloadButtonPreviewState(MediaDownloadStatus.Downloading(null), null),
        DownloadButtonPreviewState(MediaDownloadStatus.Failed("HTTP 404"), null),
        // Nothing is drawn once the media is on the device, or where downloads are unsupported.
        DownloadButtonPreviewState(MediaDownloadStatus.Downloaded("/media/preview/file"), null),
    )
}

@Preview
@Composable
private fun MediaDownloadButtonPreview(@PreviewParameter(DownloadButtonPreviewProvider::class) state: DownloadButtonPreviewState) {
    AppPreview {
        Box(Modifier.size(width = 160.dp, height = 80.dp), contentAlignment = Alignment.Center) {
            MediaDownloadButton(state.status, onClick = {}, sizeLabel = state.sizeLabel)
        }
    }
}
