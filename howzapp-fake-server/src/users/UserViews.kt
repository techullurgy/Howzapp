package com.techullurgy.howzapp.fakeserver.users

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.fakeserver.store.StoreData
import com.techullurgy.howzapp.fakeserver.store.UserRecord

/** Privacy rules shared by every response that carries a user. Run inside a store transaction. */

fun UserRecord.allows(audience: PrivacyAudienceDto, viewerId: String): Boolean =
    viewerId == userId || when (audience) {
        PrivacyAudienceDto.EVERYONE -> true
        PrivacyAudienceDto.CONTACTS -> viewerId in contacts
        PrivacyAudienceDto.NOBODY -> false
    }

/** [this] as [viewerId] may see them, urls still relative. */
fun UserRecord.viewFor(viewerId: String): UserDto = UserDto(
    userId = userId,
    phone = phone,
    displayName = displayName,
    avatarUrl = avatarUrl.takeIf { allows(privacy.profilePhoto, viewerId) },
    about = about.takeIf { allows(privacy.about, viewerId) },
)

fun UserRecord.presenceFor(viewerId: String, online: Boolean): PresenceDto =
    if (!allows(privacy.lastSeen, viewerId)) {
        PresenceDto(userId, PresenceStateDto.UNKNOWN)
    } else if (online) {
        PresenceDto(userId, PresenceStateDto.ONLINE)
    } else {
        PresenceDto(userId, PresenceStateDto.OFFLINE, lastSeen)
    }

/**
 * Everyone who has [userId] stored on their device: their contacts, people who have them as a contact and
 * everyone they share a conversation with.
 */
fun StoreData.audienceOf(userId: String): Set<String> = buildSet {
    users[userId]?.contacts?.let(::addAll)
    users.values.filter { userId in it.contacts }.forEach { add(it.userId) }
    conversationsOf(userId).forEach { addAll(it.participants) }
    remove(userId)
}
