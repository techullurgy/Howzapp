package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun LocationMessageUiItem(item: LocationMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    CardText(
        title = if (item.liveDurationSeconds != null) "Live location" else "Location",
        body = item.address ?: "${item.latitude.format5()}, ${item.longitude.format5()}",
        owner = owner,
        modifier = modifier
    )
}

private fun Double.format5(): String = (kotlin.math.round(this * 100_000) / 100_000).toString()

private class LocationPreviewProvider : PreviewParameterProvider<LocationMessage> {
    override val values = sequenceOf(
        LocationMessage(13.0827, 80.2707, "Marina Beach, Chennai", null),
        LocationMessage(13.0827, 80.2707, null, null),
        LocationMessage(13.0827, 80.2707, "Sharing live for 15 min", 900),
    )
}

@Preview
@Composable
private fun LocationMessageUiItemPreview(@PreviewParameter(LocationPreviewProvider::class) item: LocationMessage) {
    AppPreview {
        PreviewBubble(ChatPreview.other()) { LocationMessageUiItem(item, ChatPreview.other()) }
    }
}
