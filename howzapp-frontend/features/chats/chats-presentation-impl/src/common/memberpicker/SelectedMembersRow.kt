package com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.layout.ExperimentalFlexBoxApi
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.animation.staggeredEntrance
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.close

/**
 * The picked contacts as chips above the list, wrapping onto more lines in a [FlexBox]; tapping one unpicks it.
 * Nothing is drawn when empty. The chips live in a [LookaheadScope]: when one is added or removed the others glide
 * to their new places ([animateBounds]) and a new one pops in.
 */
@OptIn(ExperimentalFlexBoxApi::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun SelectedMembersRow(
    selected: List<PickableContactUi>,
    onRemove: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selected.isEmpty()) return
    val motion = AppThemeProvider.motion
    LookaheadScope {
        FlexBox(
            config = {
                wrap(FlexWrap.Wrap)
                gap(8.dp)
            },
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 148.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            selected.forEach { contact ->
                key(contact.userId) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .animateBounds(
                                lookaheadScope = this@LookaheadScope,
                                boundsTransform = { _, _ -> motion.spatial() },
                            )
                            .staggeredEntrance(0, rise = 8.dp)
                            .glass(shape = AppThemeProvider.shapes.chip)
                            .bouncyClickable(onClickLabel = "Remove ${contact.name}") { onRemove(contact.userId) }
                            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        AppAvatar(url = contact.avatarUrl, name = contact.name, size = 30.dp)
                        AppText(
                            contact.name,
                            style = AppThemeProvider.typography.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp).widthIn(max = 140.dp),
                        )
                        AppIcon(close, contentDescription = "Remove ${contact.name}", modifier = Modifier.size(14.dp))
                    }
                }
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
