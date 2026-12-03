package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.AnchorDirection
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.PersonMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SelectableMessage(
    message: MessageUiItem,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelection: (MessageUiItem) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val highlight = if (selected) {
        Modifier.background(AppThemeProvider.colors.messageCardYouColor.copy(alpha = 0.25f))
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(highlight)
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelection(message) },
                onLongClick = { onToggleSelection(message) }
            ),
        content = content
    )
}

private data class SelectablePreviewState(val selected: Boolean, val selectionMode: Boolean)

private class SelectablePreviewProvider : PreviewParameterProvider<SelectablePreviewState> {
    override val values = sequenceOf(
        SelectablePreviewState(selected = false, selectionMode = false),
        SelectablePreviewState(selected = false, selectionMode = true),
        SelectablePreviewState(selected = true, selectionMode = true),
    )
}

@Preview
@Composable
private fun SelectableMessagePreview(@PreviewParameter(SelectablePreviewProvider::class) state: SelectablePreviewState) {
    AppPreview {
        val message = ChatPreview.message(TextMessage(ChatPreview.shortText))
        SelectableMessage(message, state.selected, state.selectionMode, onToggleSelection = {}) {
            PersonMessageItem(message, AnchorDirection.LEFT)
        }
    }
}
