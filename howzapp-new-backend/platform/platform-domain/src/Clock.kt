package com.techullurgy.howzapp.server.platform.domain

import java.time.Instant

/** Time as a port, so use cases are deterministic in tests. */
fun interface Clock {
    fun now(): Instant

    /** The real clock; wired as the default bean by platform-web. */
    object System : Clock {
        override fun now(): Instant = Instant.now()
    }
}
