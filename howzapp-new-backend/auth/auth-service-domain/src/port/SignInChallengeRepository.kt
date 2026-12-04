package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.SignInChallenge

interface SignInChallengeRepository {
    suspend fun find(phone: PhoneNumber): SignInChallenge?

    /** Stores [challenge], replacing any challenge for the same phone. */
    suspend fun save(challenge: SignInChallenge)

    /** Atomically counts one more wrong code; returns the new count (0 if there is no challenge). */
    suspend fun recordFailedAttempt(phone: PhoneNumber): Int

    suspend fun delete(phone: PhoneNumber)
}
