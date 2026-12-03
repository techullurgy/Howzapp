package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun StickerMessageUiItem(item: StickerMessage, modifier: Modifier = Modifier) {
    AppAsyncImage(
        url = item.media.url,
        contentDescription = "Sticker",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(140.dp)
    )
}

private class StickerPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun StickerMessageUiItemPreview(@PreviewParameter(StickerPreviewProvider::class) animated: Boolean) {
    AppPreview {
        StickerMessageUiItem(StickerMessage(ChatPreview.media("sticker_1", "image/webp", 40_000), animated))
    }
}
