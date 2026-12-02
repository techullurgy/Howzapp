package com.techullurgy.howzapp.feature.status.presentation.impl

import com.techullurgy.howzapp.feature.status.presentation.impl.screens.formatElapsed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class StatusTimeFormatTest {
    @Test
    fun `when little time passed then it is just now`() {
        assertEquals("just now", formatElapsed(Now - 59.seconds, Now))
        assertEquals("just now", formatElapsed(Now, Now))
    }

    @Test
    fun `when minutes passed then it shows minutes`() {
        assertEquals("1m ago", formatElapsed(Now - 60.seconds, Now))
        assertEquals("59m ago", formatElapsed(Now - 59.minutes - 59.seconds, Now))
    }

    @Test
    fun `when hours passed then it shows whole hours`() {
        assertEquals("1h ago", formatElapsed(Now - 60.minutes, Now))
        assertEquals("23h ago", formatElapsed(Now - 23.hours - 59.minutes, Now))
    }
}
