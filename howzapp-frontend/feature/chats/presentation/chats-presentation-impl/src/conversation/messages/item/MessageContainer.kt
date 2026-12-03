package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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

    Box(
        modifier = modifier
            .drawBehind {
                if (direction != null) {
                    drawOutline(
                        outline = BubbleShape(
                            direction
                        ).createOutline(size, LayoutDirection.Ltr, this),
                        color = containerColor
                    )
                } else {
                    drawRoundRect(
                        color = containerColor,
                        cornerRadius = CornerRadius(20f)
                    )
                }
            }
            .innerShadow(if(direction != null) BubbleShape(
                direction
            ) else RectangleShape) {
                spread = 8f
                alpha = 0.4f
                radius = 10f
                color = Color.Black
            }
            .padding(4.dp)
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

class BubbleShape(private val direction: AnchorDirection): Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = with(density) {
            Path().apply {
                when (direction) {
                    AnchorDirection.LEFT -> {
                        moveTo((-10).dp.toPx(), 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        lineTo(0f, 10.dp.toPx())
                        close()
                    }

                    AnchorDirection.RIGHT -> {
                        moveTo(size.width + 10.dp.toPx(), 0f)
                        lineTo(0f, 0f)
                        lineTo(0f, size.height)
                        lineTo(size.width, size.height)
                        lineTo(size.width, 10.dp.toPx())
                        close()
                    }
                }
            }
        }
        return Outline.Generic(path = path)
    }
}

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
