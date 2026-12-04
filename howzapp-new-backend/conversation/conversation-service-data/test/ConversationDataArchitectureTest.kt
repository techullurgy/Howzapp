package com.techullurgy.howzapp.server.conversation.data

import com.techullurgy.howzapp.server.platform.testing.ArchitectureRules
import org.junit.jupiter.api.Test

class ConversationDataArchitectureTest {
    @Test
    fun `conversation domain and data follow the layering rules`() = ArchitectureRules.check("com.techullurgy.howzapp.server.conversation")
}
