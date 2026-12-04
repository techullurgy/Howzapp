package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserUseCase
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveUserStatusesUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import kotlin.time.Clock
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatElapsed
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusItemViewModel

/**
 * One user's page: which of their statuses is showing, and moving between them.
 *
 * - Watching starts at the user's first status not seen yet, or at the first one when they were
 *   all seen. This is decided each time the page becomes the current one ([onActivated]), so
 *   coming back to a user starts over from the then-first-unseen status.
 * - Reaching either end hands over to the neighbouring user through [events].
 * - Statuses that expire while the page is open disappear from it; if the one showing expires,
 *   the page moves on to the status that took its place.
 *
 * The statuses themselves are watched by one [StatusItemViewModel] each.
 */
@KoinViewModel
internal class UserStatusViewModel(
    @Provided observeUserStatusesUseCase: ObserveUserStatusesUseCase,
    @Provided private val observeUserUseCase: ObserveUserUseCase,
    @InjectedParam private val userId: String,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val statuses = MutableStateFlow<UserStatuses?>(null)
    private val loaded = MutableStateFlow(false)
    private val user = MutableStateFlow<StatusUserUi?>(null)
    private val currentItemId = MutableStateFlow<String?>(null)
    private val restartCount = MutableStateFlow(0)

    private var isActive = false
    private var needsStart = true

    private val eventsChannel = Channel<UserStatusEvent>(Channel.BUFFERED)
    val events: Flow<UserStatusEvent> = eventsChannel.receiveAsFlow()

    val state: StateFlow<UserStatusUiState> = combine(
        user,
        statuses,
        currentItemId,
        restartCount,
        loaded
    ) { user, statuses, currentId, restarts, isLoaded ->
        val now = clock.now()
        val items = statuses?.items.orEmpty().map { it.toUi(now) }
        UserStatusUiState(
            user = user,
            items = items,
            currentIndex = items.indexOfFirst { it.id == currentId }.coerceAtLeast(0),
            restartCount = restarts,
            isLoaded = isLoaded
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UserStatusUiState())

    init {
        // Observed, so the name and photo show up as soon as the user is stored.
        viewModelScope.launch { observeUserUseCase(UserId(userId)).collect { user.value = it.toStatusUserUi() } }
        viewModelScope.launch { observeUserStatusesUseCase(userId).collect(::onStatuses) }
    }

    /** The page became the current one: start from the first unseen status. */
    fun onActivated() {
        isActive = true
        needsStart = true
        statuses.value?.let { positionAtStart(it) }
        if (loaded.value && statuses.value == null) eventsChannel.trySend(UserStatusEvent.NextUser)
    }

    fun onDeactivated() {
        isActive = false
    }

    /** Tap on the right: the next status, or the next user after the last one. */
    fun onNextItem() {
        val items = statuses.value?.items ?: return
        val index = items.indexOfFirst { it.id == currentItemId.value }
        if (index < 0) return
        if (index < items.lastIndex) currentItemId.value = items[index + 1].id
        else eventsChannel.trySend(UserStatusEvent.NextUser)
    }

    /** Tap on the left: the previous status, or the previous user before the first one. */
    fun onPreviousItem() {
        val items = statuses.value?.items ?: return
        val index = items.indexOfFirst { it.id == currentItemId.value }
        if (index < 0) return
        if (index > 0) currentItemId.value = items[index - 1].id
        else eventsChannel.trySend(UserStatusEvent.PreviousUser)
    }

    /** Plays the showing status again from its start (there is no previous user to go to). */
    fun restartCurrentItem() {
        restartCount.update { it + 1 }
    }

    private fun onStatuses(updated: UserStatuses?) {
        val previous = statuses.value
        statuses.value = updated
        loaded.value = true

        if (updated == null) {
            currentItemId.value = null
            if (isActive) eventsChannel.trySend(UserStatusEvent.NextUser)
            return
        }

        if (needsStart) {
            positionAtStart(updated)
            return
        }

        if (updated.items.none { it.id == currentItemId.value }) {
            val formerIndex = previous?.items?.indexOfFirst { it.id == currentItemId.value } ?: 0
            currentItemId.value = updated.items[formerIndex.coerceIn(0, updated.items.lastIndex)].id
        }
    }

    private fun positionAtStart(current: UserStatuses) {
        currentItemId.value = current.items[current.startIndex].id
        needsStart = false
    }

    private fun User?.toStatusUserUi(): StatusUserUi {
        val resolved = this
        val isOwn = resolved?.userExistType == UserExistType.OWNER
        return StatusUserUi(
            userId = userId,
            displayName = if (isOwn) "You" else resolved?.displayName ?: userId,
            avatarUrl = resolved?.profileUrl,
            isOwn = isOwn
        )
    }

    private fun StatusItem.toUi(now: kotlin.time.Instant) = StatusItemUi(
        id = id,
        content = content,
        durationMs = displayDuration.inWholeMilliseconds,
        postedText = formatElapsed(createdAt, now)
    )
}

@Immutable
internal data class UserStatusUiState(
    val user: StatusUserUi? = null,
    val items: List<StatusItemUi> = emptyList(),
    val currentIndex: Int = 0,
    /** Increases when the showing status must start over. */
    val restartCount: Int = 0,
    val isLoaded: Boolean = false,
) {
    val currentItem: StatusItemUi? get() = items.getOrNull(currentIndex)
}

internal sealed interface UserStatusEvent {
    /** Past this user's last status (or they have none left). */
    data object NextUser : UserStatusEvent

    /** Before this user's first status. */
    data object PreviousUser : UserStatusEvent
}
