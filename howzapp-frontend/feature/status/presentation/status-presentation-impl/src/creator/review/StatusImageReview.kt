package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CaptionBar
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton

/** A photo before posting: the whole photo, a caption field and send; close goes back to the camera. */
@Composable
internal fun StatusImageReview(
    identifier: String,
    caption: TextFieldState,
    isPosting: Boolean,
    onPost: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AppAsyncImage(
            url = identifier,
            contentDescription = "Photo to post",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().testTag("creator_image_preview")
        )
        CreatorIconButton(close, "Discard photo", onClick = onBack, enabled = !isPosting, modifier = Modifier.padding(16.dp))
        CaptionBar(caption = caption, isBusy = isPosting, onSend = onPost, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private class StatusImageReviewPreviewProvider : PreviewParameterProvider<Boolean> {
    // Whether the status is being posted.
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun StatusImageReviewPreview(@PreviewParameter(StatusImageReviewPreviewProvider::class) posting: Boolean) {
    AppPreview {
        StatusImageReview(
            identifier = "https://example.com/photo.jpg",
            caption = rememberTextFieldState(if (posting) "Weekend!" else ""),
            isPosting = posting,
            onPost = {},
            onBack = {},
            modifier = Modifier.size(width = 280.dp, height = 500.dp)
        )
    }
}
