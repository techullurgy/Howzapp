package com.techullurgy.howzapp.server.auth.config

import com.techullurgy.howzapp.server.auth.data.jwt.JwtAccessTokenIssuer
import com.techullurgy.howzapp.server.auth.data.jwt.SigningKeys
import com.techullurgy.howzapp.server.auth.data.messaging.StreamAuthEventPublisher
import com.techullurgy.howzapp.server.auth.data.secrets.SecureSecretGenerator
import com.techullurgy.howzapp.server.auth.data.sms.LoggingSignInCodeSender
import com.techullurgy.howzapp.server.auth.domain.model.AuthPolicy
import com.techullurgy.howzapp.server.auth.domain.port.AccessTokenIssuer
import com.techullurgy.howzapp.server.auth.domain.port.AuthEventPublisher
import com.techullurgy.howzapp.server.auth.domain.port.SecretGenerator
import com.techullurgy.howzapp.server.auth.domain.port.SignInCodeSender
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder

private val log = LoggerFactory.getLogger(AuthConfiguration::class.java)

/** Wires the auth ports to their adapters. */
@Configuration(proxyBeanMethods = false)
class AuthConfiguration {

    @Bean
    fun authPolicy(properties: AuthProperties): AuthPolicy = properties.toPolicy()

    @Bean
    fun signingKeys(properties: AuthProperties): SigningKeys {
        val jwt = properties.jwt
        jwt.privateKeyPem?.takeIf(String::isNotBlank)?.let { return SigningKeys.fromPem(it, jwt.keyId) }
        check(jwt.allowGeneratedKey) {
            "howzapp.auth.jwt.private-key-pem is not set (set it, or allow-generated-key=true for local runs only)"
        }
        log.warn("Signing access tokens with a generated key: tokens die with this instance (local use only)")
        return SigningKeys.generate(jwt.keyId)
    }

    @Bean
    fun accessTokenIssuer(keys: SigningKeys, properties: AuthProperties): AccessTokenIssuer =
        JwtAccessTokenIssuer(keys, properties.jwt.issuer)

    /** The auth service checks its own tokens with its own key (other services fetch the JWKS). */
    @Bean
    fun jwtDecoder(keys: SigningKeys): ReactiveJwtDecoder =
        NimbusReactiveJwtDecoder.withPublicKey(keys.signingKey.toRSAPublicKey()).build()

    @Bean
    fun secretGenerator(): SecretGenerator = SecureSecretGenerator()

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "howzapp.auth.sms", name = ["provider"], havingValue = "log", matchIfMissing = true)
    fun logSignInCodeSender(): SignInCodeSender = LoggingSignInCodeSender()

    @Bean
    fun authEventPublisher(events: EventPublisher): AuthEventPublisher = StreamAuthEventPublisher(events)
}
