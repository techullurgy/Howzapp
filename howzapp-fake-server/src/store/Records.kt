package com.techullurgy.howzapp.fakeserver.store

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageReactionDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.StatusContentDto

/**
 * In-memory rows. They are mutable and only touched inside [FakeStore.tx]. Media urls in them are stored relative
 * (`/media/...`, see `MediaUrls`).
 */
class UserRecord(
    val userId: String,
    val phone: String,
    var displayName: String?,
    var avatarUrl: String?,
    var about: String?,
    var privacy: PrivacySettingsDto = PrivacySettingsDto(
        lastSeen = PrivacyAudienceDto.EVERYONE,
        profilePhoto = PrivacyAudienceDto.EVERYONE,
        about = PrivacyAudienceDto.EVERYONE,
    ),
    /** Users in this user's address book. */
    val contacts: MutableSet<String> = linkedSetOf(),
    /** Epoch ms of the last time the user went offline. */
    var lastSeen: Long? = null,
    /** A seeded user: the peer simulator acts for them while no real client is connected as them. */
    val simulated: Boolean = false,
    /** Online without a websocket (simulated users, or forced through `/dev`). */
    var forcedOnline: Boolean = false,
)

enum class ConversationType { DIRECT, GROUP }

class ConversationRecord(
    val conversationId: String,
    val type: ConversationType,
    val participants: MutableSet<String>,
    var title: String? = null,
    var avatarUrl: String? = null,
    val admins: MutableSet<String> = linkedSetOf(),
    val createdBy: String? = null,
    val createdAt: Long,
) {
    val messages: MutableList<MessageRecord> = mutableListOf()
    var lastSeqNo: Long = 0
}

class MessageRecord(
    val messageId: String,
    val conversationId: String,
    val seqNo: Long,
    val senderId: String,
    var content: MessageContentDto,
    val timestamp: Long,
    val replyTo: String? = null,
    val forwarded: Boolean = false,
    var edited: Boolean = false,
    var deleted: Boolean = false,
    val localBatchId: String? = null,
) {
    /** userId → their single reaction. */
    val reactions: LinkedHashMap<String, MessageReactionDto> = linkedMapOf()
    val starredBy: MutableSet<String> = mutableSetOf()
    /** Users who deleted it for themselves ("delete for me"). */
    val hiddenFor: MutableSet<String> = mutableSetOf()
    /** userId → epoch ms the recipient acknowledged delivery / reading. */
    val deliveredTo: MutableMap<String, Long> = mutableMapOf()
    val readBy: MutableMap<String, Long> = mutableMapOf()
    /** Recipients that fetched the message (sync or history): on reconnect they are asked for a missing delivery ack. */
    val fetchedBy: MutableSet<String> = mutableSetOf()
}

class StatusRecord(
    val statusId: String,
    val userId: String,
    val content: StatusContentDto,
    val createdAt: Long,
    val expiresAt: Long,
    val localBatchId: String? = null,
) {
    var deleted: Boolean = false
    /** viewerId → first viewedAt, in viewing order. */
    val viewers: LinkedHashMap<String, Long> = linkedMapOf()
}

class AccessTokenRecord(val userId: String, val expiresAt: Long)

class SignInCodeRecord(val code: String, val requestedAt: Long) {
    var failedAttempts: Int = 0
}
