package com.techullurgy.howzapp.feature.status.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import com.techullurgy.howzapp.feature.status.presentation.impl.models.StatusViewerUi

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusViewersSheet(
    viewers: List<StatusViewerUi>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        StatusViewersSheetContent(viewers)
    }
}
