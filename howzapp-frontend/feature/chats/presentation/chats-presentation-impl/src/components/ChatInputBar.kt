package com.techullurgy.howzapp.feature.chats.presentation.impl.components

import DefaultVoiceRecorderWrapper
import RecorderCommand
import RecorderStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.attach
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.core.presentation.theme.icons.image
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import com.techullurgy.howzapp.core.ui.filepicker.rememberMultipleFilePickerLauncher
import com.techullurgy.howzapp.core.ui.permissions.AppPermission
import com.techullurgy.howzapp.core.ui.permissions.PermissionStatus
import com.techullurgy.howzapp.core.ui.permissions.rememberPermissionRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ChatInputUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ChatInputViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.rememberConversationViewModelStoreOwner
import kotlinx.coroutines.flow.filter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import retainRecorderPlatformContext

/** Composer backed by its own [ChatInputViewModel]: text, attachments, voice notes and replies. */
@Composable
internal fun ConversationInputBar(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    val owner = checkNotNull(rememberConversationViewModelStoreOwner(key = "input")) {
        "ConversationInputBar must be used inside the conversation screen"
    }
    val viewModel = koinViewModel<ChatInputViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    val imagePicker = rememberMultipleFilePickerLauncher(type = FilePickerType.Image) { files ->
        viewModel.onImagesPicked(files)
    }
    val documentPicker = rememberFilePickerLauncher(type = FilePickerType.All) { file ->
        viewModel.onDocumentPicked(file)
    }

    ChatInputBar(
        state = state,
        onDraftChanged = viewModel::onDraftChanged,
        onSendText = viewModel::onSendText,
        onPickImages = imagePicker::launch,
        onPickDocument = documentPicker::launch,
        onClearReply = viewModel::onClearReply,
        onJumpToReply = viewModel::onJumpToReply,
        onDismissError = viewModel::onDismissError,
        onVoiceRecorded = viewModel::onVoiceRecorded,
        onRecordingFailed = viewModel::onRecordingFailed,
        modifier = modifier
    )
}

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

/**
 * Shows [composer] until recording starts, then a recording row. The recorder lives in this
 * composition and is released with it.
 */
@Composable
private fun VoiceRecorderRow(
    canSendText: Boolean,
    onVoiceRecorded: (filePath: String, durationMs: Long, waveForm: List<Int>) -> Unit,
    onRecordingFailed: (String) -> Unit,
    composer: @Composable (startRecording: () -> Unit) -> Unit
) {
    val recorderContext = retainRecorderPlatformContext()
    val recorder = remember(recorderContext) { DefaultVoiceRecorderWrapper(recorderContext) }
    DisposableEffect(recorder) {
        onDispose { recorder.dispatch(RecorderCommand.Release) }
    }

    val recording = recorder.recordingState.value
    val amplitudes = remember { mutableStateListOf<Int>() }
    var sendWhenStopped by remember { mutableStateOf(false) }

    val permission = rememberPermissionRequest(AppPermission.RecordAudio) { status ->
        if (status == PermissionStatus.Granted) {
            amplitudes.clear()
            recorder.dispatch(RecorderCommand.Start)
        } else {
            onRecordingFailed("Microphone permission is needed for voice notes")
        }
    }

    // Sample the input level while recording, for the voice note's waveform.
    LaunchedEffect(recorder) {
        snapshotFlow { recorder.recordingState.value }
            .filter { it.status == RecorderStatus.RECORDING }
            .collect { amplitudes += (it.amplitude.coerceIn(0f, 1f) * 100).toInt() }
    }

    LaunchedEffect(recording.status, recording.cachedFilePath, sendWhenStopped) {
        val path = recording.cachedFilePath
        if (sendWhenStopped && recording.status == RecorderStatus.STOPPED && path != null) {
            sendWhenStopped = false
            onVoiceRecorded(path, recording.elapsedMs, amplitudes.toList().downsample(MAX_WAVEFORM_BARS))
        }
    }

    LaunchedEffect(recording.error) {
        recording.error?.let { onRecordingFailed(it.message) }
    }

    val isRecording = recording.status == RecorderStatus.RECORDING || recording.status == RecorderStatus.PAUSED
    if (!isRecording) {
        composer { if (!canSendText) permission.launch() }
        return
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconAction(close, "Discard voice note") {
            sendWhenStopped = false
            recorder.dispatch(RecorderCommand.Cancel)
        }
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(AppThemeProvider.colors.onlineIndicatorColor)
        )
        AppText(
            text = formatDuration(recording.elapsedMs),
            style = TextStyle(color = AppThemeProvider.colors.contentColor, fontSize = 16.sp),
            modifier = Modifier.weight(1f)
        )
        RoundAction(send, "Send voice note") {
            sendWhenStopped = true
            recorder.dispatch(RecorderCommand.Stop)
        }
    }
}

@Composable
private fun ReplyPreview(
    reply: MessageUiItem,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            AppText(
                text = reply.owner.senderName(),
                style = TextStyle(color = colors.messageCardYouTintContentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            )
            AppText(
                text = reply.content.previewText(),
                style = TextStyle(color = colors.contentColor, fontSize = 13.sp),
            )
        }
        IconAction(close, "Cancel reply", onClear)
    }
}

@Composable
private fun IconAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    AppIcon(
        imageVector = icon,
        contentDescription = description,
        tint = AppThemeProvider.colors.contentColor,
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick).padding(8.dp).size(24.dp)
    )
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(AppThemeProvider.colors.messageCardYouColor)
            .clickable(onClick = onClick)
    ) {
        AppIcon(
            imageVector = icon,
            contentDescription = description,
            tint = AppThemeProvider.colors.messageCardYouTintContentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun LabeledAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(6.dp)
    ) {
        AppIcon(imageVector = icon, contentDescription = null, tint = AppThemeProvider.colors.contentColor)
        AppText(
            text = label,
            style = TextStyle(color = AppThemeProvider.colors.contentColor, fontSize = 11.sp)
        )
    }
}

private const val MAX_WAVEFORM_BARS = 48

/** Averages [this] down to at most [max] values. */
internal fun List<Int>.downsample(max: Int): List<Int> {
    if (size <= max) return this
    val bucket = size.toDouble() / max
    return List(max) { i ->
        val from = (i * bucket).toInt()
        val to = ((i + 1) * bucket).toInt().coerceAtMost(size).coerceAtLeast(from + 1)
        subList(from, to).average().toInt()
    }
}

internal fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
