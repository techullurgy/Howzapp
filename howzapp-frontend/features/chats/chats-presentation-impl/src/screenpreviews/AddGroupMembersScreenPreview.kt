package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers.AddGroupMembersScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers.AddGroupMembersUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.PickableContactUi

/** One add-members state plus what is typed in the search field. */
internal data class AddGroupMembersScreenCase(val state: AddGroupMembersUiState, val search: String = "")

/** Every state of the add-members screen. */
internal class AddGroupMembersScreenStates : ScreenPreviewParameterProvider<AddGroupMembersScreenCase>() {
    private val alice = PickableContactUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg", isAlreadyMember = true)
    private val bob = PickableContactUi("bob", "Bob", "+91 90000 00002", null)
    private val carol = PickableContactUi("carol", "Carol", "+91 90000 00003", null)

    private val loaded = AddGroupMembersUiState(
        groupTitle = "Weekend trip",
        picker = MemberPickerUiState(isLoading = false, contacts = listOf(alice, bob, carol), hasContacts = true),
    )
    private val picked = loaded.copy(
        picker = loaded.picker.copy(contacts = listOf(alice, bob.copy(isSelected = true), carol), selected = listOf(bob.copy(isSelected = true))),
        canAdd = true,
    )

    override val cases = listOf(
        "Loading" shows AddGroupMembersScreenCase(AddGroupMembersUiState()),
        "Contacts, some already members" shows AddGroupMembersScreenCase(loaded),
        "Picked" shows AddGroupMembersScreenCase(picked),
        "No search match" shows AddGroupMembersScreenCase(loaded.copy(picker = loaded.picker.copy(contacts = emptyList())), search = "zed"),
        "No contacts" shows AddGroupMembersScreenCase(loaded.copy(picker = MemberPickerUiState(isLoading = false))),
        "Adding" shows AddGroupMembersScreenCase(picked.copy(canAdd = false, isAdding = true)),
        "Add failed" shows AddGroupMembersScreenCase(picked.copy(error = "The group is full.")),
    )
}

@Preview
@Composable
private fun AddGroupMembersScreenPreview(
    @PreviewParameter(AddGroupMembersScreenStates::class) case: ScreenPreviewCase<AddGroupMembersScreenCase>,
) = AddGroupMembersScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun AddGroupMembersScreenPreviewBody(case: ScreenPreviewCase<AddGroupMembersScreenCase>) {
    ScreenPreview(case) { c ->
        AddGroupMembersScreenContent(
            state = c.state,
            search = rememberTextFieldState(c.search),
            onBack = {}, onToggle = {}, onAdd = {},
        )
    }
}
