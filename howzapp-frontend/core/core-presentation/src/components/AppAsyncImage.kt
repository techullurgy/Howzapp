package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width

@Composable
fun AppAsyncImage(
    url: String,
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

private class AppAsyncImageScaleProvider : PreviewParameterProvider<ContentScale> {
    override val values = sequenceOf(ContentScale.Crop, ContentScale.Fit)
}

/** Previews have no network: the image shows the placeholder the preview frame provides. */
@Preview
@Composable
private fun AppAsyncImagePreview(@PreviewParameter(AppAsyncImageScaleProvider::class) scale: ContentScale) {
    AppPreview {
        AppAsyncImage("https://example.com/photo.jpg", contentDescription = null, contentScale = scale, modifier = Modifier.size(width = 160.dp, height = 90.dp))
    }
}
