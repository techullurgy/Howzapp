package com.techullurgy.howzapp.server.user.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class UserDataArchitectureTest {
    @Test
    fun `user domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.user")
}
