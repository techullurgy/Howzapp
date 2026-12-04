package com.techullurgy.howzapp.feature.chats.presentation.impl.createpoll

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditPollUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.FindMessageUseCase
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollLimits
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import kotlinx.coroutines.CancellationException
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

/**
 * Composing a poll: question, 2..12 options (fields can be added and removed) and whether several answers are
 * allowed. Everything typed survives configuration changes and process death. "Send" queues it like any message
 * (it is sent with the chat's outbox) and closes.
 *
 * With [CreatePollTarget.editMessageId] it edits your poll instead: the fields start from it (once), each option
 * remembers its id so its votes stay, and "Save" sends the edit (online) and closes.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@KoinViewModel
internal class CreatePollViewModel(
    @Provided private val sendMessageUseCase: SendMessageUseCase,
    @Provided private val findMessageUseCase: FindMessageUseCase,
    @Provided private val editPollUseCase: EditPollUseCase,
    private val savedStateHandle: SavedStateHandle,
    @InjectedParam private val target: CreatePollTarget,
) : ViewModel() {

    private val conversationId get() = target.conversationId

    val question: TextFieldState =
        savedStateHandle.saveable(key = QUESTION_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    /** One field per option, in order. */
    val options: SnapshotStateList<TextFieldState> =
        savedStateHandle.saveable(key = OPTIONS_KEY, saver = OptionsSaver) {
            mutableStateListOf(TextFieldState(), TextFieldState())
        }

    private val multipleAnswers = savedStateHandle.getStateFlow(MULTIPLE_KEY, false)

    /** Each option field's id in the edited poll ("" for a new one), kept parallel to [options]. */
    private val optionIds: MutableList<String> =
        savedStateHandle.get<List<String>>(OPTION_IDS_KEY)?.toMutableList() ?: MutableList(options.size) { "" }

    private val loading = MutableStateFlow(target.editMessageId != null && savedStateHandle.get<Boolean>(PREFILLED_KEY) != true)

    private suspend fun prefill() {
        val messageId = target.editMessageId ?: return
        val poll = findMessageUseCase(conversationId, messageId)?.takeIf { !it.deleted }
        val content = poll?.content as? PollMessage
        if (poll == null || content == null || content.closed) {
            progress.update { it.copy(error = "This poll can't be edited any more.") }
        } else {
            question.setTextAndPlaceCursorAtEnd(content.question)
            options.clear()
            content.options.forEach { options.add(TextFieldState(it.title)) }
            optionIds.clear()
            optionIds.addAll(content.options.map { it.id })
            saveIds()
            savedStateHandle[MULTIPLE_KEY] = content.multipleAnswers
            savedStateHandle[SEQ_NO_KEY] = poll.seqNo
            savedStateHandle[PREFILLED_KEY] = true
        }
        loading.value = false
    }

    private fun saveIds() {
        savedStateHandle[OPTION_IDS_KEY] = ArrayList(optionIds)
    }

    private data class Progress(val sending: Boolean = false, val error: String? = null)

    private val progress = MutableStateFlow(Progress())
    private val closeChannel = Channel<Unit>(Channel.CONFLATED)

    /** Emits once the poll was queued; the screen then goes back to the chat. */
    val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()

    private val typed = snapshotFlow { question.text.toString() to options.map { it.text.toString() } }

    val state: StateFlow<CreatePollUiState> = combine(typed, multipleAnswers, progress, loading) { (q, opts), multiple, progress, isLoading ->
        val filled = opts.map { it.trim() }.filter { it.isNotEmpty() }
        val valid = q.isNotBlank() && q.trim().length <= PollLimits.MAX_QUESTION_LENGTH &&
            filled.size >= PollLimits.MIN_OPTIONS && filled.all { it.length <= PollLimits.MAX_OPTION_LENGTH } &&
            filled.size == filled.distinct().size
        CreatePollUiState(
            isEditing = target.editMessageId != null,
            isLoading = isLoading,
            multipleAnswers = multiple,
            canAddOption = opts.size < PollLimits.MAX_OPTIONS,
            canRemoveOption = opts.size > PollLimits.MIN_OPTIONS,
            canSend = valid && !progress.sending && !isLoading,
            isSending = progress.sending,
            error = progress.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CreatePollUiState())

    // Last in the class: prefill() uses the properties above, and may run at once.
    init {
        if (loading.value) viewModelScope.launch { prefill() }
    }

    fun onAddOption() {
        if (options.size >= PollLimits.MAX_OPTIONS) return
        options.add(TextFieldState())
        optionIds.add("")
        saveIds()
    }

    fun onRemoveOption(index: Int) {
        if (options.size <= PollLimits.MIN_OPTIONS || index !in options.indices) return
        options.removeAt(index)
        if (index in optionIds.indices) optionIds.removeAt(index)
        saveIds()
    }

    /** Only for a new poll: an existing poll keeps how many answers it takes. */
    fun onMultipleAnswersChange(allowed: Boolean) {
        if (target.editMessageId == null) savedStateHandle[MULTIPLE_KEY] = allowed
    }

    fun onSend() {
        if (!state.value.canSend) return
        progress.update { Progress(sending = true) }
        val editId = target.editMessageId
        if (editId != null) {
            saveEdit(editId)
            return
        }
        viewModelScope.launch {
            try {
                sendMessageUseCase(
                    conversationId,
                    MessageDraft.Poll(
                        question = question.text.toString(),
                        options = options.map { it.text.toString() },
                        multipleAnswers = multipleAnswers.value,
                    )
                )
                progress.update { Progress() }
                closeChannel.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                progress.update { Progress(error = "Couldn't send the poll: ${e.message ?: "unknown error"}") }
            }
        }
    }

    private fun saveEdit(messageId: String) {
        val ref = MessageRef(conversationId, messageId, savedStateHandle.get<Long>(SEQ_NO_KEY) ?: 0L)
        val edits = options.mapIndexed { i, field -> PollOptionEdit(optionIds.getOrNull(i)?.ifEmpty { null }, field.text.toString()) }
        viewModelScope.launch {
            when (val result = editPollUseCase(ref, question.text.toString(), edits)) {
                MessageActionResult.Done -> {
                    progress.update { Progress() }
                    closeChannel.send(Unit)
                }
                is MessageActionResult.Failed -> progress.update { Progress(error = result.error.toMessage()) }
            }
        }
    }

    private companion object {
        const val OPTION_IDS_KEY = "poll_option_ids"
        const val SEQ_NO_KEY = "poll_seq_no"
        const val PREFILLED_KEY = "poll_prefilled"
        const val QUESTION_KEY = "poll_question"
        const val OPTIONS_KEY = "poll_options"
        const val MULTIPLE_KEY = "poll_multiple"

        val OptionsSaver: Saver<SnapshotStateList<TextFieldState>, Any> = listSaver(
            save = { list -> list.map { it.text.toString() } },
            restore = { texts -> texts.map { TextFieldState(it) }.toMutableStateList() },
        )
    }
}
