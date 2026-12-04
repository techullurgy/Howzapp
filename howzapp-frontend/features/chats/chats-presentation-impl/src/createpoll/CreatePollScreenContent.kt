package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollLimits
import com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll.components.PollOptionField

/**
 * The poll composer, stateless: question, option fields (add / remove), "Allow multiple answers" and "Send".
 * [CreatePollScreen] binds it to [CreatePollViewModel]; every state is in `screenpreviews/CreatePollScreenPreview`.
 */
@Composable
internal fun CreatePollScreenContent(
    state: CreatePollUiState,
    question: TextFieldState,
    options: List<TextFieldState>,
    onBack: () -> Unit,
    onAddOption: () -> Unit,
    onRemoveOption: (index: Int) -> Unit,
    onMultipleAnswersChange: (Boolean) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !state.isSending && !state.isLoading
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = {
            AppTopBar(title = if (state.isEditing) "Edit poll" else "Create poll", onBack = onBack) {
                AppButton(if (state.isEditing) "Save" else "Send", onClick = onSend, style = AppButtonStyle.Text, enabled = state.canSend, loading = state.isSending, modifier = Modifier.testTag("send_poll"))
            }
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            AppTextField(
                state = question,
                label = "Question",
                placeholder = "Ask a question",
                enabled = enabled,
                singleLine = false,
                error = if (question.text.trim().length > PollLimits.MAX_QUESTION_LENGTH) "At most ${PollLimits.MAX_QUESTION_LENGTH} characters" else null,
                modifier = Modifier.fillMaxWidth().testTag("poll_question"),
            )
            AppText("Options")
            options.forEachIndexed { index, option ->
                PollOptionField(
                    index = index,
                    state = option,
                    enabled = enabled,
                    onRemove = if (state.canRemoveOption) ({ onRemoveOption(index) }) else null,
                )
            }
            if (state.canAddOption) {
                AppButton("Add option", onClick = onAddOption, style = AppButtonStyle.Text, enabled = enabled, modifier = Modifier.testTag("add_option"))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AppText("Allow multiple answers", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.multipleAnswers,
                    onCheckedChange = onMultipleAnswersChange,
                    enabled = enabled && !state.isEditing,
                    colors = SwitchDefaults.colors(checkedTrackColor = AppThemeProvider.colors.topBarBackgroundColor),
                    modifier = Modifier.testTag("multiple_answers"),
                )
            }
            if (state.isEditing) {
                AppText(
                    "Votes for options you keep stay; removed options lose theirs.",
                    style = TextStyle(color = LocalContentColor.current.copy(alpha = 0.6f)),
                )
            }
            state.error?.let { AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor)) }
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/CreatePollScreenPreview`. */
@Preview
@Composable
private fun CreatePollScreenContentPreview() {
    AppPreview {
        CreatePollScreenContent(
            state = CreatePollUiState(canSend = true, canRemoveOption = true),
            question = rememberTextFieldState("Where shall we eat?"),
            options = listOf(rememberTextFieldState("Pizza"), rememberTextFieldState("Sushi"), rememberTextFieldState("Tacos")),
            onBack = {}, onAddOption = {}, onRemoveOption = {}, onMultipleAnswersChange = {}, onSend = {},
        )
    }
}
