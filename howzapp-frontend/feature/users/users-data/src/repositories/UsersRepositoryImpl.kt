package com.techullurgy.howzapp.feature.users.data.repositories

import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import com.techullurgy.howzapp.feature.users.data.mappers.toDto
import com.techullurgy.howzapp.feature.users.data.mappers.toEntity
import com.techullurgy.howzapp.feature.users.data.mappers.toUser
import com.techullurgy.howzapp.feature.users.data.remote.UsersApi
import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [UsersRepository::class])
internal class UsersRepositoryImpl(
    @Provided private val userDao: UserDao,
    @Provided private val database: Database,
    @Provided private val sessionPreferences: UserSessionPreferences,
    private val usersApi: UsersApi,
) : UsersRepository {

    override fun observeSignedInUserId(): Flow<String?> =
        sessionPreferences.observeAuthInfo().map { it?.id }.distinctUntilChanged()

    override fun observeUser(userId: UserId): Flow<User?> =
        userDao.observeUser(userId.id).map { it?.toUser() }.distinctUntilChanged()

    override fun observeUsers(userIds: List<UserId>): Flow<List<User>> =
        userDao.observeUsers(userIds.map { it.id }).map { rows -> rows.map { it.toUser() } }.distinctUntilChanged()

    override fun observeOwner(): Flow<User?> =
        userDao.observeOwner().map { it?.toUser() }.distinctUntilChanged()

    override fun observeContacts(): Flow<List<User>> =
        userDao.observeContacts().map { rows -> rows.map { it.toUser() } }.distinctUntilChanged()

    override suspend fun findUser(userId: UserId): User? = userDao.findUser(userId.id)?.toUser()

    override suspend fun findOwner(): User? = userDao.findOwner()?.toUser()

    override suspend fun resolveUsers(userIds: List<UserId>): List<User> {
        val ids = userIds.map { it.id }
        val stored = userDao.findUsers(ids).associateBy { it.userId }
        val missing = ids.filterNot(stored::containsKey)
        if (missing.isNotEmpty()) {
            usersApi.queryUsers(missing).onSuccess { fetched ->
                database.withWriteTransaction {
                    userDao.upsertUsers(fetched.map { dto -> dto.toEntity(UserExistTypeStored.OTHER, userDao.findUser(dto.userId)) })
                }
            }
        }
        return userDao.findUsers(ids).associateBy { it.userId }.let { rows -> ids.mapNotNull { rows[it]?.toUser() } }
    }

    override suspend fun syncOwner(): Result<Unit> = usersApi.getMe().map { me ->
        database.withWriteTransaction {
            userDao.demoteOwnersOtherThan(me.userId)
            userDao.upsertUser(me.toEntity(UserExistTypeStored.OWNER, userDao.findUser(me.userId)))
        }
    }

    override suspend fun syncContacts(): Result<Unit> = usersApi.getContacts().map { contacts ->
        database.withWriteTransaction {
            val existing = userDao.findUsers(contacts.map { it.userId }).associateBy { it.userId }
            userDao.upsertUsers(contacts.map { it.toEntity(UserExistTypeStored.CONTACT, existing[it.userId]) })
            userDao.demoteContactsNotIn(contacts.map { it.userId })
        }
    }

    override suspend fun applyUserUpdate(user: User) {
        database.withWriteTransaction {
            val existing = userDao.findUser(user.userId.id) ?: return@withWriteTransaction
            userDao.upsertUser(user.toDto().toEntity(existing.userExistType, existing))
        }
    }

    override suspend fun updateOwner(profile: OwnerProfile) {
        userDao.updateOwnerProfile(
            displayName = profile.displayName,
            about = profile.about,
            avatarUrl = profile.avatarUrl
        )
    }
}
