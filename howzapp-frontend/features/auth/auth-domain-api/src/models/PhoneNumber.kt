package com.techullurgy.howzapp.feature.auth.domain.api.models

import kotlin.jvm.JvmInline

/** A phone number in E.164 form: `+`, country code and number, 8 to 15 digits in all. */
@JvmInline
value class PhoneNumber private constructor(val e164: String) {
    companion object {
        /**
         * The number from what the user typed: [countryCode] (with or without `+`) and [number], ignoring spaces, dashes
         * and brackets. A leading trunk `0` of the national number is dropped ("09876…" in India is "9876…").
         * Null when it cannot be a valid number.
         */
        fun parse(countryCode: String, number: String): PhoneNumber? {
            val cc = countryCode.filter(Char::isDigit)
            val national = number.filter(Char::isDigit).trimStart('0')
            if (cc.isEmpty() || cc.length > 3 || cc.startsWith('0')) return null
            if (number.any { !it.isDigit() && it !in " -()." }) return null
            val digits = cc + national
            if (national.length < 4 || digits.length !in 8..15) return null
            return PhoneNumber("+$digits")
        }
    }
}
