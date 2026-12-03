package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview

@Composable
internal fun HeaderProfilePicture(
    pictureUrl: String?,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors

    Box(
        modifier = modifier
            .drawWithContent {
                if (isOnline) {
                    drawWithOnlineIndicator(6.dp.toPx(), colors.onlineIndicatorColor)
                } else drawContent()
            }
            .clip(CircleShape)
    ) {
        pictureUrl?.let {
            AppAsyncImage(
                url = pictureUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun ContentDrawScope.drawWithOnlineIndicator(
    radius: Float,
    indicatorColor: Color
) {
    drawIntoCanvas { canvas ->
        canvas.withSaveLayer(
            bounds = size.toRect(),
            paint = Paint()
        ) {
            drawContent()

            val degree = 45f
            val x = (size.width / 2f) * cos(degree * (PI/180.0)).toFloat()
            val y = (size.width / 2f) * sin(degree * (PI/180.0)).toFloat()

            withTransform(
                transformBlock = {
                    translate(center.x, center.y)
                }
            ) {
                drawCircle(
                    color = Color.Black,
                    radius = radius + 2.dp.toPx(),
                    center = Offset(x,y),
                    blendMode = BlendMode.Clear
                )

                drawCircle(
                    color = indicatorColor,
                    radius = radius,
                    center = Offset(x,y)
                )
            }
        }
    }
}

private data class HeaderPicturePreviewState(val pictureUrl: String?, val isOnline: Boolean)

private class HeaderPicturePreviewProvider : PreviewParameterProvider<HeaderPicturePreviewState> {
    override val values = sequenceOf(
        HeaderPicturePreviewState("https://example.com/alice.jpg", isOnline = false),
        HeaderPicturePreviewState("https://example.com/alice.jpg", isOnline = true),
        HeaderPicturePreviewState(null, isOnline = false),
        HeaderPicturePreviewState(null, isOnline = true),
    )
}

@Preview
@Composable
private fun HeaderProfilePicturePreview(@PreviewParameter(HeaderPicturePreviewProvider::class) state: HeaderPicturePreviewState) {
    AppPreview { HeaderProfilePicture(state.pictureUrl, state.isOnline, Modifier.size(40.dp)) }
}
