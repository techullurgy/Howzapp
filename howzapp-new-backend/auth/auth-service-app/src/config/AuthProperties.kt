package com.techullurgy.howzapp.server.auth.config

import com.techullurgy.howzapp.server.auth.domain.model.AuthPolicy
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.time.Duration

/** `howzapp.auth.*`. */
@ConfigurationProperties(prefix = "howzapp.auth")
@Validated
data class AuthProperties(
    @Min(4) @Max(10) val codeLength: Int = 6,
    val codeTtl: Duration = Duration.ofMinutes(10),
    val resendAfter: Duration = Duration.ofSeconds(30),
    @Min(1) val maxCodeAttempts: Int = 5,
    val accessTokenTtl: Duration = Duration.ofMinutes(15),
    val refreshTokenTtl: Duration = Duration.ofDays(60),
    val jwt: Jwt = Jwt(),
    val sms: Sms = Sms(),
) {
    /**
     * @property issuer the `iss` claim; a URI (only compared, never fetched) so services can check it with
     *   `spring.security.oauth2.resourceserver.jwt.issuer-uri`.
     * @property privateKeyPem PKCS#8 RSA key (from a secret, e.g. env `AUTH_JWT_PRIVATE_KEY`); shared by all instances.
     * @property allowGeneratedKey without [privateKeyPem], generate a throw-away key (local runs and tests only).
     */
    data class Jwt(
        @NotBlank val issuer: String = "https://auth.howzapp",
        @NotBlank val keyId: String = "auth-1",
        val privateKeyPem: String? = null,
        val allowGeneratedKey: Boolean = false,
    )

    /** @property provider `log` (development: the code is written to the log). An SMS provider comes later. */
    data class Sms(@NotBlank val provider: String = "log")

    fun toPolicy() = AuthPolicy(codeLength, codeTtl, resendAfter, maxCodeAttempts, accessTokenTtl, refreshTokenTtl)
}
