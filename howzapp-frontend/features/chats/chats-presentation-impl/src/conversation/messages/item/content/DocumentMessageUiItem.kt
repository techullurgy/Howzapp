package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionDescription
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionIcon
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.formatFileSize
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.needsAction
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.progressText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

@Composable
internal fun DocumentMessageUiItem(
    item: DocumentMessage,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier,
    /** Needed to download the document; without it the row just describes the file. */
    conversationId: String? = null,
) {
    val download = rememberMediaDownload(conversationId, item.media)
    val status = download.status
    FileRow(
        icon = status.actionIcon() ?: document,
        iconDescription = status.actionDescription(),
        onIconClick = if (status.needsAction) download.onAction else null,
        title = item.fileName,
        subtitle = status.progressText()
            ?: listOf(formatFileSize(item.fileSize), item.mimeType.substringAfter('/').uppercase()).joinToString(" · "),
        owner = owner,
        modifier = modifier
    )
}

private class DocumentStatusProvider : PreviewParameterProvider<MediaDownloadStatus> {
    override val values = ChatPreview.downloadStatuses.asSequence()
}

@Preview
@Composable
private fun DocumentMessageUiItemPreview(@PreviewParameter(DocumentStatusProvider::class) status: MediaDownloadStatus) {
    AppPreview {
        WithPreviewMediaDownload(status) {
            PreviewBubble(ChatPreview.other()) {
                DocumentMessageUiItem(
                    item = DocumentMessage(
                        media = ChatPreview.media("doc_1", "application/pdf", 2_048_000),
                        fileName = "Quarterly report.pdf",
                        fileSize = 2_048_000,
                        mimeType = "application/pdf"
                    ),
                    owner = ChatPreview.other(),
                    conversationId = ChatPreview.CONVERSATION_ID
                )
            }
        }
    }
}
