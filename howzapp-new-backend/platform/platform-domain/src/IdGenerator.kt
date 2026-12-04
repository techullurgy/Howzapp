package com.techullurgy.howzapp.server.platform.domain

import java.util.UUID

/** New ids as a port, so use cases are deterministic in tests. */
fun interface IdGenerator {
    fun newId(): String

    /** Random (version 4) UUIDs; wired as the default bean by platform-web. */
    object RandomUuid : IdGenerator {
        override fun newId(): String = UUID.randomUUID().toString()
    }
}
