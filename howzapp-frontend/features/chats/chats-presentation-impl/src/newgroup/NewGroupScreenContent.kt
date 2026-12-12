package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPicker
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.PickableContactUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup.components.NewGroupDetails

/**
 * The whole new-group screen, stateless: the member picker with "Next", then the name step with "Create".
 * [NewGroupScreen] binds it to [NewGroupViewModel]; every state is in `screenpreviews/NewGroupScreenPreview`.
 */
@Composable
internal fun NewGroupScreenContent(
    state: NewGroupUiState,
    search: TextFieldState,
    title: TextFieldState,
    onBack: () -> Unit,
    onToggle: (userId: String) -> Unit,
    onNext: () -> Unit,
    onPickIcon: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = {
            when (state.step) {
                NewGroupStep.Members -> AppTopBar(
                    title = if (state.selectedCount == 0) "Add members" else "Add members · ${state.selectedCount}",
                    onBack = onBack,
                ) {
                    AppButton("Next", onClick = onNext, style = AppButtonStyle.Text, enabled = state.canContinue, modifier = Modifier.testTag("next"))
                }
                NewGroupStep.Details -> AppTopBar(title = "New group", onBack = onBack) {
                    AppButton(
                        "Create",
                        onClick = onCreate,
                        style = AppButtonStyle.Text,
                        enabled = state.canCreate,
                        loading = state.isCreating,
                        modifier = Modifier.testTag("create"),
                    )
                }
            }
        },
    ) { padding ->
        when (state.step) {
            NewGroupStep.Members -> MemberPicker(
                state = state.picker,
                search = search,
                onToggle = onToggle,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            NewGroupStep.Details -> NewGroupDetails(
                title = title,
                iconFile = state.iconFile,
                members = state.picker.selected,
                enabled = !state.isCreating,
                error = state.error,
                onPickIcon = onPickIcon,
                onRemoveMember = onToggle,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/NewGroupScreenPreview`. */
@Preview
@Composable
private fun NewGroupScreenContentPreview() {
    val alice = PickableContactUi("alice", "Alice", "+91 90000 00001", null, isSelected = true)
    AppPreview {
        NewGroupScreenContent(
            state = NewGroupUiState(
                picker = MemberPickerUiState(isLoading = false, contacts = listOf(alice), selected = listOf(alice), hasContacts = true),
                canContinue = true,
            ),
            search = rememberTextFieldState(),
            title = rememberTextFieldState(),
            onBack = {}, onToggle = {}, onNext = {}, onPickIcon = {}, onCreate = {},
        )
    }
}
