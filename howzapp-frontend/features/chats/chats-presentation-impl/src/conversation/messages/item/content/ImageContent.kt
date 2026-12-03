package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalGridApi
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import androidx.compose.foundation.layout.aspectRatio
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload

@OptIn(ExperimentalGridApi::class)
@Composable
internal fun ImageContent(
    medias: List<Media>,
    conversationId: String?,
    modifier: Modifier = Modifier
) {
    val totalSize = medias.size
    Grid(
        config = {
            when(totalSize) {
                1 -> {
                    row(1f)
                    column(1f)
                }
                2 -> {
                    row(1f)
                    repeat(2) { column(1f / 2) }
                }
                3 -> {
                    row(1f)
                    repeat(3) { column(1f / 3) }
                }
                else -> {
                    repeat(2) { row(1f / 2) }
                    repeat(2) { column(1f / 2) }
                }
            }
            gap(4.dp)
        },
        modifier = modifier
    ) {
        val displayable = medias.take(4)
        val remainingCount = (medias.size - displayable.size).coerceAtLeast(0)

        displayable.forEachIndexed { index, media ->
            Box {
                // Each tile has its own download ViewModel, scoped to this composition.
                key(media.id.id) {
                    ImageTile(conversationId = conversationId, media = media, modifier = Modifier.fillMaxSize())
                }
                if(index == 3 && remainingCount > 0) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(color = Color.Black.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppText(
                            text = "+$remainingCount",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

private class ImageContentCountProvider : PreviewParameterProvider<Int> {
    // 1, 2 and 3 fill one row; 4 is a 2x2 grid; 5 and 6 show the "+N" overlay on the fourth tile.
    override val values = sequenceOf(1, 2, 3, 4, 5, 6)
}

@Preview
@Composable
private fun ImageContentPreview(@PreviewParameter(ImageContentCountProvider::class) count: Int) {
    AppPreview {
        WithPreviewMediaDownload(MediaDownloadStatus.Unsupported) {
            ImageContent(
                medias = List(count) { ChatPreview.media("image_$it") },
                conversationId = ChatPreview.CONVERSATION_ID,
                modifier = Modifier.width(200.dp).aspectRatio(1f)
            )
        }
    }
}
