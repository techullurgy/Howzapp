package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.rememberMessageItemViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import org.koin.core.parameter.parametersOf

/** Binds a video message to its [VideoMessageViewModel]: tapping it opens the player when it can. */
@Composable
internal fun VideoMessageItem(
    message: MessageUiItem,
    content: VideoMessage,
    modifier: Modifier = Modifier,
) {
    val viewModel = rememberMessageItemViewModel<VideoMessageViewModel>(message.id) { parametersOf(message.id) }
    val canOpen = viewModel?.state?.collectAsStateWithLifecycle()?.value?.canOpen == true

    VideoMessageUiItem(
        item = content,
        owner = message.owner,
        conversationId = message.conversationId,
        onOpen = if (canOpen) { { viewModel?.onEvent(VideoMessageEvent.Open) } } else null,
        modifier = modifier
    )
}
