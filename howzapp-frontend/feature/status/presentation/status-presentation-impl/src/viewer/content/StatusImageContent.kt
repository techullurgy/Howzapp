package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusCaption

@Composable
internal fun StatusImageContent(
    url: String,
    caption: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AppAsyncImage(
            url = url,
            contentDescription = caption ?: "Status image",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        caption?.let { StatusCaption(it, Modifier.align(Alignment.BottomCenter)) }
    }
}

private class StatusImageCaptionProvider : PreviewParameterProvider<String?> {
    override val values = sequenceOf(null, "Sunset at the beach 🌅")
}

@Preview
@Composable
private fun StatusImageContentPreview(@PreviewParameter(StatusImageCaptionProvider::class) caption: String?) {
    AppPreview {
        StatusImageContent(StatusPreview.media.url, caption, Modifier.size(width = 240.dp, height = 400.dp))
    }
}
