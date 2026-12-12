package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun ReplyQuote(onClick: (() -> Unit)?) {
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

private class ReplyQuotePreviewProvider : PreviewParameterProvider<Boolean> {
    // Whether the quote can be tapped to jump to the original message.
    override val values = sequenceOf(true, false)
}

@Preview
@Composable
private fun ReplyQuotePreview(@PreviewParameter(ReplyQuotePreviewProvider::class) clickable: Boolean) {
    AppPreview {
        PreviewBubble(ChatPreview.other()) { ReplyQuote(onClick = if (clickable) ({}) else null) }
    }
}
