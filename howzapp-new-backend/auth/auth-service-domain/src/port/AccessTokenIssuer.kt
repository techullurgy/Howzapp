package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.Account
import java.time.Instant

/**
 * Issues the short-lived access token every service accepts (a signed JWT whose subject is the user id; it also
 * carries the phone, so the user service can create a user it has not heard of yet).
 */
fun interface AccessTokenIssuer {
    fun issue(account: Account, issuedAt: Instant, expiresAt: Instant): String
}
