package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag

/** The part of the width, from each edge, where a tap moves to the next or previous status. */
internal const val StatusTapZoneFraction = 0.3f

/**
 * Touch handling of a status:
 * - a tap in the right part of the width ([onTapNext]) or the left part ([onTapPrevious]);
 *   a tap in the middle does nothing;
 * - while a finger is down ([onPressedChange] true) the status is held; releasing or dragging
 *   away (which hands the gesture to the pager's swipe between users) lets it go.
 */
@Composable
internal fun StatusGestureLayer(
    onTapNext: () -> Unit,
    onTapPrevious: () -> Unit,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTapNext by rememberUpdatedState(onTapNext)
    val currentOnTapPrevious by rememberUpdatedState(onTapPrevious)
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)

    Box(
        modifier = modifier
            .testTag("status_gesture_layer")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        currentOnPressedChange(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            currentOnPressedChange(false)
                        }
                    },
                    onTap = { offset ->
                        when {
                            offset.x >= size.width * (1f - StatusTapZoneFraction) -> currentOnTapNext()
                            offset.x <= size.width * StatusTapZoneFraction -> currentOnTapPrevious()
                        }
                    }
                )
            }
    )
}
