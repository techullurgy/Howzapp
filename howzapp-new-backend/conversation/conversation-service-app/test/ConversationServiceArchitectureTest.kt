package com.techullurgy.howzapp.server.conversation

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class ConversationServiceArchitectureTest {
    @Test
    fun `the conversation service follows the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.conversation")
}
