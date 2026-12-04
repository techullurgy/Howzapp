package com.techullurgy.howzapp.server.user.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** Tells other services about contact list changes (status keeps its own copy of who-sees-whom). */
interface UserEventPublisher {
    suspend fun contactAdded(owner: UserId, contact: UserId, at: Instant)

    suspend fun contactRemoved(owner: UserId, contact: UserId, at: Instant)
}
