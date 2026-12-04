package com.techullurgy.howzapp.server.auth.data.sms

import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.port.SignInCodeSender
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger(LoggingSignInCodeSender::class.java)

/**
 * Development sender: writes the code to the log instead of sending an SMS (`howzapp.auth.sms.provider=log`).
 * Never enable it in production.
 */
class LoggingSignInCodeSender : SignInCodeSender {
    override suspend fun send(phone: PhoneNumber, code: String) {
        log.info("Sign-in code for {}: {} (log sender, no SMS sent)", phone.masked(), code)
    }
}
