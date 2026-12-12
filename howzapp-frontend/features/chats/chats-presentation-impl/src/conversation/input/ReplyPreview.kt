package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.previewText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.senderName
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun ReplyPreview(
    reply: MessageUiItem,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            AppText(
                text = reply.owner.senderName(),
                style = TextStyle(color = colors.messageCardYouTintContentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            )
            AppText(
                text = reply.content.previewText(),
                style = TextStyle(color = colors.contentColor, fontSize = 13.sp),
            )
        }
        IconAction(close, "Cancel reply", onClear)
    }
}

private class ReplyPreviewProvider : PreviewParameterProvider<MessageUiItem> {
    override val values = sequenceOf(
        ChatPreview.message(TextMessage(ChatPreview.shortText)),
        ChatPreview.message(TextMessage(ChatPreview.longText), ChatPreview.you()),
        ChatPreview.message(ImageMessage(listOf(ChatPreview.media()), "Photo caption")),
        ChatPreview.message(VoiceMessage(ChatPreview.media("voice_1", "audio/mp4"), 12, emptyList())),
        ChatPreview.message(DocumentMessage(ChatPreview.media("doc_1", "application/pdf"), "report.pdf", 2_048, "application/pdf")),
    )
}

@Preview
@Composable
private fun ReplyPreviewPreview(@PreviewParameter(ReplyPreviewProvider::class) reply: MessageUiItem) {
    AppPreview { ReplyPreview(reply, onClick = {}, onClear = {}, modifier = Modifier.fillMaxWidth()) }
}
