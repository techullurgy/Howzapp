package com.techullurgy.howzapp.feature.status.presentation.impl.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview

/** A round profile picture, or the first letter of [name] when there is none. */
@Composable
internal fun StatusAvatar(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl != null) {
            AppAsyncImage(
                url = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            AppText(
                text = name.firstOrNull()?.uppercase().orEmpty(),
                style = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value / 2).sp)
            )
        }
    }
}

private data class StatusAvatarPreviewState(val name: String, val avatarUrl: String?, val size: Dp = 36.dp)

private class StatusAvatarPreviewProvider : PreviewParameterProvider<StatusAvatarPreviewState> {
    override val values = sequenceOf(
        StatusAvatarPreviewState("Alice", "https://example.com/alice.jpg"),
        StatusAvatarPreviewState("Bob", null), // initial on a coloured circle
        StatusAvatarPreviewState("Alice", "https://example.com/alice.jpg", size = 64.dp),
        StatusAvatarPreviewState("", null),
    )
}

@Preview
@Composable
private fun StatusAvatarPreview(@PreviewParameter(StatusAvatarPreviewProvider::class) state: StatusAvatarPreviewState) {
    AppPreview { StatusAvatar(state.name, state.avatarUrl, size = state.size) }
}
