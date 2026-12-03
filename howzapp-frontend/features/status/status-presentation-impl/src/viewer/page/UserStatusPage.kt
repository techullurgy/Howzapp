package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.UserStatusViewModel
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.rememberStatusViewModelStoreOwner

/** One user's page of the viewer, backed by its own [UserStatusViewModel]. */
@Composable
internal fun UserStatusPage(
    userId: String,
    isActive: Boolean,
    isFirstUser: Boolean,
    onNextUser: () -> Unit,
    onPreviousUser: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner = checkNotNull(rememberStatusViewModelStoreOwner(key = "user_$userId")) {
        "UserStatusPage must be used inside the status viewer"
    }
    val viewModel = koinViewModel<UserStatusViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(userId) }
    )

    UserStatusPageContent(
        userId = userId,
        viewModel = viewModel,
        isActive = isActive,
        isFirstUser = isFirstUser,
        onNextUser = onNextUser,
        onPreviousUser = onPreviousUser,
        onClose = onClose,
        modifier = modifier
    )
}
