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
internal fun DateSeparatorItem(
    item: ListItem.Separator.DateSeparator,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color = AppThemeProvider.colors.separatorBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        AppText(
            text = item.date,
            style = TextStyle(
                color = AppThemeProvider.colors.separatorTextColor,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
/* background: linear-gradient(120deg, #d29628 4%, #8f36d9 55%, #4ec63f 92%);   */

private class DateSeparatorPreviewProvider : PreviewParameterProvider<ListItem.Separator.DateSeparator> {
    override val values = sequenceOf("Today", "Yesterday", "14 Nov 2023").map { ListItem.Separator.DateSeparator(it) }
}

@Preview
@Composable
private fun DateSeparatorItemPreview(@PreviewParameter(DateSeparatorPreviewProvider::class) item: ListItem.Separator.DateSeparator) {
    AppPreview { DateSeparatorItem(item) }
}
