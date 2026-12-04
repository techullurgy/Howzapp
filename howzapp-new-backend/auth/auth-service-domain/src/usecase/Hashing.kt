package com.techullurgy.howzapp.server.auth.domain.usecase

import java.security.MessageDigest

/** SHA-256 in hex: secrets (codes, refresh tokens) are stored only as hashes. */
internal fun sha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray()).toHexString()

/** Compares two hashes in constant time. */
internal fun sameHash(a: String, b: String): Boolean = MessageDigest.isEqual(a.encodeToByteArray(), b.encodeToByteArray())
