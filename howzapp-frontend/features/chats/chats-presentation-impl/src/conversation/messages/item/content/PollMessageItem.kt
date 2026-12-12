package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.isStored
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.ref
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.rememberMessageItemViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import org.koin.core.parameter.parametersOf

/**
 * Binds a poll to its [PollMessageViewModel]: tap to vote (once it is sent), "View votes" for who voted, and
 * "Close poll" for its sender.
 */
@Composable
internal fun PollMessageItem(
    message: MessageUiItem,
    content: PollMessage,
    modifier: Modifier = Modifier,
) {
    val viewModel = rememberMessageItemViewModel<PollMessageViewModel>(message.id) { parametersOf(message.ref) }
    if (viewModel == null) {
        PollMessageUiItem(item = content, owner = message.owner, modifier = modifier)
        return
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canVote = message.isStored && !message.deleted

    PollMessageUiItem(
        item = content,
        owner = message.owner,
        myChoice = state.myChoice(content),
        onVote = if (canVote) { optionId -> viewModel.onEvent(PollMessageEvent.OptionTapped(content, optionId)) } else null,
        onShowVotes = if (canVote) { { viewModel.onEvent(PollMessageEvent.ShowVotes(content)) } } else null,
        onClosePoll = if (canVote && message.owner is OwnerMetadata.Person.You) { { viewModel.onEvent(PollMessageEvent.CloseTapped) } } else null,
        modifier = modifier,
    )
    if (state.isConfirmingClose) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(PollMessageEvent.CloseDismissed) },
            containerColor = AppThemeProvider.colors.backgroundColor,
            title = { AppText("Close poll?") },
            text = { AppText("The votes so far stay; nobody can vote any more.") },
            confirmButton = {
                AppButton("Close poll", onClick = { viewModel.onEvent(PollMessageEvent.CloseConfirmed) }, style = AppButtonStyle.Text, destructive = true)
            },
            dismissButton = { AppButton("Cancel", onClick = { viewModel.onEvent(PollMessageEvent.CloseDismissed) }, style = AppButtonStyle.Text) },
        )
    }
    if (state.isShowingVotes) {
        PollVotesDialog(
            poll = content,
            nameOf = { id -> state.voterNames[id] ?: id.id },
            onDismiss = { viewModel.onEvent(PollMessageEvent.HideVotes) },
        )
    }
}
