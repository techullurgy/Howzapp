package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.fakes.UserFixture
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class UserProvisioningTest {
    private val f = UserFixture()

    @Test
    fun `creating twice keeps the first user`() = runTest {
        val first = f.provisioning.ensure(UserId("u1"), "+15550000001", Instant.EPOCH)
        val again = f.provisioning.ensure(UserId("u1"), "+15550000001", Instant.parse("2026-01-01T00:00:00Z"))

        assertEquals(first, again)
        assertEquals(1, f.users.byId.size)
    }
}
