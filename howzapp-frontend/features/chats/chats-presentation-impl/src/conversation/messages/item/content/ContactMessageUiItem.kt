package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactCard
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

@Composable
internal fun ContactMessageUiItem(item: ContactMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    CardText(
        title = item.contact.name,
        body = listOfNotNull(item.contact.phoneNumber, item.contact.organization).joinToString("\n"),
        owner = owner,
        modifier = modifier
    )
}

private class ContactPreviewProvider : PreviewParameterProvider<ContactMessage> {
    override val values = sequenceOf(
        ContactMessage(ContactCard("Priya Raman", "+91 98765 43210", "Acme Corp")),
        ContactMessage(ContactCard("Priya Raman", "+91 98765 43210", null)),
    )
}

@Preview
@Composable
private fun ContactMessageUiItemPreview(@PreviewParameter(ContactPreviewProvider::class) item: ContactMessage) {
    AppPreview {
        PreviewBubble(ChatPreview.you()) { ContactMessageUiItem(item, ChatPreview.you()) }
    }
}
