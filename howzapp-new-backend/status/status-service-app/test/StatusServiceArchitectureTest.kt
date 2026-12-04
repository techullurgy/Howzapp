package com.techullurgy.howzapp.server.status

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class StatusServiceArchitectureTest {
    @Test
    fun `the status service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.status")
}
