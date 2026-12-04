package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/** Who voted for what: each option with its count and the voters' names ([nameOf] falls back to the id). */
@Composable
internal fun PollVotesDialog(poll: PollMessage, nameOf: (UserId) -> String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText(poll.question) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                poll.options.forEach { option ->
                    AppText(
                        "${option.title} · ${option.voters.size} ${if (option.voters.size == 1) "vote" else "votes"}",
                        style = TextStyle(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    if (option.voters.isEmpty()) {
                        AppText("No votes", style = TextStyle(fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.6f)))
                    }
                    option.voters.forEach { voter -> AppText(nameOf(voter), style = TextStyle(fontSize = 14.sp)) }
                }
            }
        },
        confirmButton = { AppButton("Close", onClick = onDismiss, style = AppButtonStyle.Text) },
    )
}

private class PollVotesPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun PollVotesDialogPreview(@PreviewParameter(PollVotesPreviewProvider::class) dark: Boolean) {
    val poll = PollMessage(
        "Where shall we eat?",
        listOf(
            PollOption("a", "Pizza", listOf(UserId("alice"), UserId("me"))),
            PollOption("b", "Sushi", listOf(UserId("bob"))),
            PollOption("c", "Tacos", emptyList()),
        ),
        multipleAnswers = false,
    )
    AppPreview(isDarkTheme = dark) {
        PollVotesDialog(poll, nameOf = { if (it.id == "me") "You" else it.id.replaceFirstChar { c -> c.uppercase() } }, onDismiss = {})
    }
}
