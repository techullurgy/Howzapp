package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.double_tick
import com.techullurgy.howzapp.core.presentation.theme.icons.scheduled
import com.techullurgy.howzapp.core.presentation.theme.icons.single_tick
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata

@Composable
internal fun MessageReceiverStatusIcon(
    status: OwnerMetadata.MessageReceiverStatus,
    mutedContentColor: Color,
    readTickColor: Color,
) {
    Box(
        modifier = Modifier.size(12.dp)
    ) {
        when(status) {
            OwnerMetadata.MessageReceiverStatus.PENDING -> {
                AppIcon(
                    imageVector = scheduled,
                    contentDescription = "Not sent yet",
                    tint = mutedContentColor
                )
            }
            OwnerMetadata.MessageReceiverStatus.SENT -> {
                AppIcon(
                    imageVector = single_tick,
                    contentDescription = null,
                    tint = mutedContentColor
                )
            }
            OwnerMetadata.MessageReceiverStatus.RECEIVED -> {
                AppIcon(
                    imageVector = double_tick,
                    contentDescription = null,
                    tint = mutedContentColor
                )
            }
            OwnerMetadata.MessageReceiverStatus.READ -> {
                AppIcon(
                    imageVector = double_tick,
                    contentDescription = null,
                    tint = readTickColor
                )
            }
        }
    }
}

private class ReceiverStatusProvider : PreviewParameterProvider<OwnerMetadata.MessageReceiverStatus> {
    override val values = OwnerMetadata.MessageReceiverStatus.entries.asSequence()
}

@Preview
@Composable
private fun MessageReceiverStatusIconPreview(@PreviewParameter(ReceiverStatusProvider::class) status: OwnerMetadata.MessageReceiverStatus) {
    AppPreview {
        MessageReceiverStatusIcon(
            status = status,
            mutedContentColor = AppThemeProvider.colors.messageCardYouMutedContentColor,
            readTickColor = AppThemeProvider.colors.readTickColor
        )
    }
}
