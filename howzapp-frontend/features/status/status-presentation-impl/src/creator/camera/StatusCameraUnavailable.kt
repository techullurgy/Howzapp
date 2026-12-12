package com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/** The camera step without a camera (none, or permission denied): [text] (tap → [onRetry]) and the gallery buttons. */
@Composable
internal fun StatusCameraUnavailable(
    text: String,
    onRetry: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize().padding(24.dp)
    ) {
        AppText(
            text = text,
            style = TextStyle(color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center),
            modifier = Modifier.clickable(onClick = onRetry)
        )
        listOf("Photo from gallery" to onPickImage, "Video from gallery" to onPickVideo).forEach { (label, onClick) ->
            AppText(
                text = label,
                style = TextStyle(color = Color.White, fontSize = 15.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}

internal object CameraUnavailableTexts {
    const val NO_CAMERA = "The camera is not available here.\nPick a photo or video instead."
    const val DENIED = "Allow camera access to take photos and videos.\nTap to try again."
}

private class StatusCameraUnavailablePreviewProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf(CameraUnavailableTexts.NO_CAMERA, CameraUnavailableTexts.DENIED)
}

@Preview
@Composable
private fun StatusCameraUnavailablePreview(@PreviewParameter(StatusCameraUnavailablePreviewProvider::class) text: String) {
    AppPreview {
        Box(Modifier.size(width = 280.dp, height = 400.dp).background(Color.Black)) {
            StatusCameraUnavailable(text, onRetry = {}, onPickImage = {}, onPickVideo = {})
        }
    }
}
