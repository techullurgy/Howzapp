package com.techullurgy.howzapp.fakeserver.seed

import com.techullurgy.howzapp.common.dto.CallTypeDto
import com.techullurgy.howzapp.common.dto.ContactCardDto
import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.AudioMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.CallMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.ContactMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.DocumentMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.GifMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.ImageMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.LocationMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.PollMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.StickerMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.SystemMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.VideoMessageDto
import com.techullurgy.howzapp.common.dto.MessageContentDto.VoiceMessageDto
import com.techullurgy.howzapp.common.dto.MessageReactionDto
import com.techullurgy.howzapp.common.dto.PollOptionDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.SystemEventDto
import com.techullurgy.howzapp.fakeserver.core.DAY_MILLIS
import com.techullurgy.howzapp.fakeserver.core.HOUR_MILLIS
import com.techullurgy.howzapp.fakeserver.core.Ids
import com.techullurgy.howzapp.fakeserver.core.MINUTE_MILLIS
import com.techullurgy.howzapp.fakeserver.media.MediaLibrary
import com.techullurgy.howzapp.fakeserver.store.ConversationRecord
import com.techullurgy.howzapp.fakeserver.store.ConversationType
import com.techullurgy.howzapp.fakeserver.store.MessageRecord
import com.techullurgy.howzapp.fakeserver.store.StatusRecord
import com.techullurgy.howzapp.fakeserver.store.StoreData
import com.techullurgy.howzapp.fakeserver.store.UserRecord

/**
 * The initial fake world, built relative to "now" so it always looks fresh. Covers every message content type,
 * every delivery/read state, reactions, replies, forwarded/edited/deleted/starred messages, group system events,
 * every status kind (plus one expired and one hidden), and each privacy setting.
 *
 * Sign in as the demo user with [DEMO_PHONE] (or any other number: a new account gets contacts and chats too).
 */
class SeedData(private val media: MediaLibrary) {

    enum class Receipt { SENT, DELIVERED, READ }

    fun build(now: Long): StoreData = StoreData().apply {
        seedUsers(now)
        seedConversations(now)
        seedStatuses(now)
    }

    /** A brand-new account: mutual contacts with the seeded peers, a welcome chat and a seat in the trip group. */
    fun onboard(data: StoreData, user: UserRecord, now: Long) = with(data) {
        PEERS.filter { it in users }.forEach { peerId ->
            user.contacts += peerId
            user(peerId).contacts += user.userId
        }
        if (MAYA in users) {
            val welcome = ConversationRecord(
                conversationId = Ids.new("c"),
                type = ConversationType.DIRECT,
                participants = linkedSetOf(user.userId, MAYA),
                createdBy = MAYA,
                createdAt = now,
            ).also(::addConversation)
            welcome.add(MAYA, now - 2 * MINUTE_MILLIS, text("Welcome to Howzapp! 👋 This chat comes from the fake server."), Receipt.SENT)
            welcome.add(MAYA, now - MINUTE_MILLIS, images("message_pic_1", caption = "Say hi with a photo, voice note or video"), Receipt.SENT)
        }
        conversations[GROUP_TRIP]?.let { group ->
            group.participants += user.userId
            group.add(ME.takeIf { it in group.participants } ?: MAYA, now, system(SystemEventDto.UserJoinedDto(user.userId)), Receipt.READ)
        }
    }

    // ---- Users -----------------------------------------------------------------------------------------------------

    private fun StoreData.seedUsers(now: Long) {
        addUser(UserRecord(ME, DEMO_PHONE, "Alex Morgan", "/media/profile_pic_1", "Building Howzapp 🚀"))
        addUser(UserRecord(MAYA, "+15550000001", "Maya Patel", "/media/profile_pic_2", "Always planning the next trip ✈️", simulated = true, forcedOnline = true))
        addUser(UserRecord(LIAM, "+15550000002", "Liam Carter", "/media/profile_pic_3", "Coffee → code → repeat", simulated = true, lastSeen = now - 12 * MINUTE_MILLIS))
        addUser(
            UserRecord(
                SOFIA, "+15550000003", "Sofia Rossi", "/media/profile_pic_4", "Ciao!", simulated = true,
                lastSeen = now - 40 * MINUTE_MILLIS,
                // Hides her presence from everyone: the client should show UNKNOWN.
                privacy = privacy(lastSeen = PrivacyAudienceDto.NOBODY),
            )
        )
        addUser(
            UserRecord(
                NOAH, "+15550000004", "Noah Kim", "/media/profile_pic_5", "Available", simulated = true,
                lastSeen = now - 3 * HOUR_MILLIS,
                privacy = privacy(about = PrivacyAudienceDto.CONTACTS),
            )
        )
        addUser(
            UserRecord(
                EMMA, "+15550000005", "Emma Johnson", "/media/profile_pic_3", "🎂🎉", simulated = true,
                lastSeen = now - DAY_MILLIS - 2 * HOUR_MILLIS,
                // Photo hidden from everyone: clients get no avatarUrl.
                privacy = privacy(profilePhoto = PrivacyAudienceDto.NOBODY),
            )
        )
        addUser(
            UserRecord(
                OMAR, "+15550000006", "Omar Haddad", null, "Only my contacts see this", simulated = true,
                lastSeen = now - 5 * MINUTE_MILLIS,
                // Not Alex's contact and only shares with contacts: Alex sees no about and UNKNOWN presence.
                privacy = privacy(lastSeen = PrivacyAudienceDto.CONTACTS, about = PrivacyAudienceDto.CONTACTS),
            )
        )

        mutual(ME, MAYA, LIAM, SOFIA, NOAH, EMMA)
        mutual(MAYA, LIAM, EMMA)
        mutual(OMAR, LIAM, NOAH)
    }

    private fun StoreData.mutual(userId: String, vararg others: String) {
        others.forEach { other ->
            user(userId).contacts += other
            user(other).contacts += userId
        }
    }

    // ---- Conversations ---------------------------------------------------------------------------------------------

    private fun StoreData.seedConversations(now: Long) {
        directWithMaya(now)
        directWithLiam(now)
        directWithSofia(now)
        directWithNoah(now)
        directWithEmma(now)
        tripGroup(now)
        familyGroup(now)
    }

    private fun StoreData.direct(id: String, peer: String, createdAt: Long) = ConversationRecord(
        conversationId = id,
        type = ConversationType.DIRECT,
        participants = linkedSetOf(ME, peer),
        createdBy = ME,
        createdAt = createdAt,
    ).also(::addConversation)

    /** Every message content type and state in one chat. */
    private fun StoreData.directWithMaya(now: Long) {
        val start = now - 3 * DAY_MILLIS
        val c = direct(DIRECT_MAYA, MAYA, start)
        var t = start
        fun next(minutes: Long = 7) = (t + minutes * MINUTE_MILLIS).also { t = it }

        c.add(MAYA, next(), text("Hey Alex! Are we still on for the trip planning?"))
        c.add(ME, next(), text("Yes! Sending you a few spots I found"))
        val photos = c.add(
            ME, next(), images("message_pic_1", "message_pic_2", caption = "Lake view vs. old town"),
            reactions = mapOf(MAYA to "❤️"),
        )
        c.add(MAYA, next(), text("The lake one 😍"), replyTo = photos.messageId)
        c.add(MAYA, next(), video("message_video_1", seconds = 24, caption = "Drone shot from last year"), starredBy = setOf(ME))
        c.add(ME, next(), voice("message_audio_1", seconds = 14))
        c.add(MAYA, next(), AudioMessageDto(sample("message_audio_2", AUDIO), "Road Trip Mix", "Maya", 185))
        c.add(ME, next(), LocationMessageDto(46.0207, 7.7491, "Zermatt, Switzerland", null))
        c.add(MAYA, next(), ContactMessageDto(ContactCardDto("Liam Carter", "+15550000002", "Carter & Co")))
        c.add(MAYA, next(), document())
        c.add(
            ME, next(),
            PollMessageDto(
                question = "Which weekend works?",
                options = listOf(
                    PollOptionDto("opt-1", "June 14", listOf(MAYA)),
                    PollOptionDto("opt-2", "June 21", listOf(ME, MAYA)),
                    PollOptionDto("opt-3", "June 28", emptyList()),
                ),
                multipleAnswers = true,
            ),
        )
        c.add(MAYA, next(60), CallMessageDto(CallTypeDto.MISSED_VIDEO, 0))
        c.add(ME, next(), CallMessageDto(CallTypeDto.AUDIO, 312))
        c.add(MAYA, next(), StickerMessageDto(sample("message_pic_3", IMAGE), animated = false))
        c.add(MAYA, next(), GifMessageDto(sample("message_video_2", VIDEO)), reactions = mapOf(ME to "😂"))
        c.add(ME, next(), text("Forwarding this from the group: train leaves at 7:40"), forwarded = true)
        c.add(ME, next(), text("Booked the cabin!! 🏡"), edited = true, reactions = mapOf(MAYA to "🎉"))
        c.add(MAYA, next(), text("oops, wrong chat"), deleted = true)

        c.add(ME, now - 20 * MINUTE_MILLIS, text("See you Saturday 👋"), Receipt.DELIVERED)
        c.add(MAYA, now - 5 * MINUTE_MILLIS, text("Can't wait!"), Receipt.SENT)
        c.add(MAYA, now - 2 * MINUTE_MILLIS, images("message_pic_4"), Receipt.SENT)
    }

    private fun StoreData.directWithLiam(now: Long) {
        val c = direct(DIRECT_LIAM, LIAM, now - DAY_MILLIS)
        c.add(LIAM, now - DAY_MILLIS, text("Did you push the fix?"))
        c.add(ME, now - DAY_MILLIS + 5 * MINUTE_MILLIS, text("Yes, the PR is up"))
        c.add(ME, now - 30 * MINUTE_MILLIS, video("message_video_3", seconds = 12, caption = "Screen recording of the bug"), Receipt.DELIVERED)
        c.add(ME, now - 15 * MINUTE_MILLIS, text("Let me know when you've seen it"), Receipt.SENT)
    }

    private fun StoreData.directWithSofia(now: Long) {
        val c = direct(DIRECT_SOFIA, SOFIA, now - 2 * HOUR_MILLIS)
        c.add(SOFIA, now - 2 * HOUR_MILLIS, voice("message_audio_3", seconds = 9), Receipt.SENT)
        c.add(SOFIA, now - 2 * HOUR_MILLIS + MINUTE_MILLIS, text("Call me when you're free"), Receipt.SENT)
    }

    private fun StoreData.directWithNoah(now: Long) {
        val c = direct(DIRECT_NOAH, NOAH, now - 2 * DAY_MILLIS)
        c.add(NOAH, now - 2 * DAY_MILLIS, CallMessageDto(CallTypeDto.MISSED_AUDIO, 0))
        val sorry = c.add(ME, now - 2 * DAY_MILLIS + 10 * MINUTE_MILLIS, text("Sorry, missed your call — free now?"))
        c.add(
            NOAH, now - 2 * DAY_MILLIS + 12 * MINUTE_MILLIS,
            text("No worries! I wanted to ask whether you still have the camping gear from last summer, the tent and the two sleeping bags. If yes, could I borrow them for the weekend?"),
            replyTo = sorry.messageId, reactions = mapOf(ME to "👍"),
        )
        c.add(ME, now - 2 * DAY_MILLIS + 20 * MINUTE_MILLIS, CallMessageDto(CallTypeDto.VIDEO, 95))
    }

    private fun StoreData.directWithEmma(now: Long) {
        val c = direct(DIRECT_EMMA, EMMA, now - 5 * DAY_MILLIS)
        c.add(ME, now - 5 * DAY_MILLIS, images("message_pic_5", caption = "Happy birthday!! 🎂"))
        c.add(EMMA, now - 5 * DAY_MILLIS + 30 * MINUTE_MILLIS, video("message_video_4", seconds = 20, caption = "Thank you!!"))
        c.add(EMMA, now - 5 * DAY_MILLIS + 32 * MINUTE_MILLIS, AudioMessageDto(sample("message_audio_4", AUDIO), "Birthday song", null, 64))
        c.add(ME, now - 5 * DAY_MILLIS + 40 * MINUTE_MILLIS, video("message_video_5", seconds = 8, caption = null))
    }

    private fun StoreData.tripGroup(now: Long) {
        val start = now - 4 * DAY_MILLIS
        val g = ConversationRecord(
            conversationId = GROUP_TRIP,
            type = ConversationType.GROUP,
            participants = linkedSetOf(ME, MAYA, LIAM, OMAR, NOAH),
            title = "Weekend Trip ⛰️",
            avatarUrl = "/media/message_pic_2",
            admins = linkedSetOf(ME, MAYA),
            createdBy = ME,
            createdAt = start,
        ).also(::addConversation)
        listOf(MAYA, LIAM, OMAR, NOAH).forEach { g.add(ME, start, system(SystemEventDto.UserJoinedDto(it))) }
        g.add(ME, start + MINUTE_MILLIS, system(SystemEventDto.AdminPromotedDto(MAYA)))
        g.add(MAYA, start + 2 * MINUTE_MILLIS, system(SystemEventDto.GroupNameChangedDto("Trip", "Weekend Trip ⛰️")))
        g.add(MAYA, start + 3 * MINUTE_MILLIS, system(SystemEventDto.GroupIconChangedDto("/media/message_pic_2")))
        g.add(OMAR, start + HOUR_MILLIS, text("Hi all, Omar here — Liam's friend 👋"), reactions = mapOf(LIAM to "👋", MAYA to "👋"))
        g.add(LIAM, start + HOUR_MILLIS + MINUTE_MILLIS, text("Welcome Omar!"))
        g.add(
            MAYA, now - DAY_MILLIS,
            PollMessageDto(
                question = "Car or train?",
                options = listOf(PollOptionDto("car", "Car 🚗", listOf(LIAM, NOAH)), PollOptionDto("train", "Train 🚆", listOf(MAYA))),
                multipleAnswers = false,
            ),
        )
        g.add(ME, now - 6 * HOUR_MILLIS, LocationMessageDto(46.5197, 6.6323, "Meeting point: Lausanne station", 15 * 60))
        val gear = g.add(NOAH, now - 50 * MINUTE_MILLIS, images("message_pic_3", "message_pic_4", "message_pic_5", caption = "Gear check"), Receipt.DELIVERED)
        g.add(OMAR, now - 45 * MINUTE_MILLIS, text("Bring the blue tent, it's the waterproof one"), Receipt.DELIVERED, replyTo = gear.messageId)
        // Delivered to everyone, read by Maya and Liam only: Alex sees DELIVERED.
        g.add(ME, now - 30 * MINUTE_MILLIS, text("I'll bring snacks 🍫"), Receipt.DELIVERED).apply {
            readBy[MAYA] = now - 25 * MINUTE_MILLIS
            readBy[LIAM] = now - 10 * MINUTE_MILLIS
        }
        g.add(MAYA, now - 8 * MINUTE_MILLIS, voice("message_audio_5", seconds = 6), Receipt.SENT)
    }

    private fun StoreData.familyGroup(now: Long) {
        val start = now - 10 * DAY_MILLIS
        val g = ConversationRecord(
            conversationId = GROUP_FAMILY,
            type = ConversationType.GROUP,
            participants = linkedSetOf(EMMA, ME, SOFIA),
            title = "Family",
            avatarUrl = "/media/message_pic_5",
            admins = linkedSetOf(EMMA),
            createdBy = EMMA,
            createdAt = start,
        ).also(::addConversation)
        g.add(EMMA, start, system(SystemEventDto.UserJoinedDto(ME)))
        g.add(EMMA, start, system(SystemEventDto.UserJoinedDto(SOFIA)))
        g.add(EMMA, now - 3 * DAY_MILLIS, text("Dinner on Sunday?"))
        g.add(SOFIA, now - 3 * DAY_MILLIS + 2 * MINUTE_MILLIS, text("👍"))
        g.add(ME, now - 3 * DAY_MILLIS + 5 * MINUTE_MILLIS, text("Count me in"))
        g.add(EMMA, now - 2 * DAY_MILLIS, system(SystemEventDto.AdminPromotedDto(SOFIA)))
        g.add(SOFIA, now - 3 * HOUR_MILLIS, document(fileName = "Recipe.txt"), Receipt.DELIVERED)
    }

    // ---- Statuses --------------------------------------------------------------------------------------------------

    private fun StoreData.seedStatuses(now: Long) {
        status(MAYA, now - 5 * HOUR_MILLIS, StatusContentDto.ImageStatusDto(sample("status_image_1", IMAGE), "Sunrise run 🌅"))
        status(MAYA, now - HOUR_MILLIS, StatusContentDto.TextStatusDto("Packing day! 🎒", 0xFF1E88E5))
        status(LIAM, now - 3 * HOUR_MILLIS, StatusContentDto.VideoStatusDto(sample("status_video_1", VIDEO), 18, "Office tour"))
        status(LIAM, now - DAY_MILLIS - HOUR_MILLIS, StatusContentDto.TextStatusDto("Expired: never in a feed", 0xFF6D4C41))
        status(SOFIA, now - 2 * HOUR_MILLIS, StatusContentDto.AudioStatusDto(sample("status_audio_1", AUDIO), 20))
        status(SOFIA, now - 40 * MINUTE_MILLIS, StatusContentDto.ImageStatusDto(sample("status_image_2", IMAGE), null))
        // About to expire (created 23.5 hours ago).
        status(NOAH, now - DAY_MILLIS + 30 * MINUTE_MILLIS, StatusContentDto.VideoStatusDto(sample("status_video_2", VIDEO), 25, "Almost gone"))
        status(NOAH, now - 10 * HOUR_MILLIS, StatusContentDto.TextStatusDto("Who's up for climbing tomorrow? 🧗", 0xFF43A047))
        status(EMMA, now - 6 * HOUR_MILLIS, StatusContentDto.ImageStatusDto(sample("status_image_3", IMAGE), "New haircut ✂️"))
        status(EMMA, now - 4 * HOUR_MILLIS, StatusContentDto.AudioStatusDto(sample("status_audio_3", AUDIO), 12))
        // Omar and Alex are not mutual contacts: Alex never sees this one.
        status(OMAR, now - HOUR_MILLIS, StatusContentDto.ImageStatusDto(sample("status_image_4", IMAGE), "Hidden from Alex"))

        status(ME, now - 4 * HOUR_MILLIS, StatusContentDto.ImageStatusDto(sample("status_image_5", IMAGE), "Weekend vibes")).apply {
            viewers[MAYA] = now - 3 * HOUR_MILLIS
            viewers[LIAM] = now - 2 * HOUR_MILLIS
            viewers[NOAH] = now - 30 * MINUTE_MILLIS
        }
        status(ME, now - 2 * HOUR_MILLIS, StatusContentDto.VideoStatusDto(sample("status_video_3", VIDEO), 10, null)).apply {
            viewers[EMMA] = now - HOUR_MILLIS
        }
        status(ME, now - HOUR_MILLIS, StatusContentDto.AudioStatusDto(sample("status_audio_2", AUDIO), 15))
    }

    private fun StoreData.status(owner: String, createdAt: Long, content: StatusContentDto): StatusRecord =
        StatusRecord(Ids.new("s"), owner, content, createdAt, createdAt + DAY_MILLIS).also(::addStatus)

    // ---- Builders --------------------------------------------------------------------------------------------------

    private fun ConversationRecord.add(
        sender: String,
        at: Long,
        content: MessageContentDto,
        receipt: Receipt = Receipt.READ,
        replyTo: String? = null,
        forwarded: Boolean = false,
        edited: Boolean = false,
        deleted: Boolean = false,
        reactions: Map<String, String> = emptyMap(),
        starredBy: Set<String> = emptySet(),
    ): MessageRecord {
        val message = MessageRecord(
            messageId = Ids.new("m"),
            conversationId = conversationId,
            seqNo = ++lastSeqNo,
            senderId = sender,
            content = content,
            timestamp = at,
            replyTo = replyTo,
            forwarded = forwarded,
            edited = edited,
            deleted = deleted,
        )
        val recipients = participants - sender
        if (receipt != Receipt.SENT) recipients.forEach { message.deliveredTo[it] = at + 1_000 }
        if (receipt == Receipt.READ) recipients.forEach { message.readBy[it] = at + 60_000 }
        reactions.forEach { (userId, emoji) -> message.reactions[userId] = MessageReactionDto(emoji, userId, at + 120_000) }
        message.starredBy += starredBy
        messages += message
        return message
    }

    private fun sample(name: String, fallbackMime: String): MediaDto = media.sampleMedia(name, fallbackMime)

    private fun text(text: String) = TextMessageDto(text)
    private fun system(event: SystemEventDto) = SystemMessageDto(event)
    private fun images(vararg names: String, caption: String? = null) = ImageMessageDto(names.map { sample(it, IMAGE) }, caption)
    private fun video(name: String, seconds: Int, caption: String?) = VideoMessageDto(sample(name, VIDEO), caption, seconds)
    private fun voice(name: String, seconds: Int) = VoiceMessageDto(sample(name, AUDIO), seconds, waveform(seconds))

    private fun document(fileName: String = "Trip itinerary.txt"): DocumentMessageDto {
        val doc = media.sampleMedia(MediaLibrary.SAMPLE_DOCUMENT, "text/plain")
        return DocumentMessageDto(doc, fileName, doc.sizeBytes, doc.mimeType)
    }

    private fun waveform(seconds: Int): List<Int> = List(seconds * 4) { i -> 20 + ((i * 37 + seconds * 11) % 80) }

    private fun privacy(
        lastSeen: PrivacyAudienceDto = PrivacyAudienceDto.EVERYONE,
        profilePhoto: PrivacyAudienceDto = PrivacyAudienceDto.EVERYONE,
        about: PrivacyAudienceDto = PrivacyAudienceDto.EVERYONE,
    ) = PrivacySettingsDto(lastSeen, profilePhoto, about)

    companion object {
        /** Sign in with this number to be the demo user Alex (any code: see `FakeServerConfig.signInCode`). */
        const val DEMO_PHONE = "+15550000000"

        const val ME = "u-alex"
        const val MAYA = "u-maya"
        const val LIAM = "u-liam"
        const val SOFIA = "u-sofia"
        const val NOAH = "u-noah"
        const val EMMA = "u-emma"
        const val OMAR = "u-omar"
        private val PEERS = listOf(MAYA, LIAM, SOFIA, NOAH, EMMA)

        const val DIRECT_MAYA = "c-alex-maya"
        const val DIRECT_LIAM = "c-alex-liam"
        const val DIRECT_SOFIA = "c-alex-sofia"
        const val DIRECT_NOAH = "c-alex-noah"
        const val DIRECT_EMMA = "c-alex-emma"
        const val GROUP_TRIP = "g-weekend-trip"
        const val GROUP_FAMILY = "g-family"

        private const val IMAGE = "image/jpeg"
        private const val VIDEO = "video/mp4"
        private const val AUDIO = "audio/mpeg"
    }
}
