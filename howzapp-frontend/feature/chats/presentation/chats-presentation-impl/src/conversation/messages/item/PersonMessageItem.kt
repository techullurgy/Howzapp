package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.AudioMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.CallMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.ContactMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.DocumentMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.GifMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.ImageMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.LocationMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.PollMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.StickerMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.TextMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VideoMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer.LocalVideoMessageOpener
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceNoteMessageViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceNoteUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

@Composable
internal fun PersonMessageItem(
    message: MessageUiItem,
    anchorDirection: AnchorDirection?,
    modifier: Modifier = Modifier,
    onReplyQuoteClick: ((replyToId: String) -> Unit)? = null,
) {
    require(message.content !is SystemMessage)

    MessageContainer(
        item = message,
        direction = anchorDirection,
        modifier = modifier
            .widthIn(max = 250.dp)
    ) {
        Column {
            message.replyTo?.let { replyTo ->
                ReplyQuote(onClick = onReplyQuoteClick?.let { { it(replyTo) } })
            }
            if (message.deleted) {
                AppText(
                    text = "This message was deleted",
                    style = TextStyle(fontStyle = FontStyle.Italic),
                    modifier = Modifier.padding(4.dp)
                )
            } else {
                MessageContent(message)
            }
            if (message.edited && !message.deleted) {
                AppText(
                    text = "Edited",
                    style = TextStyle(fontSize = 10.sp, color = Color.Unspecified),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MessageContent(message: MessageUiItem) {
    when (val content = message.content) {
        is ImageMessage -> ImageMessageUiItem(
            item = content,
            conversationId = message.conversationId,
            modifier = Modifier.width(200.dp)
        )
        is TextMessage -> TextMessageUiItem(item = content, modifier = Modifier.padding(4.dp))
        is VoiceMessage -> {
            val download = rememberMediaDownload(message.conversationId, content.media)
            val voiceState = rememberPlayableAudioState(message.id, download.status)
            VoiceMessageUiItem(
                item = content,
                owner = message.owner,
                isPlaying = voiceState?.state?.isPlaying ?: false,
                elapsedMs = voiceState?.state?.elapsedMs ?: 0L,
                onTogglePlay = voiceState?.onTogglePlay ?: download.onAction,
                downloadStatus = download.status,
                modifier = Modifier.padding(4.dp)
            )
        }
        is AudioMessage -> {
            val download = rememberMediaDownload(message.conversationId, content.media)
            val audioState = rememberPlayableAudioState(message.id, download.status)
            AudioMessageUiItem(
                item = content,
                owner = message.owner,
                isPlaying = audioState?.state?.isPlaying ?: false,
                elapsedMs = audioState?.state?.elapsedMs ?: 0L,
                onTogglePlay = audioState?.onTogglePlay ?: download.onAction,
                downloadStatus = download.status
            )
        }
        is VideoMessage -> {
            val openVideo = LocalVideoMessageOpener.current
            VideoMessageUiItem(
                item = content,
                owner = message.owner,
                conversationId = message.conversationId,
                // A message that is still being sent has no stored copy to open.
                onOpen = if (message.id.startsWith("outbox_")) null else { { openVideo(message.id) } }
            )
        }
        is GifMessage -> GifMessageUiItem(item = content)
        is StickerMessage -> StickerMessageUiItem(item = content)
        is DocumentMessage -> DocumentMessageUiItem(item = content, owner = message.owner, conversationId = message.conversationId)
        is LocationMessage -> LocationMessageUiItem(item = content, owner = message.owner)
        is ContactMessage -> ContactMessageUiItem(item = content, owner = message.owner)
        is PollMessage -> PollMessageUiItem(item = content, owner = message.owner)
        is CallMessage -> CallMessageUiItem(item = content, owner = message.owner)
        is SystemMessage -> error("System messages render as SystemMessageItem")
    }
}

private class VoiceNoteBinding(val state: VoiceNoteUiState, val onTogglePlay: () -> Unit)

/**
 * Playback state of an audio message, which exists only once the file is on the device: the player
 * plays local files only. Null while it is not downloaded (the download state is shown instead).
 */
@Composable
private fun rememberPlayableAudioState(messageId: String, status: MediaDownloadStatus): VoiceNoteBinding? {
    val localPath = (status as? MediaDownloadStatus.Downloaded)?.localPath ?: return null
    return rememberVoiceNoteState(messageId, localPath)
}

/**
 * The item's own ViewModel (cleared when the item leaves composition); it only observes the
 * conversation's audio coordinator, which keeps playing without it.
 */
@Composable
private fun rememberVoiceNoteState(messageId: String, localPath: String): VoiceNoteBinding {
    val owner = rememberViewModelStoreOwner()
    val viewModel = koinViewModel<VoiceNoteMessageViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(messageId, localPath) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    return VoiceNoteBinding(state, viewModel::togglePlayback)
}

private class PersonMessagePreviewProvider : PreviewParameterProvider<MessageUiItem> {
    override val values = sequenceOf(
        ChatPreview.message(TextMessage(ChatPreview.shortText)),
        ChatPreview.message(TextMessage(ChatPreview.longText), ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)),
        ChatPreview.message(TextMessage(ChatPreview.shortText), ChatPreview.you(OwnerMetadata.MessageReceiverStatus.PENDING)),
        ChatPreview.message(TextMessage(ChatPreview.shortText), ChatPreview.you(OwnerMetadata.MessageReceiverStatus.SENT)),
        ChatPreview.message(TextMessage(ChatPreview.shortText), ChatPreview.you(OwnerMetadata.MessageReceiverStatus.RECEIVED)),
        ChatPreview.message(TextMessage(ChatPreview.shortText), ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ)),
        ChatPreview.message(TextMessage("Replying to something"), replyTo = "earlier_message"),
        ChatPreview.message(TextMessage("Fixed the typo"), edited = true),
        ChatPreview.message(TextMessage("This text is not shown"), deleted = true),
        ChatPreview.message(ImageMessage(listOf(ChatPreview.media()), "With a caption")),
        ChatPreview.message(VoiceMessage(ChatPreview.media("voice_1", "audio/mp4"), 12, List(30) { (it * 37) % 100 })),
        ChatPreview.message(DocumentMessage(ChatPreview.media("doc_1", "application/pdf"), "report.pdf", 2_048_000, "application/pdf")),
        ChatPreview.message(PollMessage("Lunch?", listOf(PollOption("a", "Pizza", emptyList()), PollOption("b", "Salad", emptyList())), false)),
    )
}

@Preview
@Composable
private fun PersonMessageItemPreview(@PreviewParameter(PersonMessagePreviewProvider::class) message: MessageUiItem) {
    AppPreview {
        // Downloads are unsupported here, so media shows as plain content.
        WithPreviewMediaDownload(MediaDownloadStatus.Unsupported) {
            PersonMessageItem(
                message = message,
                anchorDirection = if (message.owner is OwnerMetadata.Person.You) AnchorDirection.RIGHT else AnchorDirection.LEFT,
                onReplyQuoteClick = {}
            )
        }
    }
}
