package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditMessageUseCase
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.core.files.PlatformFileFactory
import com.techullurgy.howzapp.feature.chats.domain.api.models.LocalMedia
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * The composer: draft text, reply target, editing one of your sent text messages, and sending. Each send queues an outbox entry; the
 * draft and reply are cleared only once that succeeded, so nothing typed is lost on failure.
 *
 * The draft is a [TextFieldState] owned here and kept in the [SavedStateHandle], so it survives
 * configuration changes (with the ViewModel) and process death (through saved state); the text
 * field edits it directly.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatInputViewModel(
    @Provided private val sendMessageUseCase: SendMessageUseCase,
    @Provided private val editMessageUseCase: EditMessageUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
    private val savedStateHandle: SavedStateHandle,
    private val resolveFile: (String) -> PlatformFile = PlatformFileFactory::create,
) : ViewModel() {

    /** The text being typed; the composer's text field is bound to it. */
    val draft: TextFieldState = savedStateHandle.saveable(key = DRAFT_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val hasDraftText = snapshotFlow { draft.text.isNotBlank() }
    private val error = MutableStateFlow<String?>(null)
    private val isSending = MutableStateFlow(false)

    /**
     * The message being edited, kept in the saved state with the draft, so an edit interrupted by process death comes
     * back as an edit (not as a new message).
     */
    private val editing = MutableStateFlow(restoreEditing())

    init {
        // Starting an edit (from the selection bar) puts the message's text into the draft; it is saved, not sent.
        viewModelScope.launch {
            mediator.editTarget.collect { target ->
                if (target == null) return@collect
                val text = (target.content as? TextMessage)?.text.orEmpty()
                setEditing(EditingMessage(target.conversationId, target.id, target.seqNo, text))
                draft.setTextAndPlaceCursorAtEnd(text)
                mediator.clearEditTarget()
            }
        }
        // Choosing a reply ends an edit.
        viewModelScope.launch {
            mediator.replyToMessage.collect { reply -> if (reply != null && editing.value != null) onCancelEdit() }
        }
    }

    private fun restoreEditing(): EditingMessage? {
        val id = savedStateHandle.get<String>(EDIT_ID_KEY) ?: return null
        return EditingMessage(
            conversationId = conversationId,
            messageId = id,
            seqNo = savedStateHandle.get<Long>(EDIT_SEQ_KEY) ?: return null,
            originalText = savedStateHandle.get<String>(EDIT_TEXT_KEY).orEmpty(),
        )
    }

    private fun setEditing(message: EditingMessage?) {
        editing.value = message
        savedStateHandle[EDIT_ID_KEY] = message?.messageId
        savedStateHandle[EDIT_SEQ_KEY] = message?.seqNo
        savedStateHandle[EDIT_TEXT_KEY] = message?.originalText
    }

    private val errors = combine(error, mediator.actionError) { own, action -> own ?: action }

    val state: StateFlow<ChatInputUiState> = combine(
        hasDraftText,
        mediator.replyToMessage,
        editing,
        errors,
        isSending
    ) { hasText, replyTo, editing, error, sending ->
        ChatInputUiState(
            hasDraftText = hasText,
            replyTo = replyTo,
            editing = editing,
            error = error,
            isSending = sending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatInputUiState()
    )

    fun onClearReply() {
        mediator.clearReplyTarget()
    }

    fun onJumpToReply() {
        mediator.replyToMessage.value?.let { reply ->
            mediator.requestScrollToMessage(reply.id)
        }
    }

    fun onDismissError() {
        error.value = null
        mediator.reportActionError(null)
    }

    /** Sends the draft, or saves it as the new text of the message being edited. */
    fun onSendText() {
        val text = draft.text.toString()
        if (text.isBlank()) return
        val current = editing.value
        if (current != null) saveEdit(current, text) else send(clearDraft = true) { replyTo -> MessageDraft.Text(text, replyTo) }
    }

    /** Stops editing; the draft (the edited text) is dropped. */
    fun onCancelEdit() {
        setEditing(null)
        draft.clearText()
    }

    /** The attach menu's "Poll": the screen opens the poll composer. */
    fun onCreatePoll() = mediator.requestNavigation(ConversationNavigationRequest.OpenCreatePoll)

    private fun saveEdit(message: EditingMessage, text: String) {
        if (isSending.value) return
        if (text.trim() == message.originalText) {
            onCancelEdit()
            return
        }
        isSending.value = true
        viewModelScope.launch {
            when (val result = editMessageUseCase(message.ref, text)) {
                MessageActionResult.Done -> {
                    setEditing(null)
                    draft.clearText()
                    error.value = null
                }
                is MessageActionResult.Failed -> error.value = result.error.toMessage()
            }
            isSending.value = false
        }
    }

    fun onImagesPicked(files: List<PlatformFile>) {
        if (files.isEmpty()) return
        val caption = draft.text.toString()
        send(clearDraft = true) { replyTo ->
            MessageDraft.Images(
                images = files.map { it.toLocalMedia(mimeType = "image/*") },
                caption = caption,
                replyTo = replyTo
            )
        }
    }

    fun onDocumentPicked(file: PlatformFile?) {
        file ?: return
        send(clearDraft = false) { replyTo ->
            MessageDraft.Document(
                file = file.toLocalMedia(mimeType = "application/octet-stream"),
                fileName = file.identifier.substringAfterLast('/').substringAfterLast(':'),
                replyTo = replyTo
            )
        }
    }

    fun onVoiceRecorded(filePath: String, durationMs: Long, waveForm: List<Int>) {
        send(clearDraft = false) { replyTo ->
            MessageDraft.Voice(
                recording = resolveFile(filePath).toLocalMedia(mimeType = "audio/mp4"),
                durationSeconds = ((durationMs + 999) / 1000).toInt(),
                waveForm = waveForm,
                replyTo = replyTo
            )
        }
    }

    fun onRecordingFailed(message: String) {
        error.value = message
    }

    private fun send(clearDraft: Boolean, buildDraft: suspend (replyTo: String?) -> MessageDraft) {
        if (isSending.value) return
        isSending.value = true
        val replyTo = mediator.replyToMessage.value

        viewModelScope.launch {
            try {
                sendMessageUseCase(conversationId, buildDraft(replyTo?.id))
                if (clearDraft) draft.clearText()
                if (replyTo != null) mediator.clearReplyTarget()
                error.value = null
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                error.value = "Couldn't send: ${e.message ?: "unknown error"}"
            } finally {
                isSending.value = false
            }
        }
    }

    private suspend fun PlatformFile.toLocalMedia(mimeType: String) = LocalMedia(
        identifier = identifier,
        mimeType = mimeType,
        sizeBytes = getSize()
    )
}

@Immutable
internal data class ChatInputUiState(
    /** Whether the draft has non-blank text (the text itself lives in [ChatInputViewModel.draft]). */
    val hasDraftText: Boolean = false,
    val replyTo: MessageUiItem? = null,
    /** Your message being edited: the draft holds its new text and "send" saves it. */
    val editing: EditingMessage? = null,
    val error: String? = null,
    val isSending: Boolean = false,
) {
    val canSendText: Boolean get() = hasDraftText && !isSending
}

private const val DRAFT_KEY = "draft"
private const val EDIT_ID_KEY = "editing_message_id"
private const val EDIT_SEQ_KEY = "editing_message_seq_no"
private const val EDIT_TEXT_KEY = "editing_message_text"
