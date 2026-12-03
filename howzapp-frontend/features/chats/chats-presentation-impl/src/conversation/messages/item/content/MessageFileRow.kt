package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.muted
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.tint
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun FileRow(
    icon: ImageVector,
    iconDescription: String?,
    onIconClick: (() -> Unit)?,
    title: String,
    subtitle: String,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.width(230.dp).padding(4.dp)
    ) {
        AppIcon(
            imageVector = icon,
            contentDescription = iconDescription,
            tint = owner.tint(),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(if (onIconClick != null) Modifier.clickable(onClick = onIconClick) else Modifier)
                .padding(6.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            AppText(text = title, style = TextStyle(fontWeight = FontWeight.Medium))
            AppText(text = subtitle, style = TextStyle(color = owner.muted(), fontSize = 11.sp))
        }
    }
}

private data class FileRowPreviewState(val title: String, val subtitle: String, val clickable: Boolean, val owner: OwnerMetadata)

private class FileRowPreviewProvider : PreviewParameterProvider<FileRowPreviewState> {
    override val values = sequenceOf(
        FileRowPreviewState("report.pdf", "2.0 MB · PDF", clickable = false, owner = ChatPreview.other()),
        FileRowPreviewState("Evening Drive", "The Band · 3:35", clickable = true, owner = ChatPreview.other()),
        FileRowPreviewState("A very long file name that does not fit in one line at all.pdf", "Downloading 40%", clickable = true, owner = ChatPreview.you()),
    )
}

@Preview
@Composable
private fun FileRowPreview(@PreviewParameter(FileRowPreviewProvider::class) state: FileRowPreviewState) {
    AppPreview {
        PreviewBubble(state.owner) {
            FileRow(
                icon = document,
                iconDescription = null,
                onIconClick = if (state.clickable) ({}) else null,
                title = state.title,
                subtitle = state.subtitle,
                owner = state.owner
            )
        }
    }
}
