package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.tint
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun CardText(title: String, body: String, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    Column(modifier.width(220.dp).padding(4.dp)) {
        AppText(text = title, style = TextStyle(fontWeight = FontWeight.Bold, color = owner.tint()))
        AppText(text = body)
    }
}

private data class CardTextPreviewState(val title: String, val body: String, val owner: OwnerMetadata)

private class CardTextPreviewProvider : PreviewParameterProvider<CardTextPreviewState> {
    override val values = sequenceOf(
        CardTextPreviewState("Location", "Marina Beach, Chennai", ChatPreview.other()),
        CardTextPreviewState("Priya Raman", "+91 98765 43210\nAcme Corp", ChatPreview.you()),
    )
}

@Preview
@Composable
private fun CardTextPreview(@PreviewParameter(CardTextPreviewProvider::class) state: CardTextPreviewState) {
    AppPreview {
        PreviewBubble(state.owner) { CardText(state.title, state.body, state.owner) }
    }
}
