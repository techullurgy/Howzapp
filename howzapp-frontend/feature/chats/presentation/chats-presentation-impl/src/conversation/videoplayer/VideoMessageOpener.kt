package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens the player of a video message (by message id). Provided by the conversation screen, which
 * knows where to navigate; does nothing where it is not provided (previews, tests).
 */
internal val LocalVideoMessageOpener = staticCompositionLocalOf<(messageId: String) -> Unit> { {} }
