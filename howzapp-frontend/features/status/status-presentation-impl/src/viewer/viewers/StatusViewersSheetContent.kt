package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerUi

/** The people who watched the status, newest first, each with how long ago. */
@Composable
internal fun StatusViewersSheetContent(
    viewers: List<StatusViewerUi>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        AppText(
            text = if (viewers.isEmpty()) "No views yet" else "Viewed by ${viewers.size}",
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            modifier = Modifier.padding(bottom = 12.dp).testTag("status_viewers_title")
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(viewers, key = { it.userId }) { viewer -> StatusViewerRow(viewer) }
        }
    }
}

private class StatusViewersSheetContentPreviewProvider : PreviewParameterProvider<List<StatusViewerUi>> {
    override val values = sequenceOf(
        emptyList(),
        StatusPreview.viewers.take(1),
        StatusPreview.viewers,
        List(20) { StatusViewerUi("viewer_$it", "Viewer $it", null, "$it hours ago") },
    )
}

@Preview
@Composable
private fun StatusViewersSheetContentPreview(@PreviewParameter(StatusViewersSheetContentPreviewProvider::class) viewers: List<StatusViewerUi>) {
    AppPreview { StatusViewersSheetContent(viewers, Modifier.height(360.dp).width(320.dp)) }
}
