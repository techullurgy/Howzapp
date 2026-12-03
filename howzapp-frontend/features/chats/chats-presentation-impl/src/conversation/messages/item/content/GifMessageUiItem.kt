package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import androidx.compose.ui.tooling.preview.Preview
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun GifMessageUiItem(item: GifMessage, modifier: Modifier = Modifier) {
    AppAsyncImage(
        url = item.media.url,
        contentDescription = "GIF",
        contentScale = ContentScale.Crop,
        modifier = modifier.size(200.dp).clip(RoundedCornerShape(12.dp))
    )
}

@Preview
@Composable
private fun GifMessageUiItemPreview() {
    AppPreview {
        GifMessageUiItem(GifMessage(ChatPreview.media("gif_1", "image/gif", 800_000)))
    }
}
