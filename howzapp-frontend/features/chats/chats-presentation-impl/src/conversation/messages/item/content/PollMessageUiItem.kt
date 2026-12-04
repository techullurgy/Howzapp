package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.check_mark
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.muted
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.tint
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/**
 * A poll: question, how to answer, and each option with its votes. [myChoice] options are ticked. With [onVote] the
 * options are tappable (round marks for one answer, square for several); [onShowVotes] adds "View votes" and
 * [onClosePoll] (its sender) "Close poll". A closed poll says so and takes no votes.
 */
@Composable
internal fun PollMessageUiItem(
    item: PollMessage,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier,
    myChoice: Set<String> = emptySet(),
    onVote: ((optionId: String) -> Unit)? = null,
    onShowVotes: (() -> Unit)? = null,
    onClosePoll: (() -> Unit)? = null,
) {
    val voteHandler = onVote.takeUnless { item.closed }
    val totalVotes = item.options.sumOf { it.voters.size }
    Column(modifier.width(240.dp).padding(4.dp)) {
        AppText(text = item.question, style = TextStyle(fontWeight = FontWeight.Bold))
        AppText(
            text = when {
                item.closed -> "Poll closed"
                item.multipleAnswers -> "Select one or more"
                else -> "Select one"
            },
            style = TextStyle(color = owner.muted(), fontSize = 11.sp)
        )
        item.options.forEach { option ->
            val chosen = option.id in myChoice
            Column(
                Modifier
                    .padding(top = 6.dp)
                    .testTag("poll_option_${option.id}")
                    .then(if (voteHandler != null) Modifier.clickable { voteHandler(option.id) } else Modifier)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (voteHandler != null || chosen) {
                        ChoiceMark(chosen = chosen, square = item.multipleAnswers, color = owner.tint())
                        Spacer(Modifier.width(6.dp))
                    }
                    AppText(text = option.title, modifier = Modifier.weight(1f))
                    AppText(text = "${option.voters.size}", style = TextStyle(color = owner.muted(), fontSize = 12.sp))
                }
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth(option.voters.size.toFloat() / totalVotes.coerceAtLeast(1))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(owner.tint())
                )
            }
        }
        if (onClosePoll != null && !item.closed) {
            AppText(
                text = "Close poll",
                style = TextStyle(color = owner.tint(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("poll_close").clickable(onClick = onClosePoll)
            )
        }
        if (onShowVotes != null && totalVotes > 0) {
            AppText(
                text = "View votes",
                style = TextStyle(color = owner.tint(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("poll_view_votes").clickable(onClick = onShowVotes)
            )
        }
    }
}

@Composable
private fun ChoiceMark(chosen: Boolean, square: Boolean, color: Color) {
    val shape = if (square) RoundedCornerShape(3.dp) else CircleShape
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(18.dp)
            .clip(shape)
            .then(if (chosen) Modifier.background(color) else Modifier.border(1.5.dp, color, shape))
    ) {
        if (chosen) AppIcon(check_mark, contentDescription = "Your vote", tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

private data class PollPreviewState(
    val poll: PollMessage,
    val myChoice: Set<String> = emptySet(),
    val interactive: Boolean = true,
    val mine: Boolean = false,
)

private class PollPreviewProvider : PreviewParameterProvider<PollPreviewState> {
    private fun options(vararg votes: Int) = votes.mapIndexed { i, n ->
        PollOption("option_$i", "Option ${i + 1}", List(n) { UserId("voter_${i}_$it") })
    }

    override val values = sequenceOf(
        PollPreviewState(PollMessage("Lunch today?", options(0, 0, 0), multipleAnswers = false)),
        PollPreviewState(PollMessage("Where shall we eat?", options(3, 1, 2), multipleAnswers = false), myChoice = setOf("option_0")),
        PollPreviewState(PollMessage("Which days work for you?", options(4, 4, 1, 0), multipleAnswers = true), myChoice = setOf("option_0", "option_1")),
        PollPreviewState(PollMessage("Read only (being sent)", options(0, 0), multipleAnswers = false), interactive = false),
        PollPreviewState(PollMessage("Your poll", options(2, 1), multipleAnswers = false), mine = true),
        PollPreviewState(PollMessage("Closed", options(2, 1), multipleAnswers = false, closed = true), myChoice = setOf("option_0")),
    )
}

@Preview
@Composable
private fun PollMessageUiItemPreview(@PreviewParameter(PollPreviewProvider::class) state: PollPreviewState) {
    AppPreview {
        PreviewBubble(ChatPreview.other()) {
            PollMessageUiItem(
                state.poll,
                ChatPreview.other(),
                myChoice = state.myChoice,
                onVote = if (state.interactive) ({}) else null,
                onShowVotes = if (state.interactive) ({}) else null,
                onClosePoll = if (state.mine) ({}) else null,
            )
        }
    }
}
