package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll.CreatePollScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll.CreatePollUiState

/** One poll composer state plus what is typed in its fields. */
internal data class CreatePollScreenCase(val state: CreatePollUiState, val question: String = "", val options: List<String> = listOf("", ""))

/** Every state of the poll composer. */
internal class CreatePollScreenStates : ScreenPreviewParameterProvider<CreatePollScreenCase>() {
    private val filled = listOf("Pizza", "Sushi", "Tacos")

    override val cases = listOf(
        "Empty" shows CreatePollScreenCase(CreatePollUiState()),
        "Ready to send" shows CreatePollScreenCase(CreatePollUiState(canSend = true, canRemoveOption = true), "Where shall we eat?", filled),
        "Multiple answers" shows CreatePollScreenCase(
            CreatePollUiState(multipleAnswers = true, canSend = true, canRemoveOption = true), "Which days work?", listOf("Mon", "Tue", "Wed", "Thu")
        ),
        "Twelve options" shows CreatePollScreenCase(
            CreatePollUiState(canAddOption = false, canRemoveOption = true, canSend = true), "Pick a month", List(12) { "Month ${it + 1}" }
        ),
        "Option too long" shows CreatePollScreenCase(CreatePollUiState(canRemoveOption = true), "Where?", listOf("Pizza", "x".repeat(105))),
        "Sending" shows CreatePollScreenCase(CreatePollUiState(isSending = true, canRemoveOption = true), "Where shall we eat?", filled),
        "Loading the poll to edit" shows CreatePollScreenCase(CreatePollUiState(isEditing = true, isLoading = true)),
        "Editing a poll" shows CreatePollScreenCase(
            CreatePollUiState(isEditing = true, multipleAnswers = true, canSend = true, canRemoveOption = true), "Which days work?", listOf("Mon", "Tue", "Fri")
        ),
        "Poll can't be edited" shows CreatePollScreenCase(CreatePollUiState(isEditing = true, error = "This poll can't be edited any more.")),
        "Send failed" shows CreatePollScreenCase(
            CreatePollUiState(canSend = true, canRemoveOption = true, error = "Couldn't send the poll: disk full"), "Where shall we eat?", filled
        ),
    )
}

@Preview
@Composable
private fun CreatePollScreenPreview(
    @PreviewParameter(CreatePollScreenStates::class) case: ScreenPreviewCase<CreatePollScreenCase>,
) = CreatePollScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun CreatePollScreenPreviewBody(case: ScreenPreviewCase<CreatePollScreenCase>) {
    ScreenPreview(case) { c ->
        CreatePollScreenContent(
            state = c.state,
            question = rememberTextFieldState(c.question),
            options = c.options.map { rememberTextFieldState(it) },
            onBack = {}, onAddOption = {}, onRemoveOption = {}, onMultipleAnswersChange = {}, onSend = {},
        )
    }
}
