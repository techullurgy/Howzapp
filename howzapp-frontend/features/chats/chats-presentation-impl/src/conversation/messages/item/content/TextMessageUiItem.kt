package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun TextMessageUiItem(
    item: TextMessage,
    modifier: Modifier = Modifier
) {
    AppText(
        text = item.text,
        modifier = modifier
    )
}

private data class TextPreviewState(val text: String, val owner: OwnerMetadata, val dark: Boolean = false)

private class TextPreviewProvider : PreviewParameterProvider<TextPreviewState> {
    override val values = sequenceOf(
        TextPreviewState(ChatPreview.shortText, ChatPreview.other()),
        TextPreviewState(ChatPreview.longText, ChatPreview.other()),
        TextPreviewState(ChatPreview.shortText, ChatPreview.you()),
        TextPreviewState(ChatPreview.longText, ChatPreview.you(), dark = true),
        TextPreviewState("Line one\nLine two\n\nLine four", ChatPreview.other()),
    )
}

@Preview
@Composable
private fun TextMessageUiItemPreview(@PreviewParameter(TextPreviewProvider::class) state: TextPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        PreviewBubble(state.owner) {
            TextMessageUiItem(TextMessage(state.text), Modifier.padding(4.dp))
        }
    }
}
