package com.techullurgy.howzapp.server.realtime.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class RealtimeDataArchitectureTest {
    @Test
    fun `realtime domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.realtime")
}
