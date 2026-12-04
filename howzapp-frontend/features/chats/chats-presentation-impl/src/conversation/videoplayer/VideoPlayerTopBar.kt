package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadButton
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.progressText

/**
 * Close button, where the video plays from ("From this device" / "Streaming"), and the same
 * download control and progress text as the message bubble (both read the same download record).
 */
@Composable
internal fun VideoPlayerTopBar(
    playsFromDevice: Boolean,
    downloadStatus: MediaDownloadStatus,
    onDownloadAction: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    sizeLabel: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        AppIcon(
            imageVector = close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier.size(44.dp).clickable(onClick = onClose).padding(10.dp)
        )
        AppText(
            text = downloadStatus.progressText()
                ?: if (downloadStatus is MediaDownloadStatus.Downloaded) "Saved on this device"
                else if (playsFromDevice) "From this device" else "Streaming",
            style = TextStyle(color = Color.White, fontSize = 13.sp),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        MediaDownloadButton(status = downloadStatus, onClick = onDownloadAction, sizeLabel = sizeLabel)
    }
}

private data class TopBarPreviewState(val playsFromDevice: Boolean, val status: MediaDownloadStatus)

private class TopBarPreviewProvider : PreviewParameterProvider<TopBarPreviewState> {
    override val values = sequenceOf(
        TopBarPreviewState(false, MediaDownloadStatus.NotDownloaded),
        TopBarPreviewState(false, MediaDownloadStatus.Queued),
        TopBarPreviewState(false, MediaDownloadStatus.Downloading(0.04f)),
        TopBarPreviewState(false, MediaDownloadStatus.Failed("Network")),
        TopBarPreviewState(false, MediaDownloadStatus.Downloaded("/media/v.mp4")), // finished while streaming
        TopBarPreviewState(true, MediaDownloadStatus.Downloaded("/media/v.mp4")),
        TopBarPreviewState(false, MediaDownloadStatus.Unsupported),
    )
}

@Preview
@Composable
private fun VideoPlayerTopBarPreview(@PreviewParameter(TopBarPreviewProvider::class) state: TopBarPreviewState) {
    AppPreview { VideoPlayerTopBar(state.playsFromDevice, state.status, {}, {}, sizeLabel = "12 MB") }
}
