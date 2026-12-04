package com.techullurgy.howzapp.feature.status.presentation.impl.creator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.flash_on
import com.techullurgy.howzapp.core.presentation.theme.icons.palette

/** A round, translucent icon button that stays readable over photos, video and colours. */
@Composable
internal fun CreatorIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    background: Color = Color.Black.copy(alpha = 0.35f),
    tint: Color = Color.White,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        AppIcon(icon, contentDescription, tint = if (enabled) tint else tint.copy(alpha = 0.4f))
    }
}

@Preview
@Composable
private fun CreatorIconButtonPreview() {
    AppPreview {
        Row(Modifier.background(Color(0xFF00796B)).padding(8.dp)) {
            CreatorIconButton(close, "Close", onClick = {})
            CreatorIconButton(palette, "Colour", onClick = {}, modifier = Modifier.padding(start = 8.dp))
            CreatorIconButton(flash_on, "Flash", onClick = {}, enabled = false, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
