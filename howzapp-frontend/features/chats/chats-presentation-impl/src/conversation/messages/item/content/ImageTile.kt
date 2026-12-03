package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.foundation.layout.size
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadButton
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.formatFileSize
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

/**
 * One image. On the device it is shown from its file; while it is not, from its thumbnail (or a
 * plain placeholder) with the download button on top, so no image data is fetched before the user
 * (or the Automatic setting) asks for it. Where downloads are unsupported it is shown from its url.
 */
@Composable
internal fun ImageTile(
    conversationId: String?,
    media: Media,
    modifier: Modifier = Modifier,
) {
    val download = rememberMediaDownload(conversationId, media)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (val status = download.status) {
            is MediaDownloadStatus.Downloaded -> AppAsyncImage(
                url = status.localPath.asFileUrl(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            MediaDownloadStatus.Unsupported -> AppAsyncImage(
                url = media.url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> {
                val thumbnail = media.thumbnailUrl
                if (thumbnail != null) {
                    AppAsyncImage(
                        url = thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color.DarkGray))
                }
                MediaDownloadButton(
                    status = status,
                    onClick = download.onAction,
                    sizeLabel = formatFileSize(media.sizeBytes)
                )
            }
        }
    }
}

private class ImageTileStatusProvider : PreviewParameterProvider<MediaDownloadStatus> {
    override val values = ChatPreview.downloadStatuses.asSequence()
}

@Preview
@Composable
private fun ImageTilePreview(@PreviewParameter(ImageTileStatusProvider::class) status: MediaDownloadStatus) {
    AppPreview {
        WithPreviewMediaDownload(status) {
            ImageTile(
                conversationId = ChatPreview.CONVERSATION_ID,
                media = ChatPreview.media(),
                modifier = Modifier.size(160.dp)
            )
        }
    }
}
