package com.techullurgy.howzapp.server.auth.data.jwt

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.SecurityContext
import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.port.AccessTokenIssuer
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.time.Instant
import java.util.UUID

/**
 * Access tokens as RS256 JWTs: `iss` = [issuer], `sub` = user id, [PHONE_CLAIM] (E.164), `iat`, `exp`, a unique `jti`.
 */
class JwtAccessTokenIssuer(private val keys: SigningKeys, private val issuer: String) : AccessTokenIssuer {

    private val encoder = NimbusJwtEncoder(ImmutableJWKSet<SecurityContext>(JWKSet(keys.signingKey)))

    override fun issue(account: Account, issuedAt: Instant, expiresAt: Instant): String {
        val header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keys.signingKey.keyID).build()
        val claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(account.userId.value)
            .claim(PHONE_CLAIM, account.phone.e164)
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .id(UUID.randomUUID().toString())
            .build()
        return encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
    }

    companion object {
        /** The OIDC standard claim name. */
        const val PHONE_CLAIM = "phone_number"
    }
}
