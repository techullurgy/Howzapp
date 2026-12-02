package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DefaultObtainUserFromUserIdUseCaseTest {

    @Test
    fun `when the user is stored then maps it using the contact when there is no name`() = runTest {
        val dao = mock<UserDao> {
            everySuspend { findUser("u1") } returns UserEntity(
                userId = "u1",
                userExistType = UserExistTypeStored.OWNER,
                contact = "+911234",
                displayName = null,
                avatarUrl = "https://cdn/u1.jpg",
                lastSeenTime = Instant.fromEpochMilliseconds(5_000)
            )
            everySuspend { findUser("missing") } returns null
        }
        val useCase = DefaultObtainUserFromUserIdUseCase(dao)

        val user = useCase(UserId("u1"))!!

        assertEquals(UserExistType.OWNER, user.userExistType)
        assertEquals("+911234", user.displayName)
        assertEquals("https://cdn/u1.jpg", user.profileUrl)
        assertEquals(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(5_000)), user.onlineStatus)
        assertNull(useCase(UserId("missing")))
    }
}
