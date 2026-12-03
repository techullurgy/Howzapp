package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.attach
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.core.presentation.theme.icons.image
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun ChatInputBar(
    state: ChatInputUiState,
    onDraftChanged: (String) -> Unit,
    onSendText: () -> Unit,
    onPickImages: () -> Unit,
    onPickDocument: () -> Unit,
    onClearReply: () -> Unit,
    onJumpToReply: () -> Unit,
    onDismissError: () -> Unit,
    onVoiceRecorded: (filePath: String, durationMs: Long, waveForm: List<Int>) -> Unit,
    onRecordingFailed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    var showAttachMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.topBarBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        state.error?.let { message ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                AppText(
                    text = message,
                    style = TextStyle(color = colors.contentColor, fontSize = 12.sp),
                    modifier = Modifier.weight(1f)
                )
                IconAction(close, "Dismiss error", onDismissError)
            }
        }

        state.replyTo?.let { reply ->
            ReplyPreview(
                reply = reply,
                onClick = onJumpToReply,
                onClear = onClearReply,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (showAttachMenu) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
            ) {
                LabeledAction(image, "Images") { showAttachMenu = false; onPickImages() }
                LabeledAction(document, "Document") { showAttachMenu = false; onPickDocument() }
            }
        }

        VoiceRecorderRow(
            canSendText = state.canSendText,
            onVoiceRecorded = onVoiceRecorded,
            onRecordingFailed = onRecordingFailed
        ) { startRecording ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(attach, "Attach") { showAttachMenu = !showAttachMenu }

                BasicTextField(
                    value = state.draftText,
                    onValueChange = onDraftChanged,
                    textStyle = TextStyle(color = colors.contentColor, fontSize = 16.sp),
                    cursorBrush = SolidColor(colors.contentColor),
                    maxLines = 5,
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.backgroundColor)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (state.draftText.isEmpty()) {
                                AppText(
                                    text = if (state.replyTo != null) "Reply" else "Message",
                                    style = TextStyle(color = colors.messageCardOtherMutedContentColor, fontSize = 16.sp)
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                )

                Spacer(Modifier.width(6.dp))

                if (state.canSendText) {
                    RoundAction(send, "Send", onSendText)
                } else {
                    RoundAction(mic, "Record voice note", startRecording)
                }
            }
        }
    }
}

private class ChatInputPreviewProvider : PreviewParameterProvider<ChatInputUiState> {
    override val values = sequenceOf(
        ChatInputUiState(),
        ChatInputUiState(draftText = "Typing a message…"),
        ChatInputUiState(draftText = "Replying to this", replyTo = ChatPreview.message(TextMessage(ChatPreview.longText))),
        ChatInputUiState(draftText = "Sending…", isSending = true),
        ChatInputUiState(draftText = "Could not send", error = "The message could not be queued."),
    )
}

@Preview
@Composable
private fun ChatInputBarPreview(@PreviewParameter(ChatInputPreviewProvider::class) state: ChatInputUiState) {
    AppPreview {
        ChatInputBar(
            state = state,
            onDraftChanged = {},
            onSendText = {},
            onPickImages = {},
            onPickDocument = {},
            onClearReply = {},
            onJumpToReply = {},
            onDismissError = {},
            onVoiceRecorded = { _, _, _ -> },
            onRecordingFailed = {}
        )
    }
}
