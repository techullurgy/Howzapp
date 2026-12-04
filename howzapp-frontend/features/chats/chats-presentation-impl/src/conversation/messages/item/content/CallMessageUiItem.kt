package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.icons.call
import com.techullurgy.howzapp.core.presentation.theme.icons.videocam
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.label
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun CallMessageUiItem(item: CallMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    val missed = item.callType == CallType.MISSED_AUDIO || item.callType == CallType.MISSED_VIDEO
    val video = item.callType == CallType.VIDEO || item.callType == CallType.MISSED_VIDEO
    FileRow(
        icon = if (video) videocam else call,
        iconDescription = null,
        onIconClick = null,
        title = item.callType.label(),
        subtitle = if (missed) "Tap to call back" else formatDuration(item.durationSeconds * 1000L),
        owner = owner,
        modifier = modifier
    )
}

private data class CallPreviewState(val type: CallType, val owner: OwnerMetadata, val durationSeconds: Int)

private class CallPreviewProvider : PreviewParameterProvider<CallPreviewState> {
    override val values = sequenceOf(
        CallPreviewState(CallType.AUDIO, ChatPreview.other(), 125),
        CallPreviewState(CallType.VIDEO, ChatPreview.you(), 3_725),
        CallPreviewState(CallType.MISSED_AUDIO, ChatPreview.other(), 0),
        CallPreviewState(CallType.MISSED_VIDEO, ChatPreview.other(), 0),
    )
}

@Preview
@Composable
private fun CallMessageUiItemPreview(@PreviewParameter(CallPreviewProvider::class) state: CallPreviewState) {
    AppPreview {
        PreviewBubble(state.owner) {
            CallMessageUiItem(CallMessage(state.type, state.durationSeconds), state.owner)
        }
    }
}
