package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.muted
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.tint
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

@Composable
internal fun PollMessageUiItem(item: PollMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    val totalVotes = item.options.sumOf { it.voters.size }.coerceAtLeast(1)
    Column(modifier.width(240.dp).padding(4.dp)) {
        AppText(text = item.question, style = TextStyle(fontWeight = FontWeight.Bold))
        AppText(
            text = if (item.multipleAnswers) "Select one or more" else "Select one",
            style = TextStyle(color = owner.muted(), fontSize = 11.sp)
        )
        item.options.forEach { option ->
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(text = option.title, modifier = Modifier.weight(1f))
                AppText(text = "${option.voters.size}", style = TextStyle(color = owner.muted(), fontSize = 12.sp))
            }
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth(option.voters.size.toFloat() / totalVotes)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(owner.tint())
            )
        }
    }
}

private class PollPreviewProvider : PreviewParameterProvider<PollMessage> {
    private fun options(vararg votes: Int) = votes.mapIndexed { i, n ->
        PollOption("option_$i", "Option ${i + 1}", List(n) { UserId("voter_${i}_$it") })
    }

    override val values = sequenceOf(
        PollMessage("Lunch today?", options(0, 0, 0), multipleAnswers = false),
        PollMessage("Where shall we eat?", options(3, 1, 2), multipleAnswers = false),
        PollMessage("Which days work for you?", options(4, 4, 1, 0), multipleAnswers = true),
    )
}

@Preview
@Composable
private fun PollMessageUiItemPreview(@PreviewParameter(PollPreviewProvider::class) item: PollMessage) {
    AppPreview {
        PreviewBubble(ChatPreview.other()) { PollMessageUiItem(item, ChatPreview.other()) }
    }
}
