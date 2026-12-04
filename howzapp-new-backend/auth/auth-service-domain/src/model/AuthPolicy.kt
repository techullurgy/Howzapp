package com.techullurgy.howzapp.server.auth.domain.model

import java.time.Duration

/** The tunable rules of sign-in and sessions (bound from `howzapp.auth.*` by auth-app). */
data class AuthPolicy(
    val codeLength: Int = 6,
    val codeTtl: Duration = Duration.ofMinutes(10),
    val resendAfter: Duration = Duration.ofSeconds(30),
    val maxCodeAttempts: Int = 5,
    val accessTokenTtl: Duration = Duration.ofMinutes(15),
    val refreshTokenTtl: Duration = Duration.ofDays(60),
) {
    init {
        require(codeLength in 4..10) { "codeLength must be 4..10" }
        require(maxCodeAttempts > 0) { "maxCodeAttempts must be positive" }
        require(!codeTtl.isNegative && !codeTtl.isZero) { "codeTtl must be positive" }
        require(!accessTokenTtl.isNegative && !accessTokenTtl.isZero) { "accessTokenTtl must be positive" }
        require(refreshTokenTtl > accessTokenTtl) { "refreshTokenTtl must be longer than accessTokenTtl" }
    }
}
