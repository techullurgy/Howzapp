package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.foundation.layout.size
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

@Composable
internal fun ProfileMarkerItem(
    profile: OwnerMetadata.Person,
    modifier: Modifier = Modifier,
    hasStatusUpdates: Boolean = false
) {
    val colors = AppThemeProvider.colors
    val statusRingColor = colors.secondaryColor
    Box(
        modifier = modifier
            .drawBehind {
                if(hasStatusUpdates) {
                    drawCircle(
                        brush = SolidColor(statusRingColor),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            .clip(CircleShape)
            .padding(3.dp)
    ) {
        profile.sender.profileUrl?.let { url ->
            AppAsyncImage(
                url = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } ?: run {
            // No picture: a circle in the theme's colours stands in for it.
            val placeholderColor = when (profile) {
                is OwnerMetadata.Person.Other -> colors.tertiaryColor
                is OwnerMetadata.Person.You -> colors.primaryColor
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawCircle(placeholderColor) }
            )
        }
    }
}

private data class ProfileMarkerPreviewState(val profile: OwnerMetadata.Person, val hasStatusUpdates: Boolean)

private class ProfileMarkerPreviewProvider : PreviewParameterProvider<ProfileMarkerPreviewState> {
    override val values = sequenceOf(
        ProfileMarkerPreviewState(ChatPreview.other(), hasStatusUpdates = false),
        ProfileMarkerPreviewState(ChatPreview.other(), hasStatusUpdates = true),
        // No picture: a coloured circle stands in for it.
        ProfileMarkerPreviewState(ChatPreview.other(sender = ChatPreview.bob), hasStatusUpdates = false),
        ProfileMarkerPreviewState(ChatPreview.you(), hasStatusUpdates = false),
    )
}

@Preview
@Composable
private fun ProfileMarkerItemPreview(@PreviewParameter(ProfileMarkerPreviewProvider::class) state: ProfileMarkerPreviewState) {
    AppPreview {
        ProfileMarkerItem(state.profile, Modifier.size(40.dp), state.hasStatusUpdates)
    }
}
