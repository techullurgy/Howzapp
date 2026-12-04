package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import org.springframework.stereotype.Service

/**
 * Who has a user stored on their device and so must hear about changes: the user's contacts and the people who have
 * the user as a contact. (Chat partners who are neither join when the conversation service shares them.)
 */
@Service
class AudienceResolver(private val contacts: ContactRepository) {

    suspend fun audienceOf(userId: UserId): Set<UserId> =
        (contacts.contactsOf(userId) + contacts.ownersOf(userId)).toSet() - userId
}
