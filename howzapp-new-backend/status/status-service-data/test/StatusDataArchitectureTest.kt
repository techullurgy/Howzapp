package com.techullurgy.howzapp.server.status.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class StatusDataArchitectureTest {
    @Test
    fun `status domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.status")
}
