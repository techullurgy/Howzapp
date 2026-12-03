package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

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

/**
 * The composer: draft text, reply target and sending. Each send queues an outbox entry; the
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
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
    savedStateHandle: SavedStateHandle,
    private val resolveFile: (String) -> PlatformFile = PlatformFileFactory::create,
) : ViewModel() {

    /** The text being typed; the composer's text field is bound to it. */
    val draft: TextFieldState = savedStateHandle.saveable(key = DRAFT_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val hasDraftText = snapshotFlow { draft.text.isNotBlank() }
    private val error = MutableStateFlow<String?>(null)
    private val isSending = MutableStateFlow(false)

    val state: StateFlow<ChatInputUiState> = combine(
        hasDraftText,
        mediator.replyToMessage,
        error,
        isSending
    ) { hasText, replyTo, error, sending ->
        ChatInputUiState(
            hasDraftText = hasText,
            replyTo = replyTo,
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
    }

    fun onSendText() {
        val text = draft.text.toString()
        if (text.isBlank()) return
        send(clearDraft = true) { replyTo -> MessageDraft.Text(text, replyTo) }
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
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
    val error: String? = null,
    val isSending: Boolean = false,
) {
    val canSendText: Boolean get() = hasDraftText && !isSending
}

private const val DRAFT_KEY = "draft"
