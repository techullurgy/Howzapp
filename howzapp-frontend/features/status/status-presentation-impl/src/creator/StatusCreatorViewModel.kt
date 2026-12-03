package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.core.files.PlatformFileFactory
import com.techullurgy.howzapp.feature.status.domain.api.models.CreateStatusResult
import com.techullurgy.howzapp.feature.status.domain.api.models.LocalStatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusDraft
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import com.techullurgy.howzapp.feature.status.domain.api.usecases.CreateStatusUseCase
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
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
 * The status creator: which step is shown, the text and caption being typed, and posting.
 *
 * Capturing (camera, recorder, trimmer) happens in the step composables, which own those
 * platform wrappers; they hand the finished file to this ViewModel. Posting queues the status
 * with [CreateStatusUseCase] and closes the creator; the upload continues in the background and
 * shows in the status list.
 *
 * The text, the caption, the capture mode and the text background are kept in the
 * [SavedStateHandle]; a review step is not (after process death the creator reopens on capture).
 */
@OptIn(SavedStateHandleSaveableApi::class)
@KoinViewModel
internal class StatusCreatorViewModel(
    @Provided private val createStatusUseCase: CreateStatusUseCase,
    @InjectedParam start: StatusCreatorStart,
    private val savedStateHandle: SavedStateHandle,
    private val resolveFile: (String) -> PlatformFile = PlatformFileFactory::create,
) : ViewModel() {

    /** The text of a text status. */
    val statusText: TextFieldState =
        savedStateHandle.saveable(key = TEXT_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    /** The caption of a photo or video. */
    val caption: TextFieldState =
        savedStateHandle.saveable(key = CAPTION_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val step = MutableStateFlow<CreatorStep>(
        CreatorStep.Capture(savedStateHandle.get<String>(MODE_KEY)?.let(CaptureMode::valueOf) ?: start.toCaptureMode())
    )
    private val backgroundIndex = MutableStateFlow(savedStateHandle.get<Int>(BACKGROUND_KEY) ?: 0)
    private val isPosting = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val closeChannel = Channel<Unit>(Channel.CONFLATED)

    /** Emits when the creator should close (posted, or the user left). */
    val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()

    private val canPostText = snapshotFlow { statusText.text.isNotBlank() }

    val state: StateFlow<StatusCreatorUiState> = combine(
        step, backgroundIndex, canPostText, isPosting, message
    ) { step, background, canPostText, posting, message ->
        StatusCreatorUiState(
            step = step,
            textBackground = StatusTextBackgrounds[background % StatusTextBackgrounds.size],
            canPostText = canPostText,
            isPosting = posting,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatusCreatorUiState(
            step = step.value,
            textBackground = StatusTextBackgrounds[backgroundIndex.value % StatusTextBackgrounds.size],
        )
    )

    // ── Capture ───────────────────────────────────────────────────────────────

    fun onModeSelected(mode: CaptureMode) {
        if (isPosting.value) return
        savedStateHandle[MODE_KEY] = mode.name
        step.value = CreatorStep.Capture(mode)
    }

    fun onNextBackground() {
        backgroundIndex.update { (it + 1) % StatusTextBackgrounds.size }
        savedStateHandle[BACKGROUND_KEY] = backgroundIndex.value
    }

    fun onPhotoCaptured(filePath: String) {
        step.value = CreatorStep.ReviewImage(filePath)
    }

    fun onVideoCaptured(filePath: String, durationMs: Long) {
        step.value = CreatorStep.ReviewVideo(filePath, knownDurationMs = durationMs)
    }

    fun onImagePicked(file: PlatformFile) {
        step.value = CreatorStep.ReviewImage(file.identifier)
    }

    fun onVideoPicked(file: PlatformFile) {
        step.value = CreatorStep.ReviewVideo(file.identifier, knownDurationMs = null)
    }

    fun onAudioRecorded(filePath: String, durationMs: Long) {
        step.value = CreatorStep.ReviewAudio(filePath, durationMs)
    }

    /** Leave a review and capture again, in the mode it came from. */
    fun onBackToCapture() {
        if (isPosting.value) return
        val mode = when (step.value) {
            is CreatorStep.ReviewAudio -> CaptureMode.AUDIO
            is CreatorStep.Capture -> return
            else -> CaptureMode.CAMERA
        }
        caption.clearText()
        step.value = CreatorStep.Capture(mode)
    }

    fun onClose() {
        closeChannel.trySend(Unit)
    }

    fun onError(text: String) {
        message.value = text
    }

    fun onMessageShown() {
        message.value = null
    }

    // ── Posting ───────────────────────────────────────────────────────────────

    fun onPostText() {
        val text = statusText.text.toString()
        if (text.isBlank()) return
        val background = state.value.textBackground
        post { StatusDraft.Text(text.trim(), background) }
    }

    fun onPostImage() {
        val review = step.value as? CreatorStep.ReviewImage ?: return
        val caption = caption.text.toString()
        post { StatusDraft.Image(review.identifier.toLocalMedia(mimeTypeOf(review.identifier, "image/jpeg")), caption) }
    }

    /** [identifier] is the original video, or the trimmed copy when the user trimmed it. */
    fun onPostVideo(identifier: String, durationMs: Long) {
        val caption = caption.text.toString()
        post {
            StatusDraft.Video(
                video = identifier.toLocalMedia(mimeTypeOf(identifier, "video/mp4")),
                durationSeconds = durationMs.toWholeSeconds(StatusRules.MaxVideoDuration.inWholeSeconds),
                caption = caption,
            )
        }
    }

    fun onPostAudio() {
        val review = step.value as? CreatorStep.ReviewAudio ?: return
        post {
            StatusDraft.Audio(
                audio = review.filePath.toLocalMedia("audio/mp4"),
                durationSeconds = review.durationMs.toWholeSeconds(StatusRules.MaxAudioDuration.inWholeSeconds),
            )
        }
    }

    private fun post(buildDraft: suspend () -> StatusDraft) {
        if (isPosting.value) return
        isPosting.value = true
        viewModelScope.launch {
            try {
                when (createStatusUseCase(buildDraft())) {
                    is CreateStatusResult.Queued -> {
                        statusText.clearText()
                        caption.clearText()
                        closeChannel.send(Unit)
                    }
                    CreateStatusResult.AlreadyInProgress ->
                        message.value = "Your previous status is still posting. Wait for it, or retry or discard it in the status list."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                message.value = e.message ?: "This status can't be posted"
            } catch (e: Exception) {
                message.value = "Couldn't read the file"
            } finally {
                isPosting.value = false
            }
        }
    }

    private suspend fun String.toLocalMedia(mimeType: String) = LocalStatusMedia(
        identifier = this,
        mimeType = mimeType,
        sizeBytes = resolveFile(this).getSize(),
    )

    private companion object {
        const val TEXT_KEY = "status_creator_text"
        const val CAPTION_KEY = "status_creator_caption"
        const val MODE_KEY = "status_creator_mode"
        const val BACKGROUND_KEY = "status_creator_background"
    }
}

/** Rounded to whole seconds, within 1..[max] (a recording that ran a few ms over the limit still posts). */
internal fun Long.toWholeSeconds(max: Long): Int = ((this + 500) / 1000).coerceIn(1, max).toInt()

/** The MIME type from the file extension; [fallback] when there is none (e.g. a content:// URI). */
internal fun mimeTypeOf(identifier: String, fallback: String): String =
    when (identifier.substringAfterLast('/').substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "heic" -> "image/heic"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "mov" -> "video/quicktime"
        "m4a" -> "audio/mp4"
        else -> fallback
    }
