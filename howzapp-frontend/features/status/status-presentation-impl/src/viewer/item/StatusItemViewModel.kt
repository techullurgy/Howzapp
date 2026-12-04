package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import com.techullurgy.howzapp.feature.status.presentation.impl.common.observeUserMap
import kotlinx.coroutines.flow.flatMapLatest
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.status.domain.api.usecases.MarkStatusAsViewedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusViewersUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RefreshStatusViewersUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatElapsed
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerUi

/**
 * Watching one status: its progress, pausing, who has watched it (when it is the user's own).
 * It lives as long as the status item is in composition.
 *
 * - The progress runs from 0 to 1 over [durationMs] while the status is [active] (its page is
 *   the current one) and nothing holds it: a finger pressed on the screen, the viewers sheet
 *   being open, or the media still buffering. Pausing keeps the progress.
 * - Reaching 1 emits once on [finished]; the page then moves on.
 * - The first time it runs the status is reported as watched. An own status instead loads and
 *   keeps live the list of people who watched it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class StatusItemViewModel(
    @Provided private val markStatusAsViewedUseCase: MarkStatusAsViewedUseCase,
    @Provided observeStatusViewersUseCase: ObserveStatusViewersUseCase,
    @Provided private val refreshStatusViewersUseCase: RefreshStatusViewersUseCase,
    @Provided private val observeUsersUseCase: ObserveUsersUseCase,
    @InjectedParam private val statusId: String,
    @InjectedParam private val durationMs: Long,
    @InjectedParam private val isOwn: Boolean,
    private val clock: Clock = Clock.System,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : ViewModel() {

    private val active = MutableStateFlow(false)
    private val pressed = MutableStateFlow(false)
    private val sheetVisible = MutableStateFlow(false)
    private val buffering = MutableStateFlow(false)


    /** 0..1, kept apart from [state] so a progress tick recomposes only the progress bar. */
    val progress: StateFlow<Float>
        field = MutableStateFlow(0f)

    private var elapsed = Duration.ZERO
    private var hasFinished = false

    private val finishedChannel = Channel<Unit>(Channel.CONFLATED)
    val finished: Flow<Unit> = finishedChannel.receiveAsFlow()

    /** Whether the status is meant to be playing: shown, not held by a finger or the sheet. */
    val isRunning: StateFlow<Boolean> = combine(active, pressed, sheetVisible) { isActive, isPressed, isSheetOpen ->
        isActive && !isPressed && !isSheetOpen
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val viewers: Flow<List<StatusViewerUi>> =
        if (isOwn) {
            observeStatusViewersUseCase(statusId).flatMapLatest { list ->
                // Observed, so a viewer's name fetched after the list shows up at once.
                observeUsersUseCase.observeUserMap(list.map { UserId(it.userId) }).map { users ->
                    val now = clock.now()
                    list.map { viewer ->
                        val user = users[UserId(viewer.userId)]
                        StatusViewerUi(
                            userId = viewer.userId,
                            name = user?.displayName ?: viewer.userId,
                            avatarUrl = user?.profileUrl,
                            elapsedText = formatElapsed(viewer.viewedAt, now)
                        )
                    }
                }
            }
        } else {
            flowOf(emptyList())
        }

    val state: StateFlow<StatusItemUiState> = combine(
        viewers,
        sheetVisible,
        isRunning
    ) { viewers, isSheetVisible, running ->
        StatusItemUiState(
            isOwn = isOwn,
            viewers = viewers,
            isViewersSheetVisible = isSheetVisible,
            isPaused = !running
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatusItemUiState(isOwn = isOwn)
    )

    init {
        viewModelScope.launch {
            combine(isRunning, buffering) { running, isBuffering -> running && !isBuffering }
                .distinctUntilChanged()
                .collectLatest { shouldTick -> if (shouldTick) tick() }
        }
        viewModelScope.launch {
            isRunning.first { it }
            markStatusAsViewedUseCase(statusId)
        }
        if (isOwn) {
            viewModelScope.launch { refreshStatusViewersUseCase(statusId) }
        }
    }

    /** The status's page became (or stopped being) the current one. */
    fun setActive(isActive: Boolean) = active.update { isActive }

    /** A finger is on the screen: hold the progress. */
    fun setPressed(isPressed: Boolean) = pressed.update { isPressed }

    /** The media is loading or stalled: hold the progress until it plays. */
    fun setBuffering(isBuffering: Boolean) = buffering.update { isBuffering }

    fun setViewersSheetVisible(isVisible: Boolean) = sheetVisible.update { isVisible }

    /** Plays the status again from its start. */
    fun restart() {
        elapsed = Duration.ZERO
        hasFinished = false
        progress.value = 0f
    }

    private suspend fun tick() {
        if (hasFinished) return
        val base = elapsed
        val mark = timeSource.markNow()
        while (true) {
            delay(TICK)
            elapsed = base + mark.elapsedNow()
            val total = durationMs.milliseconds
            progress.value = (elapsed / total).toFloat().coerceIn(0f, 1f)
            if (elapsed >= total) {
                hasFinished = true
                finishedChannel.trySend(Unit)
                return
            }
        }
    }

    private companion object {
        val TICK = 16.milliseconds
    }
}

@Immutable
internal data class StatusItemUiState(
    val isOwn: Boolean = false,
    /** Own statuses only: who watched it, newest first. */
    val viewers: List<StatusViewerUi> = emptyList(),
    val isViewersSheetVisible: Boolean = false,
    val isPaused: Boolean = true,
) {
    val viewerCount: Int get() = viewers.size
}
