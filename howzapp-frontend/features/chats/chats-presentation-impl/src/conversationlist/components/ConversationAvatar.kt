package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.avatarGradient
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * Picture of a conversation in the design's avatar shape, or the first letter of its [title] on the title's own
 * gradient when it has none.
 */
@Composable
internal fun ConversationAvatar(
    title: String,
    pictureUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(AppThemeProvider.shapes.avatar)
            .background(avatarGradient(title))
    ) {
        if (pictureUrl != null) {
            AppAsyncImage(
                url = pictureUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AppText(
                text = title.trim().firstOrNull()?.uppercase() ?: "?",
                style = TextStyle(
                    color = AppThemeProvider.colors.onPrimaryColor,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.42f).sp
                )
            )
        }
    }
}

private data class AvatarPreviewState(val title: String, val pictureUrl: String?)

private class AvatarPreviewProvider : PreviewParameterProvider<AvatarPreviewState> {
    override val values = sequenceOf(
        AvatarPreviewState("Alice", "https://example.com/alice.jpg"),
        AvatarPreviewState("Weekend trip", null),
        AvatarPreviewState("", null),
    )
}

@Preview
@Composable
private fun ConversationAvatarPreview(@PreviewParameter(AvatarPreviewProvider::class) state: AvatarPreviewState) {
    AppPreview { ConversationAvatar(state.title, state.pictureUrl) }
}
