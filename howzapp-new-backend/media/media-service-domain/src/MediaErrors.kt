package com.techullurgy.howzapp.server.media.domain

import com.techullurgy.howzapp.server.platform.domain.DomainException

class InvalidUploadSize(maxBytes: Long) :
    DomainException.InvalidInput("sizeBytes must be 1..$maxBytes", "media.size_invalid")

class TooManyUploads :
    DomainException.RateLimited("Too many unfinished uploads; finish or wait for some", "media.too_many_uploads")

/** Also for uploads of someone else and urls that aren't ours: their existence is not revealed. */
class UploadNotFound : DomainException.NotFound("No such upload", "media.upload_not_found")

class NotUploaded : DomainException.Conflict("The file has not been uploaded yet", "media.not_uploaded")

class UploadSizeMismatch :
    DomainException.RuleViolation("The uploaded file doesn't have the announced size", "media.size_mismatch")
