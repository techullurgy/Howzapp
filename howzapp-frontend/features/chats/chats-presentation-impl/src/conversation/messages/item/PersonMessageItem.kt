package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import com.techullurgy.howzapp.core.presentation.theme.icons.star
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.CallMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.ContactMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.DocumentMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.GifMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.ImageMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.LocationMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.PollMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.StickerMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.TextMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.LocalMessageEvents
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.MessageEvent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.AudioMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VideoMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

@Composable
internal fun PersonMessageItem(
    message: MessageUiItem,
    anchorDirection: AnchorDirection?,
    modifier: Modifier = Modifier,
) {
    require(message.content !is SystemMessage)

    val reactions = remember(message.reactions) { message.reactions.toReactionCounts() }
    Column(
        horizontalAlignment = if (message.owner is OwnerMetadata.Person.You) Alignment.End else Alignment.Start,
        modifier = modifier
    ) {
        MessageBubble(message, anchorDirection)
        if (reactions.isNotEmpty() && !message.deleted) {
            // Tucked under the bubble's bottom edge.
            MessageReactionsBadge(reactions, Modifier.offset(y = (-6).dp).padding(horizontal = 10.dp))
        }
    }
}

@Composable
private fun MessageBubble(message: MessageUiItem, anchorDirection: AnchorDirection?) {
    MessageContainer(
        item = message,
        direction = anchorDirection,
        modifier = Modifier.widthIn(max = 320.dp)
    ) {
        Column {
            message.replyTo?.let { replyTo ->
                val onEvent = LocalMessageEvents.current
                ReplyQuote(onClick = { onEvent(MessageEvent.ReplyQuoteClicked(replyTo)) })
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
            if (!message.deleted && (message.edited || message.starred)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    if (message.starred) {
                        AppIcon(star, contentDescription = "Starred", modifier = Modifier.size(12.dp).testTag("starred_${message.id}"))
                    }
                    if (message.edited) {
                        AppText(
                            text = "Edited",
                            style = TextStyle(fontSize = 10.sp, color = Color.Unspecified),
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * The message's content. Types with behaviour go through their binding (`XxxMessageItem`), which
 * connects the stateless item to its own ViewModel; the others are stateless.
 */
@Composable
private fun MessageContent(message: MessageUiItem) {
    when (val content = message.content) {
        is ImageMessage -> ImageMessageUiItem(
            item = content,
            conversationId = message.conversationId,
            modifier = Modifier.width(200.dp)
        )
        is TextMessage -> TextMessageUiItem(item = content, modifier = Modifier.padding(4.dp))
        is VoiceMessage -> VoiceMessageItem(message = message, content = content, modifier = Modifier.padding(4.dp))
        is AudioMessage -> AudioMessageItem(message = message, content = content)
        is VideoMessage -> VideoMessageItem(message = message, content = content)
        is GifMessage -> GifMessageUiItem(item = content)
        is StickerMessage -> StickerMessageUiItem(item = content)
        is DocumentMessage -> DocumentMessageUiItem(item = content, owner = message.owner, conversationId = message.conversationId)
        is LocationMessage -> LocationMessageUiItem(item = content, owner = message.owner)
        is ContactMessage -> ContactMessageUiItem(item = content, owner = message.owner)
        is PollMessage -> PollMessageItem(message = message, content = content)
        is CallMessage -> CallMessageUiItem(item = content, owner = message.owner)
        is SystemMessage -> error("System messages render as SystemMessageItem")
    }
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
        ChatPreview.message(TextMessage("Worth keeping"), starred = true),
        ChatPreview.message(TextMessage("Liked by two people"), reactions = ChatPreview.likes(2)),
        ChatPreview.message(TextMessage("You liked this"), ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ), reactions = ChatPreview.likes(1)),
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
            )
        }
    }
}
