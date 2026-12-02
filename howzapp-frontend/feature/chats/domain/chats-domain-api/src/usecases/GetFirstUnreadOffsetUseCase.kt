package com.techullurgy.howzapp.feature.chats.domain.api.usecases

interface GetFirstUnreadOffsetUseCase {
    suspend operator fun invoke(conversationId: String): Int?
}
