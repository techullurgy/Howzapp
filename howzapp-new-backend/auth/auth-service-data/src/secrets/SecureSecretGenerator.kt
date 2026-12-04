package com.techullurgy.howzapp.server.auth.data.secrets

import com.techullurgy.howzapp.server.auth.domain.port.SecretGenerator
import java.security.SecureRandom
import java.util.Base64

/** Codes and tokens from [SecureRandom]. Refresh tokens carry 256 random bits, base64url without padding. */
class SecureSecretGenerator(private val random: SecureRandom = SecureRandom()) : SecretGenerator {

    override fun numericCode(length: Int): String = buildString(length) {
        repeat(length) { append(random.nextInt(DECIMAL)) }
    }

    override fun token(): String = ByteArray(TOKEN_BYTES).also(random::nextBytes).let(Base64.getUrlEncoder().withoutPadding()::encodeToString)

    private companion object {
        const val DECIMAL = 10
        const val TOKEN_BYTES = 32
    }
}
