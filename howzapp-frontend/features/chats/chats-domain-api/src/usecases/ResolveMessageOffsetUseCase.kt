package com.techullurgy.howzapp.feature.chats.domain.api.usecases

interface ResolveMessageOffsetUseCase {
    suspend operator fun invoke(conversationId: String, messageId: String): Int?
}
