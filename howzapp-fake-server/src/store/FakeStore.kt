package com.techullurgy.howzapp.fakeserver.store

import com.techullurgy.howzapp.fakeserver.core.notFound
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** All server state. Nothing is persisted: a restart (or `POST /dev/reset`) starts again from the seed. */
class StoreData {
    val users: LinkedHashMap<String, UserRecord> = linkedMapOf()
    val conversations: LinkedHashMap<String, ConversationRecord> = linkedMapOf()
    val statuses: LinkedHashMap<String, StatusRecord> = linkedMapOf()

    val signInCodes: MutableMap<String, SignInCodeRecord> = mutableMapOf()
    val accessTokens: MutableMap<String, AccessTokenRecord> = mutableMapOf()
    val refreshTokens: MutableMap<String, String> = mutableMapOf()

    fun user(userId: String): UserRecord = users[userId] ?: notFound("Unknown user $userId")
    fun userByPhone(phone: String): UserRecord? = users.values.firstOrNull { it.phone == phone }

    fun conversation(conversationId: String): ConversationRecord =
        conversations[conversationId] ?: notFound("Unknown conversation $conversationId")

    fun conversationsOf(userId: String): List<ConversationRecord> =
        conversations.values.filter { userId in it.participants }

    fun directBetween(a: String, b: String): ConversationRecord? = conversations.values.firstOrNull {
        it.type == ConversationType.DIRECT && it.participants == setOf(a, b)
    }

    fun addUser(user: UserRecord) {
        users[user.userId] = user
    }

    fun addConversation(conversation: ConversationRecord) {
        conversations[conversation.conversationId] = conversation
    }

    fun addStatus(status: StatusRecord) {
        statuses[status.statusId] = status
    }
}

/** One lock around [StoreData]: every read or change runs in [tx], events are sent after it returns. */
class FakeStore(private val seed: () -> StoreData) {
    private val lock = ReentrantLock()
    private var data: StoreData = seed()

    fun <T> tx(block: StoreData.() -> T): T = lock.withLock { data.block() }

    /** Starts again from the seed; signed-in sessions of users that still exist stay valid. */
    fun reset() = lock.withLock {
        val old = data
        data = seed().also { fresh ->
            old.accessTokens.filterValues { it.userId in fresh.users }.forEach { (k, v) -> fresh.accessTokens[k] = v }
            old.refreshTokens.filterValues { it in fresh.users }.forEach { (k, v) -> fresh.refreshTokens[k] = v }
        }
    }
}
