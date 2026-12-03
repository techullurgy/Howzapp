package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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

/** Pill with the number of unread messages ("99+" above 99). Draws nothing for 0. */
@Composable
internal fun UnreadCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(AppThemeProvider.colors.onlineIndicatorColor)
            .padding(horizontal = 6.dp)
    ) {
        AppText(
            text = unreadCountLabel(count),
            style = TextStyle(color = AppThemeProvider.colors.contentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )
    }
}

internal fun unreadCountLabel(count: Int): String = if (count > 99) "99+" else count.toString()

private class UnreadCountPreviewProvider : PreviewParameterProvider<Int> {
    override val values = sequenceOf(0, 1, 12, 99, 250)
}

@Preview
@Composable
private fun UnreadCountBadgePreview(@PreviewParameter(UnreadCountPreviewProvider::class) count: Int) {
    AppPreview { UnreadCountBadge(count) }
}
