package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DefaultObtainOwnerUserUseCaseTest {

    @Test
    fun `when the owner is stored then it is returned as the signed-in user`() = runTest {
        val dao = mock<UserDao> {
            everySuspend { findOwner() } returns UserEntity(
                userId = "me",
                userExistType = UserExistTypeStored.OWNER,
                contact = "+911234",
                displayName = "Me",
                avatarUrl = null,
                lastSeenTime = null
            )
        }

        val owner = DefaultObtainOwnerUserUseCase(dao)()!!

        assertEquals("me", owner.userId.id)
        assertEquals(UserExistType.OWNER, owner.userExistType)
    }

    @Test
    fun `when the owner is not stored yet then null is returned`() = runTest {
        val dao = mock<UserDao> { everySuspend { findOwner() } returns null }

        assertNull(DefaultObtainOwnerUserUseCase(dao)())
    }
}
