package com.techullurgy.howzapp.server.realtime.data.redis

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RelayJsonTest {
    @Test
    fun `a relayed delivery keeps its payload byte for byte`() {
        val delivery = Delivery(UserId("ann"), """{"type":"chat.message_updated","conversationId":"c\"1","messageId":"m1"}""")

        assertEquals(delivery, RelayJson.decode(RelayJson.encode(delivery)))
    }
}
