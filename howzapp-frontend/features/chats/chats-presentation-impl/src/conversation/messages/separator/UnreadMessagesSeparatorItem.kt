package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.separator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem

@Composable
internal fun UnreadMessagesSeparatorItem(
    item: ListItem.Separator.UnreadMessagesSeparator,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color = AppThemeProvider.colors.separatorBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        AppText(
            text = "${item.count} Unread Messages",
            style = TextStyle(
                color = AppThemeProvider.colors.separatorTextColor,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

private class UnreadSeparatorPreviewProvider : PreviewParameterProvider<ListItem.Separator.UnreadMessagesSeparator> {
    override val values = sequenceOf(1, 2, 128).map { ListItem.Separator.UnreadMessagesSeparator(it) }
}

@Preview
@Composable
private fun UnreadMessagesSeparatorItemPreview(@PreviewParameter(UnreadSeparatorPreviewProvider::class) item: ListItem.Separator.UnreadMessagesSeparator) {
    AppPreview { UnreadMessagesSeparatorItem(item) }
}
