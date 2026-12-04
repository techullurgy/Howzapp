package com.techullurgy.howzapp.server.auth.domain

import com.techullurgy.howzapp.server.platform.domain.DomainException

class InvalidPhoneNumber : DomainException.InvalidInput("Phone must be in E.164 form, e.g. +15550000000", "auth.phone_invalid")

class ResendTooSoon(seconds: Long) :
    DomainException.RateLimited("A new code can be requested in $seconds s", "auth.code_resend_too_soon")

class WrongSignInCode : DomainException.Unauthenticated("The code is wrong", "auth.code_wrong")

class SignInCodeExpired : DomainException.Expired("The code has expired; request a new one", "auth.code_expired")

class TooManyCodeAttempts : DomainException.RateLimited("Too many wrong codes; request a new one", "auth.code_too_many_attempts")

class InvalidRefreshToken : DomainException.Unauthenticated("The refresh token is not valid", "auth.refresh_invalid")
