package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ToggleMessageReactionUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Factory
internal class DefaultToggleMessageReactionUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    private val clock: Clock = Clock.System,
    private val newId: () -> String = { Uuid.random().toString() },
) : ToggleMessageReactionUseCase {

    override suspend operator fun invoke(conversationId: String, messageId: String, emoji: String): String? {
        val me = obtainOwnerUserUseCase()?.userId ?: return null
        val message = conversationRepository.findMessageInConversation(conversationId, messageId) ?: return null
        if (message.deleted) return null

        val now = clock.now()
        val alreadyMine = message.reactions.any { it.userId == me && it.emoji == emoji }
        val othersReactions = message.reactions.filterNot { it.userId == me }
        val newEmoji = if (alreadyMine) null else emoji
        val reactions = if (newEmoji == null) othersReactions else othersReactions + MessageReaction(newEmoji, me, now)

        if (!conversationRepository.updateMessageReactions(conversationId, messageId, reactions)) return null
        conversationRepository.savePendingMessageReaction(
            PendingMessageReaction(
                id = newId(),
                conversationId = conversationId,
                messageId = messageId,
                emoji = newEmoji,
                createdAt = now
            )
        )
        return newEmoji
    }
}
