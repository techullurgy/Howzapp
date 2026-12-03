package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.reply

@Composable
internal fun SelectionTopBar(
    selectedCount: Int,
    canReply: Boolean,
    onClose: () -> Unit,
    onReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.topBarBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        AppIcon(
            imageVector = close,
            contentDescription = "Clear selection",
            tint = colors.contentColor,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(8.dp)
        )
        AppText(
            text = "$selectedCount",
            style = TextStyle(color = colors.contentColor, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f).padding(start = 8.dp)
        )
        if (canReply) {
            AppIcon(
                imageVector = reply,
                contentDescription = "Reply",
                tint = colors.contentColor,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onReply).padding(8.dp)
            )
        }
    }
}

private data class SelectionTopBarPreviewState(val selectedCount: Int, val canReply: Boolean)

private class SelectionTopBarPreviewProvider : PreviewParameterProvider<SelectionTopBarPreviewState> {
    override val values = sequenceOf(
        SelectionTopBarPreviewState(1, canReply = true),
        SelectionTopBarPreviewState(3, canReply = false),
    )
}

@Preview
@Composable
private fun SelectionTopBarPreview(@PreviewParameter(SelectionTopBarPreviewProvider::class) state: SelectionTopBarPreviewState) {
    AppPreview { SelectionTopBar(state.selectedCount, state.canReply, onClose = {}, onReply = {}) }
}
