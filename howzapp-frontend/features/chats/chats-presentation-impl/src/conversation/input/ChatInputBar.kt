package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import com.techullurgy.howzapp.core.presentation.theme.icons.check_mark
import com.techullurgy.howzapp.core.presentation.theme.icons.poll
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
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
    /** The draft's text, owned by the caller's ViewModel; the text field edits it directly. */
    draft: TextFieldState,
    onSendText: () -> Unit,
    onPickImages: () -> Unit,
    onPickDocument: () -> Unit,
    onClearReply: () -> Unit,
    onJumpToReply: () -> Unit,
    onDismissError: () -> Unit,
    onVoiceRecorded: (filePath: String, durationMs: Long, waveForm: List<Int>) -> Unit,
    onRecordingFailed: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCancelEdit: () -> Unit = {},
    onCreatePoll: () -> Unit = {},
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

        state.editing?.let { editing ->
            EditPreview(originalText = editing.originalText, onCancel = onCancelEdit, modifier = Modifier.padding(bottom = 4.dp))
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
                LabeledAction(poll, "Poll") { showAttachMenu = false; onCreatePoll() }
            }
        }

        VoiceRecorderRow(
            canSendText = state.canSendText,
            onVoiceRecorded = onVoiceRecorded,
            onRecordingFailed = onRecordingFailed
        ) { startRecording ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.editing == null) IconAction(attach, "Attach") { showAttachMenu = !showAttachMenu }

                BasicTextField(
                    state = draft,
                    textStyle = TextStyle(color = colors.contentColor, fontSize = 16.sp),
                    cursorBrush = SolidColor(colors.contentColor),
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
                    decorator = { inner ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.backgroundColor)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (draft.text.isEmpty()) {
                                AppText(
                                    text = when {
                                        state.editing != null -> "Edited message"
                                        state.replyTo != null -> "Reply"
                                        else -> "Message"
                                    },
                                    style = TextStyle(color = colors.messageCardOtherMutedContentColor, fontSize = 16.sp)
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                )

                Spacer(Modifier.width(6.dp))

                if (state.editing != null) {
                    if (state.canSendText) RoundAction(check_mark, "Save edit", onSendText)
                } else if (state.canSendText) {
                    RoundAction(send, "Send", onSendText)
                } else {
                    RoundAction(mic, "Record voice note", startRecording)
                }
            }
        }
    }
}

private data class ChatInputPreviewState(val draft: String, val state: ChatInputUiState)

private class ChatInputPreviewProvider : PreviewParameterProvider<ChatInputPreviewState> {
    override val values = sequenceOf(
        ChatInputPreviewState("", ChatInputUiState()),
        ChatInputPreviewState("Typing a message…", ChatInputUiState(hasDraftText = true)),
        ChatInputPreviewState(
            "Replying to this",
            ChatInputUiState(hasDraftText = true, replyTo = ChatPreview.message(TextMessage(ChatPreview.longText)))
        ),
        ChatInputPreviewState("Sending…", ChatInputUiState(hasDraftText = true, isSending = true)),
        ChatInputPreviewState(
            "On my way, 10 minutes",
            ChatInputUiState(hasDraftText = true, editing = EditingMessage("c1", "m1", 1, ChatPreview.shortText))
        ),
        ChatInputPreviewState("Could not send", ChatInputUiState(hasDraftText = true, error = "The message could not be queued.")),
    )
}

@Preview
@Composable
private fun ChatInputBarPreview(@PreviewParameter(ChatInputPreviewProvider::class) preview: ChatInputPreviewState) {
    AppPreview {
        ChatInputBar(
            state = preview.state,
            // Previews only: in the app the draft comes from ChatInputViewModel.
            draft = rememberTextFieldState(preview.draft),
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
