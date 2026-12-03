package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.ui.videoeditor.DefaultVideoFrameExtractor
import com.techullurgy.howzapp.core.ui.videoeditor.DefaultVideoTrimmer
import com.techullurgy.howzapp.core.ui.videoeditor.FramesCommand
import com.techullurgy.howzapp.core.ui.videoeditor.FramesStatus
import com.techullurgy.howzapp.core.ui.videoeditor.TrimCommand
import com.techullurgy.howzapp.core.ui.videoeditor.TrimRange
import com.techullurgy.howzapp.core.ui.videoeditor.retainVideoEditorPlatformContext
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules

/**
 * The video review step. Plays the kept part ([StatusVideoPreview]). Owns a frame extractor (the trim bar's frames, the length of a gallery
 * video) and a trimmer, both released when this leaves.
 *
 * The kept part starts as the first [StatusRules.MaxVideoDuration] (the whole video when it is
 * shorter) and can be changed with the trim bar, never longer than the limit. Send posts the
 * original file when all of it is kept, otherwise trims first and posts the trimmed copy.
 */
@Composable
internal fun StatusVideoReview(
    identifier: String,
    knownDurationMs: Long?,
    caption: TextFieldState,
    isPosting: Boolean,
    onPost: (identifier: String, durationMs: Long) -> Unit,
    onBack: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnPost by rememberUpdatedState(onPost)
    val currentOnError by rememberUpdatedState(onError)
    val maxDurationMs = StatusRules.MaxVideoDuration.inWholeMilliseconds

    val context = retainVideoEditorPlatformContext()
    val extractor = remember(context) { DefaultVideoFrameExtractor(context) }
    val trimmer = remember(context) { DefaultVideoTrimmer(context) }
    DisposableEffect(extractor, trimmer) {
        onDispose {
            extractor.dispatch(FramesCommand.Release)
            trimmer.dispatch(TrimCommand.Release)
        }
    }
    LaunchedEffect(identifier) {
        extractor.dispatch(FramesCommand.Load(identifier, frameCount = FRAME_COUNT, frameHeightPx = FRAME_HEIGHT_PX))
    }

    val frames by extractor.framesState
    val trim by trimmer.trimState
    val durationMs = frames.durationMs.takeIf { it > 0 } ?: knownDurationMs ?: 0L

    var range by rememberSaveable(identifier, durationMs, stateSaver = TrimRangeSaver) {
        mutableStateOf(TrimRange.initial(durationMs, maxDurationMs))
    }

    LaunchedEffect(trim.lastResult) {
        val result = trim.lastResult ?: return@LaunchedEffect
        trimmer.dispatch(TrimCommand.ConsumeResult)
        currentOnPost(result.filePath, result.durationMs)
    }
    LaunchedEffect(trim.error) {
        val error = trim.error ?: return@LaunchedEffect
        currentOnError("Couldn't trim the video: ${error.message}")
        trimmer.dispatch(TrimCommand.DismissError)
    }

    val problem = when {
        durationMs > 0 -> null
        frames.status == FramesStatus.FAILED -> "Can't read this video"
        else -> null
    }

    StatusVideoReviewContent(
        frames = frames,
        durationMs = durationMs,
        range = range,
        maxDurationMs = maxDurationMs,
        onRangeChange = { range = it },
        caption = caption,
        trimProgress = if (trim.isTrimming) trim.progress ?: 0f else null,
        isPosting = isPosting,
        problem = problem,
        onPost = {
            if (range.coversWhole(durationMs)) {
                currentOnPost(identifier, durationMs)
            } else {
                trimmer.dispatch(TrimCommand.Trim(identifier, range.startMs, range.endMs))
            }
        },
        onBack = onBack,
        modifier = modifier,
        player = {
            if (problem == null && durationMs > 0) {
                StatusVideoPreview(
                    identifier = identifier,
                    range = range,
                    suspended = isPosting || trim.isTrimming,
                )
            }
        },
    )
}

private const val FRAME_COUNT = 10
private const val FRAME_HEIGHT_PX = 160

private val TrimRangeSaver = listSaver<TrimRange, Long>(
    save = { listOf(it.startMs, it.endMs) },
    restore = { TrimRange(it[0], it[1]) },
)
