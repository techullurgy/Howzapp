package com.techullurgy.howzapp.feature.chats.presentation.impl

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.ParticipantInfo
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CreateGroupUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditGroupUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ManageGroupMembersUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveContactsUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal fun testUser(id: String, name: String = id.replaceFirstChar { it.uppercase() }, type: UserExistType = UserExistType.CONTACT) =
    User(UserId(id), null, type, "+1555$id", name, UserOnlineStatus.None)

internal fun testGroup(id: String = "g1", title: String = "Trip", admins: Set<String> = setOf("me"), vararg members: String) =
    Conversation.Group(
        conversationId = id,
        title = title,
        avatarUrl = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        participants = members.map {
            ParticipantInfo(it, Instant.fromEpochMilliseconds(0), if (it in admins) GroupParticipantType.ADMIN else GroupParticipantType.MEMBER)
        },
    )

/** Contacts filtered like the real use case: name or number contains the query. */
internal class FakeContacts(vararg contacts: User) : ObserveContactsUseCase {
    val all = MutableStateFlow(contacts.toList())
    override fun invoke(query: String): Flow<List<User>> = all.map { users ->
        if (query.isBlank()) users else users.filter { query.lowercase() in it.displayName.lowercase() || query in it.contact }
    }
}

internal class FakeConversation(initial: Conversation?) : ObserveConversationUseCase {
    val value = MutableStateFlow(initial)
    override fun invoke(conversationId: String): Flow<Conversation?> = value
}

internal fun ownerOf(user: User?) = object : ObserveOwnerUserUseCase {
    override fun invoke(): Flow<User?> = flowOf(user)
}

internal class FakeCreateGroup(var result: CreateGroupResult = CreateGroupResult.Created("g-new")) : CreateGroupUseCase {
    val calls = mutableListOf<Triple<String, List<UserId>, String?>>()
    override suspend fun invoke(title: String, members: List<UserId>, iconFile: String?): CreateGroupResult {
        calls += Triple(title, members, iconFile)
        return result
    }
}

internal class FakeEditGroup(var result: GroupResult = GroupResult.Done) : EditGroupUseCase {
    val renamed = mutableListOf<String>()
    val icons = mutableListOf<String>()
    override suspend fun rename(conversationId: String, title: String): GroupResult = result.also { renamed += title }
    override suspend fun changeIcon(conversationId: String, iconFile: String): GroupResult = result.also { icons += iconFile }
}

internal class FakeManageMembers(var result: GroupResult = GroupResult.Done) : ManageGroupMembersUseCase {
    val calls = mutableListOf<String>()
    override suspend fun add(conversationId: String, userIds: List<UserId>) = result.also { calls += "add ${userIds.joinToString { it.id }}" }
    override suspend fun remove(conversationId: String, userId: UserId) = result.also { calls += "remove ${userId.id}" }
    override suspend fun setAdmin(conversationId: String, userId: UserId, admin: Boolean) =
        result.also { calls += "${if (admin) "promote" else "demote"} ${userId.id}" }
    override suspend fun leave(conversationId: String) = result.also { calls += "leave" }
}

/** Delivers pending snapshot writes (text typed into a `TextFieldState`) to `snapshotFlow`s, then runs what is due. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal fun kotlinx.coroutines.test.TestScope.settle() {
    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
    testScheduler.runCurrent()
}
