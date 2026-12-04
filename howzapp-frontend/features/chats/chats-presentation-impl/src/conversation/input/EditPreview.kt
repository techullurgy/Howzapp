package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.edit
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

/** Above the composer while one of your messages is edited: its original text, and a cross to stop editing. */
@Composable
internal fun EditPreview(
    originalText: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.backgroundColor)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        AppIcon(edit, contentDescription = null, tint = colors.messageCardYouTintContentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            AppText(
                text = "Edit message",
                style = TextStyle(color = colors.messageCardYouTintContentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            )
            AppText(
                text = originalText,
                style = TextStyle(color = colors.contentColor, fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconAction(close, "Cancel edit", onCancel)
    }
}

private class EditPreviewProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf(ChatPreview.shortText, ChatPreview.longText)
}

@Preview
@Composable
private fun EditPreviewPreview(@PreviewParameter(EditPreviewProvider::class) text: String) {
    AppPreview { EditPreview(text, onCancel = {}) }
}
