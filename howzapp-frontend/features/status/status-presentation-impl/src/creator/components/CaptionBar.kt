package com.techullurgy.howzapp.feature.status.presentation.impl.creator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.techullurgy.howzapp.core.presentation.theme.icons.send

/**
 * The bottom of a photo/video review: a caption field and the send button, which shows progress
 * while [isBusy] (trimming or posting). [caption] is null where there is no caption (voice).
 */
@Composable
internal fun CaptionBar(
    caption: TextFieldState?,
    isBusy: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    sendEnabled: Boolean = true,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(12.dp)
    ) {
        Box(Modifier.weight(1f)) {
            if (caption != null) {
                BasicTextField(
                    state = caption,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                    inputTransformation = InputTransformation.maxLength(MAX_CAPTION_LENGTH),
                    decorator = { field ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xCC212121))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (caption.text.isEmpty()) {
                                AppText("Add a caption…", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp))
                            }
                            field()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("creator_caption")
                )
            }
        }
        if (isBusy) {
            Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
        } else {
            CreatorIconButton(
                icon = send,
                contentDescription = "Post status",
                onClick = onSend,
                enabled = sendEnabled,
                size = 52.dp,
                background = AppThemeProvider.colors.topBarBackgroundColor,
                modifier = Modifier.testTag("creator_send")
            )
        }
    }
}

private const val MAX_CAPTION_LENGTH = 700

private data class CaptionBarPreviewState(val text: String?, val busy: Boolean = false, val enabled: Boolean = true)

private class CaptionBarPreviewProvider : PreviewParameterProvider<CaptionBarPreviewState> {
    override val values = sequenceOf(
        CaptionBarPreviewState(""),
        CaptionBarPreviewState("Sunset at the beach 🌅"),
        CaptionBarPreviewState("Posting…", busy = true),
        CaptionBarPreviewState(null),
        CaptionBarPreviewState("", enabled = false),
    )
}

@Preview
@Composable
private fun CaptionBarPreview(@PreviewParameter(CaptionBarPreviewProvider::class) state: CaptionBarPreviewState) {
    AppPreview {
        Box(Modifier.background(Color.DarkGray)) {
            CaptionBar(
                caption = state.text?.let { rememberTextFieldState(it) },
                isBusy = state.busy,
                onSend = {},
                sendEnabled = state.enabled,
            )
        }
    }
}
