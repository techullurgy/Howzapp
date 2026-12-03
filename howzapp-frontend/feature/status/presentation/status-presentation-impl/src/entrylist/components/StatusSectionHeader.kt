package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** "Recent updates" / "Viewed updates" heading of the status list. */
@Composable
internal fun StatusSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = title,
        style = TextStyle(color = AppThemeProvider.colors.separatorTextColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

private class StatusSectionHeaderPreviewProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf("Recent updates", "Viewed updates")
}

@Preview
@Composable
private fun StatusSectionHeaderPreview(@PreviewParameter(StatusSectionHeaderPreviewProvider::class) title: String) {
    AppPreview { StatusSectionHeader(title) }
}
