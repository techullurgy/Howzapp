package com.techullurgy.howzapp.server.auth.data.jwt

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import java.security.KeyFactory
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.Base64

/**
 * The RSA key access tokens are signed with (RS256). Every instance of the auth service must use the same key, so in
 * production it comes from configuration ([fromPem]); [generate] is for local runs and tests only.
 * Other services verify tokens with [publicJwkSet], served at `/.well-known/jwks.json`.
 */
class SigningKeys(val signingKey: RSAKey) {

    val publicJwkSet: JWKSet get() = JWKSet(signingKey.toPublicJWK())

    companion object {
        private const val KEY_SIZE = 2048

        fun generate(keyId: String): SigningKeys = SigningKeys(
            RSAKeyGenerator(KEY_SIZE).keyID(keyId).keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).generate(),
        )

        /** [privateKeyPem]: a PKCS#8 `-----BEGIN PRIVATE KEY-----` RSA key; the public key is derived from it. */
        fun fromPem(privateKeyPem: String, keyId: String): SigningKeys {
            val der = Base64.getMimeDecoder().decode(
                privateKeyPem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").trim(),
            )
            val factory = KeyFactory.getInstance("RSA")
            val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(der)) as RSAPrivateCrtKey
            val publicKey = factory.generatePublic(RSAPublicKeySpec(privateKey.modulus, privateKey.publicExponent)) as RSAPublicKey
            return SigningKeys(
                RSAKey.Builder(publicKey).privateKey(privateKey).keyID(keyId)
                    .keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).build(),
            )
        }
    }
}
