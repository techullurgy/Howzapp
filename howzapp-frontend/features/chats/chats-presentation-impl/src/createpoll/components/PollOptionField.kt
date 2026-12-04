package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollLimits

/** One option's field ("Option 3"), with a cross to remove it when [onRemove] is set. */
@Composable
internal fun PollOptionField(
    index: Int,
    state: TextFieldState,
    enabled: Boolean,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        AppTextField(
            state = state,
            placeholder = "Option ${index + 1}",
            enabled = enabled,
            error = if (state.text.trim().length > PollLimits.MAX_OPTION_LENGTH) "At most ${PollLimits.MAX_OPTION_LENGTH} characters" else null,
            modifier = Modifier.weight(1f).testTag("poll_option_field_$index"),
        )
        if (onRemove != null) {
            AppIcon(
                close,
                contentDescription = "Remove option ${index + 1}",
                modifier = Modifier.padding(start = 4.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onRemove).padding(8.dp),
            )
        }
    }
}

private data class OptionFieldPreviewState(val text: String, val removable: Boolean, val dark: Boolean = false)

private class OptionFieldPreviewProvider : PreviewParameterProvider<OptionFieldPreviewState> {
    override val values = sequenceOf(
        OptionFieldPreviewState("", removable = false),
        OptionFieldPreviewState("Pizza", removable = true),
        OptionFieldPreviewState("x".repeat(PollLimits.MAX_OPTION_LENGTH + 1), removable = true),
        OptionFieldPreviewState("Sushi", removable = true, dark = true),
    )
}

@Preview
@Composable
private fun PollOptionFieldPreview(@PreviewParameter(OptionFieldPreviewProvider::class) state: OptionFieldPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        PollOptionField(2, rememberTextFieldState(state.text), enabled = true, onRemove = if (state.removable) ({}) else null)
    }
}
