package com.techullurgy.howzapp.feature.chats.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.VoiceNoteMessageViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.VoiceNoteUiState
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
        is ImageMessage -> ImageMessageUiItem(item = content, modifier = Modifier.width(200.dp))
        is TextMessage -> TextMessageUiItem(item = content, modifier = Modifier.padding(4.dp))
        is VoiceMessage -> {
            val voiceState = rememberVoiceNoteState(message.id, content.media.url)
            VoiceMessageUiItem(
                item = content,
                owner = message.owner,
                isPlaying = voiceState.state.isPlaying,
                elapsedMs = voiceState.state.elapsedMs,
                onTogglePlay = voiceState.onTogglePlay,
                modifier = Modifier.padding(4.dp)
            )
        }
        is AudioMessage -> {
            val audioState = rememberVoiceNoteState(message.id, content.media.url)
            AudioMessageUiItem(
                item = content,
                owner = message.owner,
                isPlaying = audioState.state.isPlaying,
                elapsedMs = audioState.state.elapsedMs,
                onTogglePlay = audioState.onTogglePlay
            )
        }
        is VideoMessage -> VideoMessageUiItem(item = content, owner = message.owner)
        is GifMessage -> GifMessageUiItem(item = content)
        is StickerMessage -> StickerMessageUiItem(item = content)
        is DocumentMessage -> DocumentMessageUiItem(item = content, owner = message.owner)
        is LocationMessage -> LocationMessageUiItem(item = content, owner = message.owner)
        is ContactMessage -> ContactMessageUiItem(item = content, owner = message.owner)
        is PollMessage -> PollMessageUiItem(item = content, owner = message.owner)
        is CallMessage -> CallMessageUiItem(item = content, owner = message.owner)
        is SystemMessage -> error("System messages render as SystemMessageItem")
    }
}

private class VoiceNoteBinding(val state: VoiceNoteUiState, val onTogglePlay: () -> Unit)

/**
 * The item's own ViewModel (cleared when the item leaves composition); it only observes the
 * conversation's audio coordinator, which keeps playing without it.
 */
@Composable
private fun rememberVoiceNoteState(messageId: String, url: String): VoiceNoteBinding {
    val owner = rememberViewModelStoreOwner()
    val viewModel = koinViewModel<VoiceNoteMessageViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(messageId, url) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    return VoiceNoteBinding(state, viewModel::togglePlayback)
}

@Composable
private fun ReplyQuote(onClick: (() -> Unit)?) {
    AppText(
        text = "↩ Reply to a message",
        style = TextStyle(fontSize = 11.sp, fontStyle = FontStyle.Italic),
        modifier = Modifier
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.12f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}
