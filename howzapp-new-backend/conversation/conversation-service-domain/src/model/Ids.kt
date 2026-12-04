package com.techullurgy.howzapp.server.conversation.domain.model

import com.techullurgy.howzapp.server.conversation.domain.InvalidId

@JvmInline
value class ConversationId(val value: String) {
    init {
        require(value.isNotBlank() && value.length <= MAX_ID) { "Malformed conversation id" }
    }

    override fun toString(): String = value

    companion object {
        /** For ids from requests: malformed is a 400. */
        fun parse(value: String): ConversationId = runCatching { ConversationId(value) }.getOrElse { throw InvalidId("conversation") }
    }
}

@JvmInline
value class MessageId(val value: String) {
    init {
        require(value.isNotBlank() && value.length <= MAX_ID) { "Malformed message id" }
    }

    override fun toString(): String = value

    companion object {
        fun parse(value: String): MessageId = runCatching { MessageId(value) }.getOrElse { throw InvalidId("message") }
    }
}

private const val MAX_ID = 64
