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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.techullurgy.howzapp.core.presentation.theme.icons.delete
import com.techullurgy.howzapp.core.presentation.theme.icons.edit
import com.techullurgy.howzapp.core.presentation.theme.icons.reply
import com.techullurgy.howzapp.core.presentation.theme.icons.star
import com.techullurgy.howzapp.core.presentation.theme.icons.star_outline

/** The top bar while messages are selected: count, and reply / edit / star / delete as [actions] allow. */
@Composable
internal fun SelectionTopBar(
    selectedCount: Int,
    actions: SelectionActions,
    onClose: () -> Unit,
    onReply: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit = {},
    onStar: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val colors = AppThemeProvider.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.topBarBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        SelectionAction(close, "Clear selection", onClose)
        AppText(
            text = "$selectedCount",
            style = TextStyle(color = colors.contentColor, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f).padding(start = 8.dp)
        )
        if (actions.canReply) SelectionAction(reply, "Reply", onReply)
        if (actions.canEdit) SelectionAction(edit, "Edit", onEdit)
        if (actions.canStar) {
            if (actions.unstars) SelectionAction(star_outline, "Unstar", onStar) else SelectionAction(star, "Star", onStar)
        }
        if (actions.canDelete) SelectionAction(delete, "Delete", onDelete)
    }
}

@Composable
private fun SelectionAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    AppIcon(
        imageVector = icon,
        contentDescription = label,
        tint = AppThemeProvider.colors.contentColor,
        modifier = Modifier.testTag("selection_$label").clip(CircleShape).clickable(onClick = onClick).padding(8.dp)
    )
}

private data class SelectionTopBarPreviewState(val selectedCount: Int, val actions: SelectionActions)

private class SelectionTopBarPreviewProvider : PreviewParameterProvider<SelectionTopBarPreviewState> {
    override val values = sequenceOf(
        SelectionTopBarPreviewState(1, SelectionActions(canReply = true, canEdit = true, canStar = true, canDeleteForEveryone = true, canDeleteForMe = true)),
        SelectionTopBarPreviewState(1, SelectionActions(canReply = true, canStar = true, unstars = true)),
        SelectionTopBarPreviewState(3, SelectionActions(canStar = true, canDeleteForEveryone = true, canDeleteForMe = true)),
        SelectionTopBarPreviewState(2, SelectionActions()),
    )
}

@Preview
@Composable
private fun SelectionTopBarPreview(@PreviewParameter(SelectionTopBarPreviewProvider::class) state: SelectionTopBarPreviewState) {
    AppPreview { SelectionTopBar(state.selectedCount, state.actions, onClose = {}, onReply = {}) }
}
