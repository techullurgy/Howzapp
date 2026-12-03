package com.techullurgy.howzapp.feature.status.presentation.impl.creator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.CaptureMode

/** "Text · Camera · Voice" switcher under the capture step; the selected one is highlighted. */
@Composable
internal fun CreatorModeTabs(
    selected: CaptureMode,
    onSelect: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(4.dp)
    ) {
        CaptureMode.entries.forEach { mode ->
            val isSelected = mode == selected
            AppText(
                text = mode.label,
                style = TextStyle(
                    color = if (isSelected) Color.Black else Color.White,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable(enabled = enabled && !isSelected) { onSelect(mode) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("creator_mode_${mode.name.lowercase()}")
            )
        }
    }
}

private val CaptureMode.label: String
    get() = when (this) {
        CaptureMode.TEXT -> "Text"
        CaptureMode.CAMERA -> "Camera"
        CaptureMode.AUDIO -> "Voice"
    }

private class CreatorModeTabsPreviewProvider : PreviewParameterProvider<CaptureMode> {
    override val values = CaptureMode.entries.asSequence()
}

@Preview
@Composable
private fun CreatorModeTabsPreview(@PreviewParameter(CreatorModeTabsPreviewProvider::class) selected: CaptureMode) {
    AppPreview {
        CreatorModeTabs(selected, onSelect = {}, modifier = Modifier.background(Color(0xFF37474F)).padding(8.dp))
    }
}
