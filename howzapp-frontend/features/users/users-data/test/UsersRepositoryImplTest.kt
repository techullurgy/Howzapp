package com.techullurgy.howzapp.feature.users.data

import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import com.techullurgy.howzapp.feature.users.data.remote.UsersApi
import com.techullurgy.howzapp.feature.users.data.repositories.UsersRepositoryImpl
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class UsersRepositoryImplTest {

    private val seen = Instant.fromEpochMilliseconds(1_000)

    private class FakeApi : UsersApi {
        var me: Result<UserDto> = Result.failure(IllegalStateException("no /me"))
        var contacts: Result<List<UserDto>> = Result.success(emptyList())
        var lookup: (List<String>) -> Result<List<UserDto>> = { Result.success(emptyList()) }
        val queried = mutableListOf<List<String>>()

        override suspend fun getMe() = me
        override suspend fun getContacts() = contacts
        override suspend fun queryUsers(userIds: List<String>): Result<List<UserDto>> {
            queried += userIds
            return lookup(userIds)
        }
    }

    private class FakeSession(id: String?) : UserSessionPreferences {
        val state = MutableStateFlow(id?.let { AuthInfo(it, "a", "r") })
        override fun observeAuthInfo(): Flow<AuthInfo?> = state
        override suspend fun setAuthInfo(authInfo: AuthInfo?) { state.value = authInfo }
        override fun observeProfileSetupPending(): Flow<Boolean> = MutableStateFlow(false)
        override suspend fun setProfileSetupPending(pending: Boolean) = Unit
    }

    private fun dto(id: String, name: String? = id, avatar: String? = null, about: String? = null) =
        UserDto(userId = id, phone = "+9100000$id", displayName = name, avatarUrl = avatar, about = about)

    private fun repository(dao: FakeUserDao, api: FakeApi = FakeApi(), session: FakeSession = FakeSession("me")) =
        UsersRepositoryImpl(dao, DirectDatabase, session, api)

    @Test
    fun `when the owner is synced then it is stored as OWNER keeping its last seen and other owners are demoted`() = runTest {
        val dao = FakeUserDao(row("me", UserExistTypeStored.CONTACT, lastSeen = seen), row("old", UserExistTypeStored.OWNER))
        val api = FakeApi().apply { me = Result.success(dto("me", "Me", about = "Busy")) }

        assertTrue(repository(dao, api).syncOwner().isSuccess)

        val me = dao.rows.value.getValue("me")
        assertEquals(UserExistTypeStored.OWNER, me.userExistType)
        assertEquals("Me", me.displayName)
        assertEquals("Busy", me.about)
        assertEquals(seen, me.lastSeenTime)
        assertEquals(UserExistTypeStored.OTHER, dao.rows.value.getValue("old").userExistType)
    }

    @Test
    fun `when the owner sync fails then nothing is stored`() = runTest {
        val dao = FakeUserDao()

        assertTrue(repository(dao).syncOwner().isFailure)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `when contacts are synced then listed users become contacts and dropped contacts become others`() = runTest {
        val dao = FakeUserDao(
            row("me", UserExistTypeStored.OWNER),
            row("alice", UserExistTypeStored.OTHER, lastSeen = seen),
            row("gone", UserExistTypeStored.CONTACT),
        )
        val api = FakeApi().apply { contacts = Result.success(listOf(dto("alice", "Alice"), dto("bob", "Bob"))) }

        assertTrue(repository(dao, api).syncContacts().isSuccess)

        val rows = dao.rows.value
        assertEquals(UserExistTypeStored.CONTACT, rows.getValue("alice").userExistType)
        assertEquals(seen, rows.getValue("alice").lastSeenTime)
        assertEquals(UserExistTypeStored.CONTACT, rows.getValue("bob").userExistType)
        assertEquals(UserExistTypeStored.OTHER, rows.getValue("gone").userExistType)
        assertEquals(UserExistTypeStored.OWNER, rows.getValue("me").userExistType)
    }

    @Test
    fun `when the owner is in the contact list then it stays OWNER`() = runTest {
        val dao = FakeUserDao(row("me", UserExistTypeStored.OWNER))
        val api = FakeApi().apply { contacts = Result.success(listOf(dto("me"))) }

        repository(dao, api).syncContacts()

        assertEquals(UserExistTypeStored.OWNER, dao.rows.value.getValue("me").userExistType)
    }

    @Test
    fun `when users are resolved then only missing ones are fetched and stored as others in the asked order`() = runTest {
        val dao = FakeUserDao(row("alice", UserExistTypeStored.CONTACT, name = "Alice"))
        val api = FakeApi().apply { lookup = { ids -> Result.success(ids.filter { it != "ghost" }.map { dto(it, "Fetched $it") }) } }

        val users = repository(dao, api).resolveUsers(listOf(UserId("bob"), UserId("alice"), UserId("ghost")))

        assertEquals(listOf(listOf("bob", "ghost")), api.queried)
        assertEquals(listOf("bob", "alice"), users.map { it.userId.id })
        assertEquals(UserExistType.OTHER, users[0].userExistType)
        assertEquals(UserExistType.CONTACT, users[1].userExistType)
    }

    @Test
    fun `when every user is stored then resolving does not call the server`() = runTest {
        val api = FakeApi()

        repository(FakeUserDao(row("alice")), api).resolveUsers(listOf(UserId("alice")))

        assertEquals(emptyList(), api.queried)
    }

    @Test
    fun `when the lookup fails then the stored users are still returned`() = runTest {
        val api = FakeApi().apply { lookup = { Result.failure(IllegalStateException("offline")) } }

        val users = repository(FakeUserDao(row("alice")), api).resolveUsers(listOf(UserId("alice"), UserId("bob")))

        assertEquals(listOf("alice"), users.map { it.userId.id })
    }

    @Test
    fun `when a stored user's profile change is pushed then it is applied keeping type and last seen`() = runTest {
        val dao = FakeUserDao(row("alice", UserExistTypeStored.CONTACT, name = "Alice", lastSeen = seen))
        val pushed = User(UserId("alice"), "https://img/a.png", UserExistType.OTHER, "+910", "Alice B", UserOnlineStatus.None, "Hi")

        repository(dao).applyUserUpdate(pushed)

        val alice = dao.rows.value.getValue("alice")
        assertEquals("Alice B", alice.displayName)
        assertEquals("https://img/a.png", alice.avatarUrl)
        assertEquals("Hi", alice.about)
        assertEquals(UserExistTypeStored.CONTACT, alice.userExistType)
        assertEquals(seen, alice.lastSeenTime)
    }

    @Test
    fun `when an unknown user's profile change is pushed then it is ignored`() = runTest {
        val dao = FakeUserDao()
        val pushed = User(UserId("x"), null, UserExistType.OTHER, "+910", "X", UserOnlineStatus.None)

        repository(dao).applyUserUpdate(pushed)

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `when the owner profile is updated then only the OWNER row changes`() = runTest {
        val dao = FakeUserDao(row("me", UserExistTypeStored.OWNER, name = "Old", avatar = "a"), row("alice", UserExistTypeStored.CONTACT, name = "Alice"))
        val repository = repository(dao)

        repository.updateOwner(OwnerProfile(displayName = "New", about = "Busy", avatarUrl = null))

        val owner = repository.observeOwner().first()!!
        assertEquals("New", owner.name)
        assertEquals("Busy", owner.about)
        assertNull(owner.profileUrl)
        assertEquals("Alice", repository.findUser(UserId("alice"))!!.name)
    }

    @Test
    fun `when signed in or out then the signed-in user id follows the session`() = runTest {
        val session = FakeSession("me")
        val repository = repository(FakeUserDao(), session = session)

        assertEquals("me", repository.observeSignedInUserId().first())
        session.setAuthInfo(null)
        assertNull(repository.observeSignedInUserId().first())
    }
}
