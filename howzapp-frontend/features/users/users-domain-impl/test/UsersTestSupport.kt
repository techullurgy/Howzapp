package com.techullurgy.howzapp.feature.users.domain.impl

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.sync.UsersSyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal fun user(id: String, name: String? = id.replaceFirstChar(Char::uppercase), type: UserExistType = UserExistType.CONTACT, phone: String = "+91 98765 4321$id".take(16)) =
    User(
        userId = UserId(id),
        profileUrl = null,
        userExistType = type,
        contact = phone,
        name = name,
        onlineStatus = UserOnlineStatus.None,
    )

/** In-memory [UsersRepository] that records the calls the sync observer makes. */
internal class FakeUsersRepository(vararg initial: User) : UsersRepository {
    val users = MutableStateFlow(initial.associateBy { it.userId })
    val signedInUserId = MutableStateFlow<String?>(null)
    val calls = mutableListOf<String>()
    var failSync = false
    val resolved = mutableListOf<List<UserId>>()

    override fun observeSignedInUserId(): Flow<String?> = signedInUserId
    override fun observeUser(userId: UserId): Flow<User?> = users.map { it[userId] }
    override fun observeUsers(userIds: List<UserId>): Flow<List<User>> = users.map { all -> userIds.mapNotNull(all::get) }
    override fun observeOwner(): Flow<User?> = users.map { all -> all.values.firstOrNull { it.userExistType == UserExistType.OWNER } }
    override fun observeContacts(): Flow<List<User>> =
        users.map { all -> all.values.filter { it.userExistType == UserExistType.CONTACT }.sortedBy { it.displayName } }

    override suspend fun findUser(userId: UserId): User? = users.value[userId]
    override suspend fun findOwner(): User? = users.value.values.firstOrNull { it.userExistType == UserExistType.OWNER }

    override suspend fun resolveUsers(userIds: List<UserId>): List<User> {
        resolved += userIds
        return userIds.mapNotNull(users.value::get)
    }

    override suspend fun syncOwner(): Result<Unit> {
        calls += "syncOwner"
        return if (failSync) Result.failure(IllegalStateException("offline")) else Result.success(Unit)
    }

    override suspend fun syncContacts(): Result<Unit> {
        calls += "syncContacts"
        return if (failSync) Result.failure(IllegalStateException("offline")) else Result.success(Unit)
    }

    override suspend fun applyUserUpdate(user: User) {
        calls += "applyUserUpdate:${user.userId.id}"
    }

    override suspend fun updateOwner(profile: OwnerProfile) {
        calls += "updateOwner:${profile.displayName}"
    }
}

internal class FakeUsersSyncManager : UsersSyncManager {
    override val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Disconnected)
    override val events = MutableSharedFlow<UserEvent.Incoming>()
}
