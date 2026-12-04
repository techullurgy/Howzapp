package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.StatusEntryUi
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/** A contact with active statuses: ring avatar, name and when the newest one was posted. */
@Composable
internal fun StatusEntryRow(
    entry: StatusEntryUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("status_entry_${entry.userId}")
    ) {
        StatusRingAvatar(entry.name, entry.avatarUrl, entry.segmentsSeen)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            AppText(
                text = entry.name,
                style = TextStyle(color = colors.contentColor, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = entry.timeText,
                style = TextStyle(color = colors.messageCardOtherTintContentColor, fontSize = 14.sp),
                maxLines = 1
            )
        }
    }
}

private class StatusEntryRowPreviewProvider : PreviewParameterProvider<StatusEntryUi> {
    override val values = sequenceOf(
        StatusPreview.entryUnseen,
        StatusPreview.entrySeen,
        StatusPreview.entryPartlySeen,
        StatusPreview.entryLongName,
    )
}

@Preview
@Composable
private fun StatusEntryRowPreview(@PreviewParameter(StatusEntryRowPreviewProvider::class) entry: StatusEntryUi) {
    AppPreview { StatusEntryRow(entry, onClick = {}) }
}
