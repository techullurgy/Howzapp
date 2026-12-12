package com.techullurgy.howzapp.server.realtime

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class RealtimeServiceArchitectureTest {
    @Test
    fun `the realtime service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.realtime")
}
