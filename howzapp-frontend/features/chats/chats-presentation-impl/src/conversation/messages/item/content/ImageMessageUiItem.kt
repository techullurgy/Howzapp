package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

@Composable
internal fun ImageMessageUiItem(
    item: ImageMessage,
    modifier: Modifier = Modifier,
    /** Needed to download the images; without it they are shown from their urls. */
    conversationId: String? = null,
) {
    Column(
        modifier = modifier
    ) {
        ImageContent(
            medias = item.medias,
            conversationId = conversationId,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
        )

        item.caption?.let { c ->
            c.takeIf { it.isNotBlank() }?.let { caption ->
                Spacer(Modifier.height(8.dp))
                AppText(text = caption, modifier = Modifier.padding(4.dp))
            }
        }
    }
}

/** Image loaders take a url; a plain absolute path is turned into a file url. */
internal fun String.asFileUrl(): String = if (startsWith("/")) "file://$this" else this

private data class ImageMessagePreviewState(val imageCount: Int, val caption: String?, val status: MediaDownloadStatus)

private class ImageMessagePreviewProvider : PreviewParameterProvider<ImageMessagePreviewState> {
    override val values = sequenceOf(
        ImageMessagePreviewState(1, null, MediaDownloadStatus.Unsupported),
        ImageMessagePreviewState(2, null, MediaDownloadStatus.NotDownloaded),
        ImageMessagePreviewState(3, "Sunday trip", MediaDownloadStatus.Downloaded("/media/preview/image")),
        ImageMessagePreviewState(4, null, MediaDownloadStatus.Downloading(0.4f)),
        ImageMessagePreviewState(6, "Whole album (+2 more)", MediaDownloadStatus.NotDownloaded),
        ImageMessagePreviewState(1, "Download failed", MediaDownloadStatus.Failed("HTTP 404")),
    )
}

@Preview
@Composable
private fun ImageMessageUiItemPreview(@PreviewParameter(ImageMessagePreviewProvider::class) state: ImageMessagePreviewState) {
    AppPreview {
        WithPreviewMediaDownload(state.status) {
            PreviewBubble(ChatPreview.other()) {
                ImageMessageUiItem(
                    item = ImageMessage(List(state.imageCount) { ChatPreview.media("image_$it") }, state.caption),
                    modifier = Modifier.width(200.dp),
                    conversationId = ChatPreview.CONVERSATION_ID
                )
            }
        }
    }
}
