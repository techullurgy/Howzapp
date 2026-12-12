package com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField

/** What a member picker shows: the contacts matching the search and the ones picked so far. */
internal data class MemberPickerUiState(
    val isLoading: Boolean = true,
    val contacts: List<PickableContactUi> = emptyList(),
    val selected: List<PickableContactUi> = emptyList(),
    /** True when the user has contacts at all (so an empty list means "no match", not "no contacts"). */
    val hasContacts: Boolean = false,
)

/** Search field, picked contacts strip and the contact list, with loading / no contacts / no match states. */
@Composable
internal fun MemberPicker(
    state: MemberPickerUiState,
    search: TextFieldState,
    onToggle: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        AppTextField(
            state = search,
            placeholder = "Search name or number",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        SelectedMembersRow(state.selected, onRemove = onToggle)
        if (state.selected.isNotEmpty()) HorizontalDivider()
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.contacts.isEmpty() -> PickerMessage(
                if (state.hasContacts) "No contacts match your search." else "You have no contacts yet. Add contacts to start a group."
            )
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(state.contacts, key = { it.userId }) { contact ->
                    ContactPickRow(contact, onToggle = { onToggle(contact.userId) })
                }
            }
        }
    }
}

@Composable
private fun PickerMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        AppText(text, style = TextStyle(textAlign = TextAlign.Center, color = LocalContentColor.current.copy(alpha = 0.6f)))
    }
}

private data class MemberPickerPreviewState(val state: MemberPickerUiState, val query: String = "", val dark: Boolean = false)

private class MemberPickerPreviewProvider : PreviewParameterProvider<MemberPickerPreviewState> {
    private val alice = PickableContactUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg", isSelected = true)
    private val bob = PickableContactUi("bob", "Bob", "+91 90000 00002", null)
    override val values = sequenceOf(
        MemberPickerPreviewState(MemberPickerUiState()),
        MemberPickerPreviewState(MemberPickerUiState(isLoading = false, contacts = listOf(alice, bob), selected = listOf(alice), hasContacts = true)),
        MemberPickerPreviewState(MemberPickerUiState(isLoading = false, hasContacts = true), query = "zed"),
        MemberPickerPreviewState(MemberPickerUiState(isLoading = false)),
        MemberPickerPreviewState(MemberPickerUiState(isLoading = false, contacts = listOf(alice, bob), hasContacts = true), dark = true),
    )
}

@Preview
@Composable
private fun MemberPickerPreview(@PreviewParameter(MemberPickerPreviewProvider::class) state: MemberPickerPreviewState) {
    AppPreview(isDarkTheme = state.dark) { MemberPicker(state.state, rememberTextFieldState(state.query), onToggle = {}) }
}
