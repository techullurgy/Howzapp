package com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The camera's capture button: tap for a photo, hold to record a video (released → stopped).
 * While [isRecording] it turns red and a ring fills with [recordingProgress] (0..1 of the limit).
 */
@Composable
internal fun StatusShutterButton(
    isRecording: Boolean,
    recordingProgress: Float,
    enabled: Boolean,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnHoldStart by rememberUpdatedState(onHoldStart)
    val currentOnHoldEnd by rememberUpdatedState(onHoldEnd)
    val innerSize by animateDpAsState(if (isRecording) 34.dp else 60.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(80.dp)
            .testTag("creator_shutter")
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        val releasedEarly = withTimeoutOrNull(HOLD_TO_RECORD_MS) { tryAwaitRelease() }
                        if (releasedEarly != null) {
                            if (releasedEarly) currentOnTap()
                        } else {
                            currentOnHoldStart()
                            tryAwaitRelease()
                            currentOnHoldEnd()
                        }
                    }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2
            drawCircle(Color.White.copy(alpha = if (enabled) 1f else 0.5f), radius = size.minDimension / 2 - inset, style = Stroke(stroke))
            if (isRecording) {
                drawArc(
                    color = Color(0xFFE53935),
                    startAngle = -90f,
                    sweepAngle = 360f * recordingProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(if (isRecording) Color(0xFFE53935) else Color.White.copy(alpha = if (enabled) 0.9f else 0.4f))
        )
    }
}

/** How long the button must be held before it records a video instead of taking a photo. */
private const val HOLD_TO_RECORD_MS = 300L

private data class ShutterPreviewState(val recording: Boolean, val progress: Float = 0f, val enabled: Boolean = true)

private class StatusShutterButtonPreviewProvider : PreviewParameterProvider<ShutterPreviewState> {
    override val values = sequenceOf(
        ShutterPreviewState(recording = false),
        ShutterPreviewState(recording = true, progress = 0.4f),
        ShutterPreviewState(recording = false, enabled = false),
    )
}

@Preview
@Composable
private fun StatusShutterButtonPreview(@PreviewParameter(StatusShutterButtonPreviewProvider::class) state: ShutterPreviewState) {
    AppPreview {
        Box(Modifier.background(Color.DarkGray).padding(12.dp)) {
            StatusShutterButton(state.recording, state.progress, state.enabled, onTap = {}, onHoldStart = {}, onHoldEnd = {})
        }
    }
}
