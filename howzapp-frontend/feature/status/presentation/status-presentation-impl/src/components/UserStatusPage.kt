package com.techullurgy.howzapp.feature.status.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.status.presentation.impl.screens.StatusItemViewModel
import com.techullurgy.howzapp.feature.status.presentation.impl.screens.UserStatusEvent
import com.techullurgy.howzapp.feature.status.presentation.impl.screens.UserStatusViewModel
import com.techullurgy.howzapp.feature.status.presentation.impl.screens.rememberStatusViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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

/**
 * Shows the user's current status. Each status is its own item with its own
 * [StatusItemViewModel], created when the status comes into composition and dropped when the page
 * moves on to the next one.
 */
@Composable
internal fun UserStatusPageContent(
    userId: String,
    viewModel: UserStatusViewModel,
    isActive: Boolean,
    isFirstUser: Boolean,
    onNextUser: () -> Unit,
    onPreviousUser: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnNextUser by rememberUpdatedState(onNextUser)
    val currentOnPreviousUser by rememberUpdatedState(onPreviousUser)

    LaunchedEffect(viewModel, isActive) {
        if (isActive) viewModel.onActivated() else viewModel.onDeactivated()
    }
    LaunchedEffect(viewModel, isFirstUser) {
        viewModel.events.collect { event ->
            when (event) {
                UserStatusEvent.NextUser -> currentOnNextUser()
                // Nobody before the first user: play the status again instead.
                UserStatusEvent.PreviousUser -> if (isFirstUser) viewModel.restartCurrentItem() else currentOnPreviousUser()
            }
        }
    }

    val user = state.user
    val item = state.currentItem

    if (user == null || item == null) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    key(item.id) {
        val itemOwner = checkNotNull(rememberStatusViewModelStoreOwner(key = "item_${userId}_${item.id}")) {
            "UserStatusPage must be used inside the status viewer"
        }
        val itemViewModel = koinViewModel<StatusItemViewModel>(
            viewModelStoreOwner = itemOwner,
            parameters = { parametersOf(item.id, item.durationMs, user.isOwn) }
        )

        StatusItemScreen(
            item = item,
            user = user,
            index = state.currentIndex,
            count = state.items.size,
            isActive = isActive,
            restartKey = state.restartCount,
            viewModel = itemViewModel,
            onNext = viewModel::onNextItem,
            onPrevious = viewModel::onPreviousItem,
            onClose = onClose,
            modifier = modifier
        )
    }
}
