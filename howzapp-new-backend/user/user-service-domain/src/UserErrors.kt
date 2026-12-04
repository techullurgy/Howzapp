package com.techullurgy.howzapp.server.user.domain

import com.techullurgy.howzapp.server.platform.domain.DomainException
import com.techullurgy.howzapp.server.platform.domain.UserId

class UserNotFound(userId: UserId) : DomainException.NotFound("User $userId not found", "user.not_found")

class ContactNotFound : DomainException.NotFound("No Howzapp user with that phone or id", "user.contact_not_found")

class InvalidDisplayName : DomainException.InvalidInput("Name must be 1..${com.techullurgy.howzapp.server.user.domain.model.User.MAX_DISPLAY_NAME} characters", "user.display_name_invalid")

class InvalidAbout : DomainException.InvalidInput("About must be at most ${com.techullurgy.howzapp.server.user.domain.model.User.MAX_ABOUT} characters", "user.about_invalid")

class InvalidAvatarUrl : DomainException.InvalidInput("Avatar must be an http(s) url", "user.avatar_invalid")

class InvalidContactRequest : DomainException.InvalidInput("Give exactly one of phone or userId", "user.contact_request_invalid")

class CannotAddSelf : DomainException.RuleViolation("You can't add yourself", "user.contact_self")

class TooManyUsersRequested(max: Int) : DomainException.InvalidInput("At most $max users per request", "user.query_too_large")
