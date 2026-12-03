package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

/**
 * A person's message placed on its side of the list. The first message of a run gets the sender's
 * avatar next to its anchored bubble ([anchorDirection] set); later ones are indented to line up.
 */
@Composable
internal fun ColumnScope.PersonMessageRow(
    message: MessageUiItem,
    owner: OwnerMetadata.Person,
    anchorDirection: AnchorDirection?,
    onJumpToMessage: (String) -> Unit,
) {
    val alignModifier = Modifier.align(
        when (owner) {
            is OwnerMetadata.Person.Other -> Alignment.Start
            is OwnerMetadata.Person.You -> Alignment.End
        }
    )

    anchorDirection?.let { direction ->
        Row(
            modifier = Modifier.then(alignModifier).padding(top = 4.dp)
        ) {
            when (direction) {
                AnchorDirection.LEFT -> {
                    ProfileMarkerItem(profile = owner, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(6.dp))
                    PersonMessageItem(message = message, anchorDirection = direction, onReplyQuoteClick = onJumpToMessage)
                }
                AnchorDirection.RIGHT -> {
                    PersonMessageItem(message = message, anchorDirection = direction, onReplyQuoteClick = onJumpToMessage)
                    Spacer(Modifier.width(6.dp))
                    ProfileMarkerItem(profile = owner, modifier = Modifier.size(40.dp))
                }
            }
        }
    } ?: PersonMessageItem(
        message = message,
        anchorDirection = null,
        onReplyQuoteClick = onJumpToMessage,
        modifier = Modifier
            .then(alignModifier)
            .padding(horizontal = 40.dp)
    )
}

private data class PersonMessageRowPreviewState(val owner: OwnerMetadata.Person, val anchorDirection: AnchorDirection?)

private class PersonMessageRowPreviewProvider : PreviewParameterProvider<PersonMessageRowPreviewState> {
    override val values = sequenceOf(
        PersonMessageRowPreviewState(ChatPreview.other(), AnchorDirection.LEFT),
        PersonMessageRowPreviewState(ChatPreview.other(), null),
        PersonMessageRowPreviewState(ChatPreview.you(), AnchorDirection.RIGHT),
        PersonMessageRowPreviewState(ChatPreview.you(), null),
    )
}

@Preview
@Composable
private fun PersonMessageRowPreview(@PreviewParameter(PersonMessageRowPreviewProvider::class) state: PersonMessageRowPreviewState) {
    AppPreview {
        Column(Modifier.fillMaxWidth()) {
            PersonMessageRow(
                message = ChatPreview.message(TextMessage(ChatPreview.shortText), state.owner),
                owner = state.owner,
                anchorDirection = state.anchorDirection,
                onJumpToMessage = {}
            )
        }
    }
}
