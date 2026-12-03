package com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio

import DefaultVoiceRecorderWrapper
import RecorderCommand
import RecorderConfig
import RecorderStatus
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.ui.permissions.AppPermission
import com.techullurgy.howzapp.core.ui.permissions.PermissionStatus
import com.techullurgy.howzapp.core.ui.permissions.rememberPermissionRequest
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import retainRecorderPlatformContext

/**
 * The voice step. Owns the recorder (released when this leaves), configured with a
 * [StatusRules.MaxAudioDuration] timeout: reaching it stops the recording and keeps it, exactly
 * like the stop button. A finished recording goes to [onRecorded].
 */
@Composable
internal fun StatusAudioCapture(
    onRecorded: (filePath: String, durationMs: Long) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnRecorded by rememberUpdatedState(onRecorded)
    val currentOnError by rememberUpdatedState(onError)
    val maxDurationMs = StatusRules.MaxAudioDuration.inWholeMilliseconds

    val context = retainRecorderPlatformContext()
    val recorder = remember(context) {
        DefaultVoiceRecorderWrapper(context, config = RecorderConfig(timeoutMs = maxDurationMs))
    }
    DisposableEffect(recorder) {
        onDispose { recorder.dispatch(RecorderCommand.Release) }
    }
    val state by recorder.recordingState

    val permission = rememberPermissionRequest(AppPermission.RecordAudio) { status ->
        if (status == PermissionStatus.Granted) {
            recorder.dispatch(RecorderCommand.Start)
        } else {
            currentOnError("Allow microphone access to record a voice status")
        }
    }

    LaunchedEffect(state.status, state.cachedFilePath) {
        val path = state.cachedFilePath
        if (state.status == RecorderStatus.STOPPED && path != null) currentOnRecorded(path, state.elapsedMs)
    }
    LaunchedEffect(state.error) {
        state.error?.let { currentOnError(it.message) }
    }

    StatusAudioRecorderContent(
        isRecording = state.status == RecorderStatus.RECORDING || state.status == RecorderStatus.PAUSED,
        elapsedMs = state.elapsedMs,
        amplitude = state.amplitude,
        maxDurationMs = maxDurationMs,
        onStart = permission::launch,
        onStop = { recorder.dispatch(RecorderCommand.Stop) },
        onCancel = { recorder.dispatch(RecorderCommand.Cancel) },
        modifier = modifier,
    )
}
