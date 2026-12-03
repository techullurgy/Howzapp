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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.MyStatusUi
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.PendingStatusUi
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/**
 * The signed-in user's own row. Subtitle: "Posting photo… 40%" while posting, "Couldn't post
 * video" with Retry / Discard when it failed, else the time of the newest status, else "No updates yet".
 * Tapping opens the own statuses when there are any; without any, it starts a new one ([onOpen] decides).
 */
@Composable
internal fun MyStatusRow(
    mine: MyStatusUi,
    onOpen: () -> Unit,
    onRetry: (outboxId: String) -> Unit,
    onDiscard: (outboxId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    val mutedStyle = TextStyle(color = colors.messageCardOtherTintContentColor, fontSize = 14.sp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("my_status_row")
    ) {
        StatusRingAvatar("You", mine.avatarUrl, mine.entry?.segmentsSeen.orEmpty())

        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            AppText(
                text = "My status",
                style = TextStyle(color = colors.contentColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )

            val pending = mine.pending
            when {
                pending == null -> AppText(mine.entry?.timeText ?: "No updates yet", style = mutedStyle)
                pending.failed -> {
                    AppText("Couldn't post ${pending.kind}", style = mutedStyle)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        val action = TextStyle(color = colors.onlineIndicatorColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        AppText("Retry", style = action, modifier = Modifier.clickable { onRetry(pending.outboxId) }.padding(vertical = 4.dp))
                        AppText("Discard", style = action, modifier = Modifier.clickable { onDiscard(pending.outboxId) }.padding(vertical = 4.dp))
                    }
                }
                else -> AppText(pending.postingText(), style = mutedStyle)
            }
        }
    }
}

internal fun PendingStatusUi.postingText(): String =
    if (progressPercent != null) "Posting $kind… $progressPercent%" else "Posting $kind…"

private class MyStatusRowPreviewProvider : PreviewParameterProvider<MyStatusUi> {
    override val values = sequenceOf(
        MyStatusUi(),
        MyStatusUi(entry = StatusPreview.entryMine),
        MyStatusUi(pending = PendingStatusUi("o1", "photo", progressPercent = 40, failed = false)),
        MyStatusUi(pending = PendingStatusUi("o2", "text", progressPercent = null, failed = false)),
        MyStatusUi(entry = StatusPreview.entryMine, pending = PendingStatusUi("o3", "video", progressPercent = null, failed = true)),
    )
}

@Preview
@Composable
private fun MyStatusRowPreview(@PreviewParameter(MyStatusRowPreviewProvider::class) mine: MyStatusUi) {
    AppPreview { MyStatusRow(mine, onOpen = {}, onRetry = {}, onDiscard = {}) }
}
