package com.techullurgy.howzapp.server.auth.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class AuthDataArchitectureTest {
    @Test
    fun `auth domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.auth")
}
