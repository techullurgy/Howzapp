package com.techullurgy.howzapp.server.media.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class MediaDataArchitectureTest {
    @Test
    fun `media domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.media")
}
