package com.techullurgy.howzapp.server.auth.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** A sign-in identity: the phone that proves it and the user id every other service knows the user by. */
data class Account(
    val userId: UserId,
    val phone: PhoneNumber,
    val createdAt: Instant,
)
