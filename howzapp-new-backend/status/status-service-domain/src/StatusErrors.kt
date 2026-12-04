package com.techullurgy.howzapp.server.status.domain

import com.techullurgy.howzapp.server.platform.domain.DomainException

class InvalidStatusId : DomainException.InvalidInput("Malformed status id", "status.id_invalid")

class InvalidStatus(reason: String) : DomainException.InvalidInput(reason, "status.content_invalid")

/** Also for statuses the caller may not see: their existence is not revealed. */
class StatusNotFound : DomainException.NotFound("No such status", "status.not_found")

class OwnerOnly : DomainException.Forbidden("Only the owner can do that", "status.owner_only")
