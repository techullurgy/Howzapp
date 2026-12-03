package com.techullurgy.howzapp.feature.users.data

import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/** [UserDao] over a map, with the same semantics as the Room queries. */
internal class FakeUserDao(vararg initial: UserEntity) : UserDao {
    val rows = MutableStateFlow(initial.associateBy { it.userId })

    override suspend fun upsertUser(user: UserEntity) = rows.update { it + (user.userId to user) }
    override suspend fun upsertUsers(users: List<UserEntity>) = rows.update { it + users.associateBy { u -> u.userId } }
    override suspend fun findUser(userId: String) = rows.value[userId]
    override suspend fun findUsers(userIds: List<String>) = userIds.mapNotNull(rows.value::get)
    override suspend fun findOwner() = rows.value.values.firstOrNull { it.userExistType == UserExistTypeStored.OWNER }
    override fun observeUser(userId: String): Flow<UserEntity?> = rows.map { it[userId] }
    override fun observeUsers(userIds: List<String>): Flow<List<UserEntity>> = rows.map { all -> userIds.mapNotNull(all::get) }
    override fun observeOwner(): Flow<UserEntity?> = rows.map { all -> all.values.firstOrNull { it.userExistType == UserExistTypeStored.OWNER } }
    override fun observeContacts(): Flow<List<UserEntity>> = rows.map { all ->
        all.values.filter { it.userExistType == UserExistTypeStored.CONTACT }.sortedBy { (it.displayName ?: it.contact).lowercase() }
    }

    override suspend fun demoteContactsNotIn(contactIds: List<String>) = rows.update { all ->
        all.mapValues { (id, row) ->
            if (row.userExistType == UserExistTypeStored.CONTACT && id !in contactIds) row.copy(userExistType = UserExistTypeStored.OTHER) else row
        }
    }

    override suspend fun demoteOwnersOtherThan(ownerId: String) = rows.update { all ->
        all.mapValues { (id, row) ->
            if (row.userExistType == UserExistTypeStored.OWNER && id != ownerId) row.copy(userExistType = UserExistTypeStored.OTHER) else row
        }
    }

    override suspend fun updateOwnerProfile(displayName: String?, about: String?, avatarUrl: String?) = rows.update { all ->
        all.mapValues { (_, row) ->
            if (row.userExistType == UserExistTypeStored.OWNER) row.copy(displayName = displayName, about = about, avatarUrl = avatarUrl) else row
        }
    }

    override suspend fun findLastSeen(userId: String): Instant? = rows.value[userId]?.lastSeenTime
    override suspend fun updateLastSeen(userId: String, lastSeen: Instant) = rows.update { all ->
        all[userId]?.let { all + (userId to it.copy(lastSeenTime = lastSeen)) } ?: all
    }
}

internal object DirectDatabase : Database {
    override suspend fun <R> withWriteTransaction(block: suspend () -> R): R = block()
    override suspend fun <R> withReadTransaction(block: suspend () -> R): R = block()
    override suspend fun clearAll() = Unit
}

internal fun row(
    id: String,
    type: UserExistTypeStored = UserExistTypeStored.OTHER,
    name: String? = null,
    lastSeen: Instant? = null,
    avatar: String? = null,
    about: String? = null,
) = UserEntity(
    userId = id,
    userExistType = type,
    contact = "+9100000$id",
    displayName = name,
    avatarUrl = avatar,
    lastSeenTime = lastSeen,
    about = about,
)
