package com.techullurgy.howzapp.server.user

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class UserServiceArchitectureTest {
    @Test
    fun `the user service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.user")
}
