package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupException
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.GroupRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CreateGroupUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditGroupUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ManageGroupMembersUseCase
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.StoreConversationTask
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/** A group name the server accepts: trimmed, 1..[GroupLimits.MAX_TITLE_LENGTH] characters; null otherwise. */
internal fun validGroupTitle(title: String): String? =
    title.trim().takeIf { it.isNotEmpty() && it.length <= GroupLimits.MAX_TITLE_LENGTH }

private val Throwable.groupError: GroupError
    get() = (this as? GroupException)?.error ?: GroupError.Unknown

@Factory
internal class DefaultCreateGroupUseCase(
    @Provided private val groupRepository: GroupRepository,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val resolveUsers: ResolveUsersUseCase,
) : CreateGroupUseCase {

    override suspend fun invoke(title: String, members: List<UserId>, iconFile: String?): CreateGroupResult {
        val name = validGroupTitle(title) ?: return CreateGroupResult.Failed(GroupError.Rejected)
        val others = members.distinct()
        if (others.isEmpty() || others.size > GroupLimits.MAX_OTHER_MEMBERS) return CreateGroupResult.Failed(GroupError.Rejected)

        return groupRepository.createGroup(name, others, iconFile).fold(
            onSuccess = { group ->
                // If a member can't be stored now, the next sync stores the group (it is created either way).
                StoreConversationTask(conversationRepository, resolveUsers).store(group)
                CreateGroupResult.Created(group.conversationId)
            },
            onFailure = { CreateGroupResult.Failed(it.groupError) }
        )
    }
}

@Factory
internal class DefaultEditGroupUseCase(
    @Provided private val groupRepository: GroupRepository,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val resolveUsers: ResolveUsersUseCase,
) : EditGroupUseCase {

    override suspend fun rename(conversationId: String, title: String): GroupResult {
        val name = validGroupTitle(title) ?: return GroupResult.Failed(GroupError.Rejected)
        return groupRepository.renameGroup(conversationId, name).stored()
    }

    override suspend fun changeIcon(conversationId: String, iconFile: String): GroupResult =
        groupRepository.changeGroupIcon(conversationId, iconFile).stored()

    private suspend fun Result<Conversation.Group>.stored(): GroupResult = fold(
        onSuccess = { group ->
            StoreConversationTask(conversationRepository, resolveUsers).store(group)
            GroupResult.Done
        },
        onFailure = { GroupResult.Failed(it.groupError) }
    )
}

@Factory
internal class DefaultManageGroupMembersUseCase(
    @Provided private val groupRepository: GroupRepository,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val resolveUsers: ResolveUsersUseCase,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
) : ManageGroupMembersUseCase {

    private val store get() = StoreConversationTask(conversationRepository, resolveUsers)

    override suspend fun add(conversationId: String, userIds: List<UserId>): GroupResult {
        var failure: Throwable? = null
        for (userId in userIds.distinct()) {
            failure = groupRepository.addMember(conversationId, userId).exceptionOrNull()
            if (failure != null) break
        }
        store.refresh(conversationId)
        return failure?.let { GroupResult.Failed(it.groupError) } ?: GroupResult.Done
    }

    override suspend fun remove(conversationId: String, userId: UserId): GroupResult =
        groupRepository.removeMember(conversationId, userId).refreshed(conversationId)

    override suspend fun setAdmin(conversationId: String, userId: UserId, admin: Boolean): GroupResult =
        groupRepository.setAdmin(conversationId, userId, admin).refreshed(conversationId)

    override suspend fun leave(conversationId: String): GroupResult {
        val me = obtainOwnerUserUseCase()?.userId ?: return GroupResult.Failed(GroupError.Unknown)
        return groupRepository.removeMember(conversationId, me).fold(
            onSuccess = {
                // The server no longer shows the group to a former member: drop yourself from the stored one.
                val group = conversationRepository.findConversation(conversationId) as? Conversation.Group
                if (group != null) {
                    conversationRepository.saveConversation(group.copy(participants = group.participants.filterNot { it.userId == me.id }))
                }
                GroupResult.Done
            },
            onFailure = { GroupResult.Failed(it.groupError) }
        )
    }

    private suspend fun Result<Unit>.refreshed(conversationId: String): GroupResult = fold(
        onSuccess = {
            store.refresh(conversationId)
            GroupResult.Done
        },
        onFailure = { GroupResult.Failed(it.groupError) }
    )
}
