package com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.close

/** The picked contacts in a horizontal strip above the list; tapping one unpicks it. Nothing is drawn when empty. */
@Composable
internal fun SelectedMembersRow(
    selected: List<PickableContactUi>,
    onRemove: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selected.isEmpty()) return
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(selected, key = { it.userId }) { contact ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(60.dp).clickable { onRemove(contact.userId) },
            ) {
                Box {
                    AppAvatar(url = contact.avatarUrl, name = contact.name, size = 52.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .background(Color.Gray, CircleShape),
                    ) {
                        AppIcon(close, contentDescription = "Remove ${contact.name}", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
                AppText(
                    contact.name,
                    style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

private data class SelectedMembersPreviewState(val selected: List<PickableContactUi>, val dark: Boolean = false)

private class SelectedMembersPreviewProvider : PreviewParameterProvider<SelectedMembersPreviewState> {
    private val people = listOf(
        PickableContactUi("alice", "Alice", "+1", "https://example.com/alice.jpg", isSelected = true),
        PickableContactUi("bob", "Bob", "+2", null, isSelected = true),
        PickableContactUi("carol", "Caroline Long-Surname", "+3", null, isSelected = true),
    )
    override val values = sequenceOf(
        SelectedMembersPreviewState(people.take(1)),
        SelectedMembersPreviewState(people),
        SelectedMembersPreviewState(people, dark = true),
    )
}

@Preview
@Composable
private fun SelectedMembersRowPreview(@PreviewParameter(SelectedMembersPreviewProvider::class) state: SelectedMembersPreviewState) {
    AppPreview(isDarkTheme = state.dark) { SelectedMembersRow(state.selected, onRemove = {}) }
}
