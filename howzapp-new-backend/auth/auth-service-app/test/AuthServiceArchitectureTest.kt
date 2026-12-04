package com.techullurgy.howzapp.server.auth

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class AuthServiceArchitectureTest {
    @Test
    fun `the auth service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.auth")
}
