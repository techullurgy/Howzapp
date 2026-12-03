package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.describe
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

@Composable
internal fun SystemMessageItem(
    item: SystemMessage,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(AppThemeProvider.colors.systemMessageBackgroundColor)
            .padding(4.dp)
    ) {
        AppText(
            text = item.event.describe(),
            style = TextStyle(
                color = AppThemeProvider.colors.systemMessageTextColor,
                textAlign = TextAlign.Center,
                fontSize = 12.sp
            )
        )
    }
}

private class SystemMessagePreviewProvider : PreviewParameterProvider<SystemMessage> {
    override val values = sequenceOf(
        SystemMessage(SystemEvent.UserJoined(UserId("alice"))),
        SystemMessage(SystemEvent.UserLeft(UserId("alice"))),
        SystemMessage(SystemEvent.GroupNameChanged("Old name", "New name")),
        SystemMessage(SystemEvent.GroupIconChanged("https://example.com/icon.png")),
        SystemMessage(SystemEvent.AdminPromoted(UserId("alice"))),
        SystemMessage(SystemEvent.AdminRemoved(UserId("alice"))),
    )
}

@Preview
@Composable
private fun SystemMessageItemPreview(@PreviewParameter(SystemMessagePreviewProvider::class) item: SystemMessage) {
    AppPreview { SystemMessageItem(item) }
}
