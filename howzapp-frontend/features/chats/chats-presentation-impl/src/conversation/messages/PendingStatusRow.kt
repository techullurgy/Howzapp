package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.delete
import com.techullurgy.howzapp.core.presentation.theme.icons.retry
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun PendingStatusRow(
    item: PendingMessageUiItem,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    val label = when (val state = item.state) {
        PendingSendState.Sending -> "Sending…"
        is PendingSendState.Uploading -> "Uploading ${state.percent}%"
        PendingSendState.WaitingForEarlier -> "Waiting for an earlier message"
        PendingSendState.Failed -> "Not sent"
        PendingSendState.Cancelled -> "Cancelled"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(top = 2.dp, end = 4.dp)
    ) {
        AppText(
            text = label,
            style = TextStyle(color = colors.contentColor.copy(alpha = 0.7f), fontSize = 11.sp)
        )
        if (item.state.canRetryOrDelete) {
            PendingAction(retry, "Retry", onRetry)
            PendingAction(delete, "Delete", onDelete)
        }
    }
}

private class PendingStatusPreviewProvider : PreviewParameterProvider<PendingSendState> {
    override val values = sequenceOf(
        PendingSendState.Sending,
        PendingSendState.Uploading(35),
        PendingSendState.WaitingForEarlier,
        PendingSendState.Failed,
        PendingSendState.Cancelled,
    )
}

@Preview
@Composable
private fun PendingStatusRowPreview(@PreviewParameter(PendingStatusPreviewProvider::class) state: PendingSendState) {
    AppPreview {
        PendingStatusRow(
            item = PendingMessageUiItem(
                outboxId = "outbox_1",
                message = ChatPreview.message(
                    TextMessage(ChatPreview.shortText),
                    ChatPreview.you(OwnerMetadata.MessageReceiverStatus.PENDING)
                ),
                state = state
            ),
            onRetry = {},
            onDelete = {}
        )
    }
}
