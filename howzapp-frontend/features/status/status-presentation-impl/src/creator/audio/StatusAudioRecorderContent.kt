package com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.stop
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatClock
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton

/** Gradient behind voice statuses, in the creator and the viewer. */
internal val VoiceStatusBackground = Brush.verticalGradient(listOf(Color(0xFF4527A0), Color(0xFF00838F)))

/**
 * Recording a voice status: a big mic button that starts it; while recording, a ring fills
 * towards [maxDurationMs] around a stop button, the mic pulses with the input level, and a
 * cancel button discards it. Recording stops by itself at [maxDurationMs].
 */
@Composable
internal fun StatusAudioRecorderContent(
    isRecording: Boolean,
    elapsedMs: Long,
    amplitude: Float,
    maxDurationMs: Long,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulse by animateFloatAsState(if (isRecording) 1f + amplitude.coerceIn(0f, 1f) * 0.35f else 1f)

    Box(modifier = modifier.fillMaxSize().background(VoiceStatusBackground)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier.align(Alignment.Center)
        ) {
            AppText(
                text = if (isRecording) {
                    "${formatClock(elapsedMs)} / ${formatClock(maxDurationMs)}"
                } else {
                    "Tap to record a voice status\n(up to ${maxDurationMs / 1000} seconds)"
                },
                style = TextStyle(
                    color = Color.White,
                    fontSize = if (isRecording) 28.sp else 16.sp,
                    fontWeight = if (isRecording) FontWeight.Medium else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.testTag("creator_audio_time")
            )

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                // Input level halo.
                Box(
                    Modifier
                        .size(112.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                )
                if (isRecording) {
                    val progress = if (maxDurationMs > 0) elapsedMs.toFloat() / maxDurationMs else 0f
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) Color(0xFFE53935) else Color.White)
                        .clickable(onClick = if (isRecording) onStop else onStart)
                        .testTag(if (isRecording) "creator_audio_stop" else "creator_audio_record")
                ) {
                    AppIcon(
                        imageVector = if (isRecording) stop else mic,
                        contentDescription = if (isRecording) "Stop recording" else "Record",
                        tint = if (isRecording) Color.White else Color(0xFF4527A0),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Row(Modifier.size(height = 44.dp, width = 44.dp)) {
                if (isRecording) {
                    CreatorIconButton(close, "Discard recording", onClick = onCancel, modifier = Modifier.testTag("creator_audio_cancel"))
                }
            }
        }
    }
}

private data class AudioRecorderPreviewState(val recording: Boolean, val elapsedMs: Long = 0, val amplitude: Float = 0f)

private class StatusAudioRecorderContentPreviewProvider : PreviewParameterProvider<AudioRecorderPreviewState> {
    override val values = sequenceOf(
        AudioRecorderPreviewState(recording = false),
        AudioRecorderPreviewState(recording = true, elapsedMs = 12_300, amplitude = 0.6f),
        AudioRecorderPreviewState(recording = true, elapsedMs = 29_000, amplitude = 0.1f),
    )
}

@Preview
@Composable
private fun StatusAudioRecorderContentPreview(@PreviewParameter(StatusAudioRecorderContentPreviewProvider::class) state: AudioRecorderPreviewState) {
    AppPreview {
        StatusAudioRecorderContent(
            isRecording = state.recording,
            elapsedMs = state.elapsedMs,
            amplitude = state.amplitude,
            maxDurationMs = 30_000,
            onStart = {},
            onStop = {},
            onCancel = {},
            modifier = Modifier.size(width = 280.dp, height = 500.dp).padding(0.dp)
        )
    }
}
