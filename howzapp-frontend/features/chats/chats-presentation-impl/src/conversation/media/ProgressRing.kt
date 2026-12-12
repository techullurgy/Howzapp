package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background

@Composable
internal fun ProgressRing(progress: Float?) {
    Canvas(Modifier.size(40.dp)) {
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
        drawArc(
            color = Color.White.copy(alpha = 0.3f),
            startAngle = 0f, sweepAngle = 360f, useCenter = false,
            topLeft = Offset(inset, inset), size = arcSize, style = stroke
        )
        drawArc(
            color = Color.White,
            startAngle = -90f,
            // Unknown size: a fixed quarter ring, so something is visibly in progress.
            sweepAngle = 360f * (progress ?: 0.25f).coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset), size = arcSize, style = stroke
        )
    }
}

private class ProgressRingPreviewProvider : PreviewParameterProvider<Float?> {
    override val values = sequenceOf(null, 0f, 0.25f, 0.6f, 1f)
}

@Preview
@Composable
private fun ProgressRingPreview(@PreviewParameter(ProgressRingPreviewProvider::class) progress: Float?) {
    AppPreview {
        Box(Modifier.background(Color.Black.copy(alpha = 0.55f)).padding(8.dp)) { ProgressRing(progress) }
    }
}
