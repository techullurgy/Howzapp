package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction

/** How many people reacted with one emoji. */
@Immutable
internal data class ReactionCountUi(val emoji: String, val count: Int)

/** Reactions grouped by emoji, most used first (ties keep the order they were first used in). */
internal fun List<MessageReaction>.toReactionCounts(): List<ReactionCountUi> =
    groupBy { it.emoji }
        .map { (emoji, reactions) -> ReactionCountUi(emoji, reactions.size) }
        .sortedByDescending { it.count }

/** The reactions under a bubble: up to three emojis, then the total when more than one person reacted. */
@Composable
internal fun MessageReactionsBadge(
    reactions: List<ReactionCountUi>,
    modifier: Modifier = Modifier,
) {
    val total = reactions.sumOf { it.count }
    val emojis = reactions.take(MAX_EMOJIS).joinToString(separator = "") { it.emoji }
    val colors = AppThemeProvider.colors

    AppText(
        text = if (total > 1) "$emojis $total" else emojis,
        style = TextStyle(fontSize = 12.sp, color = colors.contentColor),
        modifier = modifier
            .testTag(MESSAGE_REACTIONS_TAG)
            .clip(RoundedCornerShape(50))
            .background(colors.backgroundColor)
            .border(1.dp, colors.separatorBackgroundColor, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

internal const val MESSAGE_REACTIONS_TAG = "message_reactions"
private const val MAX_EMOJIS = 3

private class ReactionsPreviewProvider : PreviewParameterProvider<List<ReactionCountUi>> {
    override val values = sequenceOf(
        listOf(ReactionCountUi("❤️", 1)),
        listOf(ReactionCountUi("❤️", 3)),
        listOf(ReactionCountUi("❤️", 2), ReactionCountUi("😂", 1), ReactionCountUi("👍", 1), ReactionCountUi("😮", 1)),
    )
}

@Preview
@Composable
private fun MessageReactionsBadgePreview(@PreviewParameter(ReactionsPreviewProvider::class) reactions: List<ReactionCountUi>) {
    AppPreview {
        MessageReactionsBadge(reactions)
    }
}
