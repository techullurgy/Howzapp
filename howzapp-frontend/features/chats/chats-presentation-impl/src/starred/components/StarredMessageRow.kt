package com.techullurgy.howzapp.feature.chats.presentation.impl.starred.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.presentation.impl.starred.StarredMessageUi
import com.techullurgy.howzapp.core.presentation.theme.icons.star

/** A starred message: sender, day, what it says, and the star to unstar it. */
@Composable
internal fun StarredMessageRow(
    item: StarredMessageUi,
    isUnstarring: Boolean,
    onUnstar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val muted = TextStyle(fontSize = 12.sp, color = LocalContentColor.current.copy(alpha = 0.6f))
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        AppAvatar(url = item.senderAvatarUrl, name = item.senderName, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(item.senderName, style = TextStyle(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                AppText(item.dayLabel, style = muted)
            }
            AppText(item.preview, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        AppIcon(
            star,
            contentDescription = "Unstar",
            modifier = Modifier
                .padding(start = 8.dp)
                .testTag("unstar_${item.messageId}")
                .clip(CircleShape)
                .clickable(enabled = !isUnstarring, onClick = onUnstar)
                .alpha(if (isUnstarring) 0.4f else 1f)
                .padding(6.dp),
        )
    }
}

private data class StarredRowPreviewState(val item: StarredMessageUi, val unstarring: Boolean = false, val dark: Boolean = false)

private class StarredRowPreviewProvider : PreviewParameterProvider<StarredRowPreviewState> {
    private val item = StarredMessageUi("m1", 1, "Alice", "https://example.com/alice.jpg", "The door code is 4821", "Today")
    override val values = sequenceOf(
        StarredRowPreviewState(item),
        StarredRowPreviewState(item.copy(senderName = "You", senderAvatarUrl = null, preview = "Photo", dayLabel = "Yesterday")),
        StarredRowPreviewState(item.copy(preview = "A long message ".repeat(20))),
        StarredRowPreviewState(item, unstarring = true),
        StarredRowPreviewState(item, dark = true),
    )
}

@Preview
@Composable
private fun StarredMessageRowPreview(@PreviewParameter(StarredRowPreviewProvider::class) state: StarredRowPreviewState) {
    AppPreview(isDarkTheme = state.dark) { StarredMessageRow(state.item, state.unstarring, onUnstar = {}) }
}
