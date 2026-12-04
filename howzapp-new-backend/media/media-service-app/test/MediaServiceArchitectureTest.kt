package com.techullurgy.howzapp.server.media

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class MediaServiceArchitectureTest {
    @Test
    fun `the media service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.media")
}
