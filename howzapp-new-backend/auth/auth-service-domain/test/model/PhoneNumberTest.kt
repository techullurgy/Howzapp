package com.techullurgy.howzapp.server.auth.domain.model

import com.techullurgy.howzapp.server.auth.domain.InvalidPhoneNumber
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class PhoneNumberTest {
    @Test
    fun `accepts E164 and trims`() {
        assertEquals("+15550000000", PhoneNumber.of(" +15550000000 ").e164)
    }

    @Test
    fun `rejects numbers that are not E164`() {
        listOf("15550000000", "+0555000000", "+1555", "+1555abc0000", "+1234567890123456").forEach {
            assertThrows<InvalidPhoneNumber>(it) { PhoneNumber.of(it) }
        }
    }

    @Test
    fun `masks all but the last two digits`() {
        assertEquals("+*********00", PhoneNumber.of("+15550000000").masked())
    }
}
