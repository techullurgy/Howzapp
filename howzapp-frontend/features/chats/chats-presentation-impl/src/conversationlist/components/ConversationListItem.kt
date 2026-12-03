package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListItemUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationPreviewUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.displayText

/** Avatar, title, last message line, time and unread count of one conversation. */
@Composable
internal fun ConversationListItem(
    item: ConversationListItemUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    val hasUnread = item.unreadCount > 0

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        ConversationAvatar(title = item.title, pictureUrl = item.avatarUrl)

        Spacer(Modifier.width(12.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            AppText(
                text = item.title,
                style = TextStyle(color = colors.contentColor, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = item.preview.displayText,
                style = TextStyle(
                    color = colors.messageCardOtherTintContentColor,
                    fontSize = 14.sp,
                    fontStyle = if (item.preview.kind == ConversationPreviewUi.Kind.Message) FontStyle.Normal else FontStyle.Italic,
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal
                ),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item.timeLabel?.let { time ->
                AppText(
                    text = time,
                    style = TextStyle(
                        color = if (hasUnread) colors.onlineIndicatorColor else colors.messageCardOtherTintContentColor,
                        fontSize = 12.sp
                    ),
                    maxLines = 1
                )
            }
            UnreadCountBadge(item.unreadCount)
        }
    }
}

private class ConversationListItemPreviewProvider : PreviewParameterProvider<ConversationListItemUi> {
    private fun item(
        title: String,
        preview: ConversationPreviewUi,
        unread: Int = 0,
        time: String? = "10:45",
        avatar: String? = null,
    ) = ConversationListItemUi("c_$title", title, avatar, preview, unread, time)

    override val values = sequenceOf(
        // direct: their message, with unread
        item("Alice", ConversationPreviewUi(null, "Are we still meeting at 5?"), unread = 3, avatar = "https://example.com/alice.jpg"),
        // direct: my message
        item("Bob", ConversationPreviewUi("You", "On my way!"), time = "Yesterday"),
        // group: someone else's message
        item("Weekend trip", ConversationPreviewUi("Alice", "Photo"), unread = 120, time = "3 Dec"),
        // group: my message
        item("Family", ConversationPreviewUi("You", "Voice message (0:12)"), time = "14 Nov 2023"),
        // system event, deleted, empty
        item("Book club", ConversationPreviewUi(null, "Carol joined")),
        item("Dave", ConversationPreviewUi("Dave", "This message was deleted", ConversationPreviewUi.Kind.Deleted)),
        item("Erin", ConversationPreviewUi(null, "No messages yet", ConversationPreviewUi.Kind.Empty), time = null),
        // long texts are cut with an ellipsis
        item(
            "A conversation title that is far too long to fit into a single line of the list",
            ConversationPreviewUi("Alice", "A very long last message that has to be truncated so the row keeps its height"),
            unread = 1
        ),
    )
}

@Preview
@Composable
private fun ConversationListItemPreview(@PreviewParameter(ConversationListItemPreviewProvider::class) item: ConversationListItemUi) {
    AppPreview { ConversationListItem(item, onClick = {}) }
}
