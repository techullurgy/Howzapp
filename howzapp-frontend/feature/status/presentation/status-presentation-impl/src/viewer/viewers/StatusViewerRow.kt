package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.common.StatusAvatar
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerUi

@Composable
internal fun StatusViewerRow(
    viewer: StatusViewerUi,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusAvatar(name = viewer.name, avatarUrl = viewer.avatarUrl, size = 40.dp)
        AppText(
            text = viewer.name,
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
            modifier = Modifier.weight(1f)
        )
        AppText(text = viewer.elapsedText, style = TextStyle(fontSize = 13.sp))
    }
}

private class StatusViewerRowPreviewProvider : PreviewParameterProvider<StatusViewerUi> {
    override val values = StatusPreview.viewers.asSequence()
}

@Preview
@Composable
private fun StatusViewerRowPreview(@PreviewParameter(StatusViewerRowPreviewProvider::class) viewer: StatusViewerUi) {
    AppPreview { StatusViewerRow(viewer, Modifier.width(320.dp)) }
}
