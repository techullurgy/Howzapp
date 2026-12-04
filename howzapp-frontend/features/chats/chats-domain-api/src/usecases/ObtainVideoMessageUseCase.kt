package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage

/** The video content of a stored message; null when the message is unknown, deleted or not a video. */
interface ObtainVideoMessageUseCase {
    suspend operator fun invoke(conversationId: String, messageId: String): VideoMessage?
}
