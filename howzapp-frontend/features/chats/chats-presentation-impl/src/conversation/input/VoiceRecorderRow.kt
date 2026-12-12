package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import DefaultVoiceRecorderWrapper
import RecorderCommand
import RecorderPlatformContext
import RecorderStatus
import VoiceRecorderWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.core.ui.permissions.AppPermission
import com.techullurgy.howzapp.core.ui.permissions.PermissionStatus
import com.techullurgy.howzapp.core.ui.permissions.rememberPermissionRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import retainRecorderPlatformContext

/**
 * Shows [composer] until recording starts, then a recording row. The recorder lives in this
 * composition and is released with it.
 */
@Composable
internal fun VoiceRecorderRow(
    canSendText: Boolean,
    onVoiceRecorded: (filePath: String, durationMs: Long, waveForm: List<Int>) -> Unit,
    onRecordingFailed: (String) -> Unit,
    composer: @Composable (startRecording: () -> Unit) -> Unit
) {
    val recorder = rememberVoiceRecorder()

    DisposableEffect(recorder) {
        onDispose { recorder.dispatch(RecorderCommand.Release) }
    }

    (val status, val elapsedMs, val path = cachedFilePath, val error) = recorder.recordingState.value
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

    LaunchedEffect(status, path, sendWhenStopped) {
        if (sendWhenStopped && status == RecorderStatus.STOPPED && path != null) {
            sendWhenStopped = false
            onVoiceRecorded(path, elapsedMs, amplitudes.toList().downsample(MAX_WAVEFORM_BARS))
        }
    }

    LaunchedEffect(error) {
        error?.let { onRecordingFailed(it.message) }
    }

    val isRecording = status == RecorderStatus.RECORDING || status == RecorderStatus.PAUSED
    if (!isRecording) {
        composer { if (!canSendText) permission.launch() }
        return
    }

    VoiceRecorderRow(
        elapsedMs = elapsedMs,
        onDiscard = {
            sendWhenStopped = false
            recorder.dispatch(RecorderCommand.Cancel)
        },
        onSend = {
            sendWhenStopped = true
            recorder.dispatch(RecorderCommand.Stop)
        }
    )
}

@Composable
private fun VoiceRecorderRow(
    elapsedMs: Long,
    onDiscard: () -> Unit,
    onSend: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconAction(close, "Discard voice note", onDiscard)
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(AppThemeProvider.colors.onlineIndicatorColor)
        )
        AppText(
            text = formatDuration(elapsedMs),
            style = TextStyle(color = AppThemeProvider.colors.contentColor, fontSize = 16.sp),
            modifier = Modifier.weight(1f)
        )
        RoundAction(send, "Send voice note", onSend)
    }
}

@Composable
private fun rememberVoiceRecorder(
    context: RecorderPlatformContext = retainRecorderPlatformContext(),
): VoiceRecorderWrapper {
    val isInPreview = LocalInspectionMode.current

    return remember(context, isInPreview) {
        if(isInPreview) {
            DefaultVoiceRecorderWrapper(context, mainDispatcher = Dispatchers.Unconfined)
        } else {
            DefaultVoiceRecorderWrapper(context)
        }
    }
}

private const val MAX_WAVEFORM_BARS = 48

private class VoiceRecorderRowPreviewProvider : PreviewParameterProvider<Boolean> {
    // Whether the composer has text to send (the mic is then replaced by the send button).
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun VoiceRecorderRowPreview(@PreviewParameter(VoiceRecorderRowPreviewProvider::class) canSendText: Boolean) {
    AppPreview {
        VoiceRecorderRow(
            canSendText = canSendText,
            onVoiceRecorded = { _, _, _ -> },
            onRecordingFailed = {}
        ) { startRecording ->
            IconAction(if (canSendText) send else mic, if (canSendText) "Send" else "Record", startRecording)
        }
    }
}

@Preview
@Composable
private fun VoiceRecorderRowPreview() {
    AppPreview {
        VoiceRecorderRow(
            elapsedMs = 3000,
            onDiscard = {},
            onSend = {}
        )
    }
}