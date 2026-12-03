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
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

/**
 * The bubble's whole-message gestures and its selected highlight. It only reports taps, double taps
 * and long-presses; what they mean (select, toggle selection) is decided by the event handler.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SelectableMessage(
    selected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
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
                onClick = onTap,
                onLongClick = onLongPress,
                onDoubleClick = onDoubleTap
            ),
        content = content
    )
}

private class SelectablePreviewProvider : PreviewParameterProvider<Boolean> {
    // Whether the message is selected (highlighted).
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun SelectableMessagePreview(@PreviewParameter(SelectablePreviewProvider::class) selected: Boolean) {
    AppPreview {
        val message = ChatPreview.message(TextMessage(ChatPreview.shortText))
        SelectableMessage(selected = selected, onTap = {}, onLongPress = {}, onDoubleTap = {}) {
            PersonMessageItem(message, AnchorDirection.LEFT)
        }
    }
}
