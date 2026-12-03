package com.techullurgy.howzapp.feature.status.presentation.impl.creator.text

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.palette
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.StatusTextBackgrounds
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton

/**
 * A text status being written: large centred white text on [backgroundColor]. The palette
 * button switches to the next colour; send appears once there is text. Shows how many characters
 * are left near the limit ([StatusRules.MaxTextLength]).
 */
@Composable
internal fun StatusTextComposer(
    text: TextFieldState,
    backgroundColor: Long,
    canPost: Boolean,
    isPosting: Boolean,
    onNextBackground: () -> Unit,
    onPost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(Color(backgroundColor))
    val length = text.text.length
    // Long texts get a smaller font, like a status viewer would need to fit them.
    val fontSize = when {
        length < 40 -> 32.sp
        length < 120 -> 26.sp
        length < 300 -> 22.sp
        else -> 18.sp
    }

    Box(modifier = modifier.fillMaxSize().background(background)) {
        BasicTextField(
            state = text,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(Color.White),
            inputTransformation = InputTransformation.maxLength(StatusRules.MaxTextLength),
            decorator = { field ->
                Box(contentAlignment = Alignment.Center) {
                    if (text.text.isEmpty()) {
                        AppText(
                            text = "Type a status",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 32.sp,
                                textAlign = TextAlign.Center,
                            )
                        )
                    }
                    field()
                }
            },
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .testTag("status_text_input")
        )

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            val left = StatusRules.MaxTextLength - length
            if (left <= 100) {
                AppText("$left", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CreatorIconButton(palette, "Change background colour", onClick = onNextBackground, modifier = Modifier.testTag("creator_palette"))
                if (isPosting) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    }
                } else if (canPost) {
                    CreatorIconButton(
                        icon = send,
                        contentDescription = "Post status",
                        onClick = onPost,
                        size = 52.dp,
                        background = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.testTag("creator_send")
                    )
                }
            }
        }
    }
}

private data class TextComposerPreviewState(val text: String, val background: Long, val posting: Boolean = false)

private class StatusTextComposerPreviewProvider : PreviewParameterProvider<TextComposerPreviewState> {
    override val values = sequenceOf(
        TextComposerPreviewState("", StatusTextBackgrounds[0]),
        TextComposerPreviewState("Good morning ☀️", StatusTextBackgrounds[1]),
        TextComposerPreviewState("A".repeat(650), StatusTextBackgrounds[3]),
        TextComposerPreviewState("Off to the hills!", StatusTextBackgrounds[4], posting = true),
    )
}

@Preview
@Composable
private fun StatusTextComposerPreview(@PreviewParameter(StatusTextComposerPreviewProvider::class) state: TextComposerPreviewState) {
    AppPreview {
        StatusTextComposer(
            text = rememberTextFieldState(state.text),
            backgroundColor = state.background,
            canPost = state.text.isNotBlank(),
            isPosting = state.posting,
            onNextBackground = {},
            onPost = {},
            modifier = Modifier.size(width = 280.dp, height = 500.dp)
        )
    }
}
