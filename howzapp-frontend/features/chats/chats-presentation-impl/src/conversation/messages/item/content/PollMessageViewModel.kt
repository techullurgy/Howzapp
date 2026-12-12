package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ClosePollUseCase
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.VotePollUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MessageItemViewModel
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

@Immutable
internal data class PollMessageUiState(
    /** The signed-in user, to find their votes among the voters. */
    val myId: UserId? = null,
    /** The choice just sent, shown until the stored poll has it (or the vote failed). */
    val pendingChoice: Set<String>? = null,
    val isShowingVotes: Boolean = false,
    /** Asking "Close poll?" (its sender). */
    val isConfirmingClose: Boolean = false,
    /** Names of the voters, for "View votes". */
    val voterNames: Map<UserId, String> = emptyMap(),
) {
    /** Your current choice in [poll]: what you just sent, or your stored votes. */
    fun myChoice(poll: PollMessage): Set<String> =
        pendingChoice ?: poll.options.filter { option -> myId != null && myId in option.voters }.mapTo(HashSet()) { it.id }
}

internal sealed interface PollMessageEvent {
    /** Tapping an option: with one answer it becomes your vote (tapping it again removes it); with several it toggles. */
    data class OptionTapped(val poll: PollMessage, val optionId: String) : PollMessageEvent
    data class ShowVotes(val poll: PollMessage) : PollMessageEvent
    data object HideVotes : PollMessageEvent
    data object CloseTapped : PollMessageEvent
    data object CloseConfirmed : PollMessageEvent
    data object CloseDismissed : PollMessageEvent
}

/**
 * A poll's ViewModel: voting (shown at once and queued; a refusal goes to the composer's error line), "View votes", and
 * closing it (its sender, asked first).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Scope(ConversationScope::class)
@KoinViewModel
internal class PollMessageViewModel(
    @Provided observeOwnerUserUseCase: ObserveOwnerUserUseCase,
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided private val votePollUseCase: VotePollUseCase,
    @Provided private val closePollUseCase: ClosePollUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val message: MessageRef,
) : ViewModel(), MessageItemViewModel<PollMessageUiState, PollMessageEvent> {

    private data class Local(
        val pending: Set<String>? = null,
        val showing: Boolean = false,
        val voters: List<UserId> = emptyList(),
        val confirmingClose: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    private val voterNames = local.flatMapLatest { observeUsersUseCase.observeUserMap(it.voters) }

    override val state: StateFlow<PollMessageUiState> =
        combine(observeOwnerUserUseCase(), local, voterNames) { me, local, users ->
            PollMessageUiState(
                myId = me?.userId,
                pendingChoice = local.pending,
                isShowingVotes = local.showing,
                isConfirmingClose = local.confirmingClose,
                voterNames = users.mapValues { (id, user) -> if (id == me?.userId) "You" else user.displayName },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PollMessageUiState())

    override fun onEvent(event: PollMessageEvent) {
        when (event) {
            is PollMessageEvent.OptionTapped -> vote(event.poll, event.optionId)
            is PollMessageEvent.ShowVotes ->
                local.update { it.copy(showing = true, voters = event.poll.options.flatMap { option -> option.voters }.distinct()) }
            PollMessageEvent.HideVotes -> local.update { it.copy(showing = false) }
            PollMessageEvent.CloseTapped -> local.update { it.copy(confirmingClose = true) }
            PollMessageEvent.CloseDismissed -> local.update { it.copy(confirmingClose = false) }
            PollMessageEvent.CloseConfirmed -> {
                local.update { it.copy(confirmingClose = false) }
                mediator.reportActionError(null)
                viewModelScope.launch {
                    val result = closePollUseCase(message)
                    if (result is MessageActionResult.Failed) mediator.reportActionError(result.error.toMessage())
                }
            }
        }
    }

    private fun vote(poll: PollMessage, optionId: String) {
        if (local.value.pending != null) return
        val current = state.value.myChoice(poll)
        val next = when {
            poll.multipleAnswers -> if (optionId in current) current - optionId else current + optionId
            current == setOf(optionId) -> emptySet()
            else -> setOf(optionId)
        }
        local.update { it.copy(pending = next) }
        mediator.reportActionError(null)
        viewModelScope.launch {
            val result = votePollUseCase(message, poll.options.map { it.id }.filter { it in next })
            // Done: the stored poll was refreshed with the vote, so it shows from there.
            local.update { it.copy(pending = null) }
            if (result is MessageActionResult.Failed) mediator.reportActionError(result.error.toMessage())
        }
    }
}
