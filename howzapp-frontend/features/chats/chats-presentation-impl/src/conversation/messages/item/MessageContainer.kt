package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toLocalDateTime
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.TextMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

@Composable
fun MessageContainer(
    item: MessageUiItem,
    direction: AnchorDirection?,
    modifier: Modifier = Modifier,
    message: @Composable (MessageUiItem) -> Unit
) {
    val containerColor = when(item.owner) {
        is OwnerMetadata.Person.Other -> AppThemeProvider.colors.messageCardOtherColor
        is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouColor
        else -> Color.Unspecified
    }

    val mutedContentColor = when(item.owner) {
        is OwnerMetadata.Person.Other -> AppThemeProvider.colors.messageCardOtherMutedContentColor
        is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouMutedContentColor
        else -> Color.Unspecified
    }

    val readTickColor = AppThemeProvider.colors.readTickColor
    val colors = AppThemeProvider.colors
    val mine = item.owner is OwnerMetadata.Person.You
    val shape = AppThemeProvider.shapes.bubble(mine = mine, tail = direction != null)
    // Yours glow in a soft brand gradient; theirs are frosted glass.
    val fill: Brush = if (mine) {
        Brush.linearGradient(listOf(containerColor, lerp(containerColor, colors.tertiaryColor, if (colors.isDark) 0.35f else 0.22f)))
    } else {
        SolidColor(containerColor)
    }

    Box(
        modifier = modifier
            .dropShadow(shape) {
                radius = 14f
                alpha = if (colors.isDark) 0.35f else 0.12f
                color = if (mine) colors.primaryColor else Color.Black
                offset = Offset(0f, 4f)
            }
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, colors.surfaceBorderColor.copy(alpha = if (mine) 0.25f else 0.6f), shape)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Layout(
            content = {
                Box {
                    message(item)
                }
                // Time + Status (if any)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    val timeString = item.timestamp.toLocalDateTime(TimeZone.currentSystemDefault()).time.format(TIME_FORMAT)

                    AppText(
                        text = timeString,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = mutedContentColor,
                            lineHeight = 10.sp
                        )
                    )
                    if(item.owner is OwnerMetadata.Person.You) {
                        Spacer(Modifier.width(4.dp))
                        MessageReceiverStatusIcon(
                            status = item.owner.deliveryStatus,
                            mutedContentColor = mutedContentColor,
                            readTickColor = readTickColor
                        )
                    }
                }
            }
        ) { measurables, constraints ->
            val mainContent = measurables[0].measure(constraints)
            val subContentConstraints = constraints.copy(
                minWidth = 0,
                maxWidth = mainContent.width
            )
            val subContent = measurables[1].measure(subContentConstraints)
            val totalWidth = maxOf(mainContent.width, subContent.width)
            val totalHeight = mainContent.height + subContent.height
            layout(totalWidth, totalHeight) {
                mainContent.place(0, 0)
                subContent.place(0, mainContent.height)
            }
        }
    }
}

/** Which side a bubble that starts a run of messages points from; its shape gets a tight corner there. */
enum class AnchorDirection {
    LEFT, RIGHT
}

val TIME_FORMAT = LocalTime.Format {
    amPmHour()
    char(':')
    minute()
    char(' ')
    amPmMarker("AM", "PM")
}

private data class ContainerPreviewState(val owner: OwnerMetadata, val direction: AnchorDirection?, val dark: Boolean = false)

private class ContainerPreviewProvider : PreviewParameterProvider<ContainerPreviewState> {
    override val values = sequenceOf(
        ContainerPreviewState(ChatPreview.other(), AnchorDirection.LEFT),
        ContainerPreviewState(ChatPreview.other(), null),
        ContainerPreviewState(ChatPreview.you(OwnerMetadata.MessageReceiverStatus.PENDING), AnchorDirection.RIGHT),
        ContainerPreviewState(ChatPreview.you(OwnerMetadata.MessageReceiverStatus.SENT), AnchorDirection.RIGHT),
        ContainerPreviewState(ChatPreview.you(OwnerMetadata.MessageReceiverStatus.RECEIVED), AnchorDirection.RIGHT),
        ContainerPreviewState(ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ), AnchorDirection.RIGHT),
        ContainerPreviewState(ChatPreview.you(), null, dark = true),
    )
}

@Preview
@Composable
private fun MessageContainerPreview(@PreviewParameter(ContainerPreviewProvider::class) state: ContainerPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        MessageContainer(
            item = ChatPreview.message(TextMessage(ChatPreview.longText), state.owner),
            direction = state.direction,
            modifier = Modifier.widthIn(max = 250.dp)
        ) { TextMessageUiItem(it.content as TextMessage, Modifier.padding(4.dp)) }
    }
}
