package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.PickableContactUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup.NewGroupScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup.NewGroupStep
import com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup.NewGroupUiState

/** One new-group state plus what is typed in the search and name fields. */
internal data class NewGroupScreenCase(val state: NewGroupUiState, val search: String = "", val title: String = "")

/** Every state of the new-group screen (both steps). */
internal class NewGroupScreenStates : ScreenPreviewParameterProvider<NewGroupScreenCase>() {
    private val alice = PickableContactUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg")
    private val bob = PickableContactUi("bob", "Bob", "+91 90000 00002", null)
    private val carol = PickableContactUi("carol", "Carol", "+91 90000 00003", null)
    private val contacts = listOf(alice, bob, carol)
    private fun picked(vararg ids: String) = contacts.map { it.copy(isSelected = it.userId in ids) }

    private val nothingPicked = NewGroupUiState(picker = MemberPickerUiState(isLoading = false, contacts = contacts, hasContacts = true))
    private val twoPicked = NewGroupUiState(
        picker = MemberPickerUiState(isLoading = false, contacts = picked("alice", "bob"), selected = picked("alice", "bob").filter { it.isSelected }, hasContacts = true),
        canContinue = true,
    )
    private val details = twoPicked.copy(step = NewGroupStep.Details)

    override val cases = listOf(
        "Loading contacts" shows NewGroupScreenCase(NewGroupUiState()),
        "No contacts" shows NewGroupScreenCase(NewGroupUiState(picker = MemberPickerUiState(isLoading = false))),
        "Contacts" shows NewGroupScreenCase(nothingPicked),
        "Members picked" shows NewGroupScreenCase(twoPicked),
        "No search match" shows NewGroupScreenCase(
            NewGroupUiState(picker = MemberPickerUiState(isLoading = false, hasContacts = true)), search = "zed"
        ),
        "Name empty" shows NewGroupScreenCase(details),
        "Named" shows NewGroupScreenCase(details.copy(canCreate = true), title = "Weekend trip"),
        "Photo picked" shows NewGroupScreenCase(
            details.copy(canCreate = true, iconFile = "https://example.com/group.jpg"), title = "Weekend trip"
        ),
        "Name too long" shows NewGroupScreenCase(details, title = "x".repeat(105)),
        "Creating" shows NewGroupScreenCase(details.copy(isCreating = true), title = "Weekend trip"),
        "Create failed" shows NewGroupScreenCase(
            details.copy(canCreate = true, error = "No connection. Nothing was changed."), title = "Weekend trip"
        ),
    )
}

@Preview
@Composable
private fun NewGroupScreenPreview(
    @PreviewParameter(NewGroupScreenStates::class) case: ScreenPreviewCase<NewGroupScreenCase>,
) = NewGroupScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun NewGroupScreenPreviewBody(case: ScreenPreviewCase<NewGroupScreenCase>) {
    ScreenPreview(case) { c ->
        NewGroupScreenContent(
            state = c.state,
            search = rememberTextFieldState(c.search),
            title = rememberTextFieldState(c.title),
            onBack = {}, onToggle = {}, onNext = {}, onPickIcon = {}, onCreate = {},
        )
    }
}
