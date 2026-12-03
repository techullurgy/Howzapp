package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.eye
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.Box
import com.techullurgy.howzapp.core.presentation.components.AppPreview

/** The eye with how many people watched the own status; opens the list of them. */
@Composable
internal fun StatusViewersButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { contentDescription = "Viewed by $count" }
            .testTag("status_viewers_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppIcon(imageVector = eye, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        AppText(
            text = count.toString(),
            style = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp),
            modifier = Modifier.testTag("status_viewers_count")
        )
    }
}

private class StatusViewersButtonPreviewProvider : PreviewParameterProvider<Int> {
    override val values = sequenceOf(0, 1, 128)
}

@Preview
@Composable
private fun StatusViewersButtonPreview(@PreviewParameter(StatusViewersButtonPreviewProvider::class) count: Int) {
    AppPreview {
        Box(Modifier.background(Color.DarkGray).padding(16.dp)) { StatusViewersButton(count, onClick = {}) }
    }
}
