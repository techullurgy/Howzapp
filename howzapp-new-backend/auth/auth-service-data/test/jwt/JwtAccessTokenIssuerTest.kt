package com.techullurgy.howzapp.server.auth.data.jwt

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import kotlin.test.assertEquals

class JwtAccessTokenIssuerTest {

    @Test
    fun `issues an RS256 token that verifies with the published key`() {
        val keys = SigningKeys.generate("key-1")
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        val token = JwtAccessTokenIssuer(keys, "https://auth.howzapp").issue(Account(UserId("u1"), PhoneNumber.of("+15550000001"), now), now, now.plusSeconds(900))

        val decoder = NimbusJwtDecoder.withPublicKey(keys.publicJwkSet.keys.single().toRSAKey().toRSAPublicKey()).build()
        val jwt = decoder.decode(token)

        assertEquals("u1", jwt.subject)
        assertEquals("+15550000001", jwt.getClaimAsString("phone_number"))
        assertEquals("https://auth.howzapp", jwt.issuer.toString())
        assertEquals(now.plusSeconds(900), jwt.expiresAt)
        assertEquals("key-1", jwt.headers["kid"])
        assertEquals("RS256", jwt.headers["alg"].toString())
    }

    @Test
    fun `the published key set holds no private part`() {
        val keys = SigningKeys.generate("key-1")

        assertEquals(false, keys.publicJwkSet.keys.single().isPrivate)
    }

    @Test
    fun `a PKCS8 PEM key is loaded with its public half`() {
        val generated = SigningKeys.generate("pem")
        val pem = "-----BEGIN PRIVATE KEY-----\n" +
            Base64.getMimeEncoder().encodeToString(generated.signingKey.toRSAPrivateKey().encoded) +
            "\n-----END PRIVATE KEY-----\n"

        val loaded = SigningKeys.fromPem(pem, "pem")

        assertEquals(generated.signingKey.toRSAPublicKey(), loaded.signingKey.toRSAPublicKey())
        assertEquals("pem", loaded.signingKey.keyID)
    }
}
