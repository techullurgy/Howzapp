package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadButton
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.formatFileSize
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.needsAction
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

/**
 * A video in a message: thumbnail, play icon and duration. A video is playable whether or not it
 * is downloaded, so tapping it always calls [onOpen]. When it is not on the device a small download
 * chip sits in the corner; it only starts or cancels the download and never opens the player.
 */
@Composable
internal fun VideoMessageUiItem(
    item: VideoMessage,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier,
    /** Needed to download the video; without it no download action is offered. */
    conversationId: String? = null,
    /** Opens the player; null (e.g. for a message that is still being sent) makes the video not clickable. */
    onOpen: (() -> Unit)? = null,
) {
    val download = rememberMediaDownload(conversationId, item.media)
    Column(modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 220.dp, height = 160.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen).testTag("video_message_open") else Modifier)
        ) {
            AppAsyncImage(
                url = item.media.thumbnailUrl.orEmpty(),
                contentDescription = item.caption ?: "Video",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(Color.Black)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))
            ) {
                AppIcon(imageVector = play, contentDescription = "Play video", tint = Color.White)
            }
            if (download.status.needsAction) {
                MediaDownloadButton(
                    status = download.status,
                    onClick = download.onAction,
                    sizeLabel = formatFileSize(item.media.sizeBytes),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                )
            }
            AppText(
                text = formatDuration(item.durationSeconds * 1000L),
                style = TextStyle(color = Color.White, fontSize = 11.sp),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
            )
        }
        item.caption?.takeIf { it.isNotBlank() }?.let {
            AppText(text = it, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
        }
    }
}

private data class VideoPreviewState(val status: MediaDownloadStatus, val caption: String?)

private class VideoPreviewProvider : PreviewParameterProvider<VideoPreviewState> {
    override val values = sequenceOf(
        VideoPreviewState(MediaDownloadStatus.Unsupported, null),
        VideoPreviewState(MediaDownloadStatus.NotDownloaded, null),
        VideoPreviewState(MediaDownloadStatus.Queued, "With a caption"),
        VideoPreviewState(MediaDownloadStatus.Downloading(0.65f), null),
        VideoPreviewState(MediaDownloadStatus.Failed("Network"), null),
        VideoPreviewState(MediaDownloadStatus.Downloaded("/media/preview/video.mp4"), "Downloaded, plays from the device"),
        VideoPreviewState(MediaDownloadStatus.Downloading(0.04f), "Tap plays while it downloads"),
    )
}

@Preview
@Composable
private fun VideoMessageUiItemPreview(@PreviewParameter(VideoPreviewProvider::class) state: VideoPreviewState) {
    AppPreview {
        WithPreviewMediaDownload(state.status) {
            PreviewBubble(ChatPreview.other()) {
                VideoMessageUiItem(
                    item = VideoMessage(ChatPreview.media("video_1", "video/mp4", 12_000_000), state.caption, 74),
                    owner = ChatPreview.other(),
                    conversationId = ChatPreview.CONVERSATION_ID,
                    onOpen = {}
                )
            }
        }
    }
}
