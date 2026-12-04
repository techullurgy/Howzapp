package com.techullurgy.howzapp.server.auth.domain.model

import com.techullurgy.howzapp.server.auth.domain.InvalidPhoneNumber

/** A phone number in E.164 form (`+` country code and number, 7–15 digits in all). */
@JvmInline
value class PhoneNumber private constructor(val e164: String) {
    override fun toString(): String = e164

    /** The number with all but the last [VISIBLE_DIGITS] digits hidden, for logs. */
    fun masked(): String = e164.take(1) + "*".repeat(e164.length - 1 - VISIBLE_DIGITS) + e164.takeLast(VISIBLE_DIGITS)

    companion object {
        private val E164 = Regex("^\\+[1-9]\\d{6,14}$")
        private const val VISIBLE_DIGITS = 2

        /** Parses the client's E.164 value or throws [InvalidPhoneNumber]. */
        fun of(value: String): PhoneNumber = value.trim().takeIf(E164::matches)?.let(::PhoneNumber) ?: throw InvalidPhoneNumber()
    }
}
