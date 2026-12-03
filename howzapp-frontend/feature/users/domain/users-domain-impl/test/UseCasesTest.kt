package com.techullurgy.howzapp.feature.users.domain.impl

import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultObserveContactsUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultObserveUsersUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultObtainUserFromUserIdUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultResolveUsersUseCase
import com.techullurgy.howzapp.feature.users.domain.impl.usecases.DefaultUpdateOwnerUserUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UseCasesTest {

    private val me = user("me", "Me", UserExistType.OWNER)
    private val alice = user("alice", phone = "+919876500001")
    private val bob = user("bob", phone = "+919876500002")
    private val zed = user("zed", name = null, phone = "+12025550123")

    @Test
    fun `when the owner is stored then it is returned as the signed-in user`() = runTest {
        val repository = FakeUsersRepository(me, alice)

        assertEquals(me, DefaultObtainOwnerUserUseCase(repository)())
        assertEquals(me, DefaultObserveOwnerUserUseCase(repository)().first())
    }

    @Test
    fun `when the owner is not stored yet then null is returned`() = runTest {
        val repository = FakeUsersRepository(alice)

        assertNull(DefaultObtainOwnerUserUseCase(repository)())
        assertNull(DefaultObserveOwnerUserUseCase(repository)().first())
    }

    @Test
    fun `when a user is looked up by id then the stored user or null is returned`() = runTest {
        val repository = FakeUsersRepository(alice)

        assertEquals(alice, DefaultObtainUserFromUserIdUseCase(repository)(UserId("alice")))
        assertNull(DefaultObtainUserFromUserIdUseCase(repository)(UserId("nobody")))
    }

    @Test
    fun `when several users are observed then unknown ids are left out`() = runTest {
        val repository = FakeUsersRepository(alice, bob)

        val users = DefaultObserveUsersUseCase(repository)(listOf(UserId("bob"), UserId("nobody"), UserId("alice"))).first()

        assertEquals(listOf(bob, alice), users)
        assertEquals(emptyList(), DefaultObserveUsersUseCase(repository)(emptyList()).first())
    }

    @Test
    fun `when contacts are searched then name and number digits match`() = runTest {
        val useCase = DefaultObserveContactsUseCase(FakeUsersRepository(me, alice, bob, zed))

        assertEquals(listOf(alice, bob, zed), useCase().first().sortedBy { it.userId.id })
        assertEquals(listOf(alice), useCase("ALI").first())
        assertEquals(listOf(bob), useCase("98765 00002").first())
        assertEquals(listOf(zed), useCase("202").first())
        assertEquals(emptyList(), useCase("nobody").first())
    }

    @Test
    fun `when users are resolved then ids are de-duplicated and an empty list skips the repository`() = runTest {
        val repository = FakeUsersRepository(alice)
        val useCase = DefaultResolveUsersUseCase(repository)

        assertEquals(listOf(alice), useCase(listOf(UserId("alice"), UserId("alice"), UserId("x"))))
        assertEquals(emptyList(), useCase(emptyList()))
        assertEquals(listOf(listOf(UserId("alice"), UserId("x"))), repository.resolved)
    }

    @Test
    fun `when the owner profile is updated then the repository stores it`() = runTest {
        val repository = FakeUsersRepository(me)

        DefaultUpdateOwnerUserUseCase(repository)(OwnerProfile(displayName = "New", about = null, avatarUrl = null))

        assertEquals(listOf("updateOwner:New"), repository.calls)
    }
}
