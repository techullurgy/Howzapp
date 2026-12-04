package com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPicker
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.PickableContactUi

/**
 * Adding members, stateless: the member picker under a top bar with "Add". [AddGroupMembersScreen] binds it to
 * [AddGroupMembersViewModel]; every state is in `screenpreviews/AddGroupMembersScreenPreview`.
 */
@Composable
internal fun AddGroupMembersScreenContent(
    state: AddGroupMembersUiState,
    search: TextFieldState,
    onBack: () -> Unit,
    onToggle: (userId: String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = {
            val count = state.picker.selected.size
            AppTopBar(title = if (count == 0) "Add members" else "Add members · $count", onBack = onBack) {
                AppButton("Add", onClick = onAdd, style = AppButtonStyle.Text, enabled = state.canAdd, loading = state.isAdding, modifier = Modifier.testTag("add"))
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            state.error?.let {
                AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
            }
            MemberPicker(state = state.picker, search = search, onToggle = onToggle)
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/AddGroupMembersScreenPreview`. */
@Preview
@Composable
private fun AddGroupMembersScreenContentPreview() {
    val alice = PickableContactUi("alice", "Alice", "+1", null, isAlreadyMember = true)
    val bob = PickableContactUi("bob", "Bob", "+2", null, isSelected = true)
    AppPreview {
        AddGroupMembersScreenContent(
            state = AddGroupMembersUiState(
                groupTitle = "Weekend trip",
                picker = MemberPickerUiState(isLoading = false, contacts = listOf(alice, bob), selected = listOf(bob), hasContacts = true),
                canAdd = true,
            ),
            search = rememberTextFieldState(),
            onBack = {}, onToggle = {}, onAdd = {},
        )
    }
}
