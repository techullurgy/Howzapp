package com.techullurgy.howzapp.feature.chats.domain.api.models

/** A local file the user attached; [identifier] is its PlatformFile identifier. */
data class LocalMedia(
    val identifier: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int? = null,
    val height: Int? = null,
)

/** What the user composed, before it becomes an outbox entry. */
sealed interface MessageDraft {
    /** Server id of the message being replied to. */
    val replyTo: String?

    data class Text(
        val text: String,
        override val replyTo: String? = null,
    ) : MessageDraft

    data class Images(
        val images: List<LocalMedia>,
        val caption: String? = null,
        override val replyTo: String? = null,
    ) : MessageDraft

    data class Video(
        val video: LocalMedia,
        val durationSeconds: Int,
        val caption: String? = null,
        override val replyTo: String? = null,
    ) : MessageDraft

    data class Document(
        val file: LocalMedia,
        val fileName: String,
        override val replyTo: String? = null,
    ) : MessageDraft

    /** A poll: [options] are the choices' titles (2..12), sent without votes. */
    data class Poll(
        val question: String,
        val options: List<String>,
        val multipleAnswers: Boolean,
        override val replyTo: String? = null,
    ) : MessageDraft

    data class Voice(
        val recording: LocalMedia,
        val durationSeconds: Int,
        val waveForm: List<Int> = emptyList(),
        override val replyTo: String? = null,
    ) : MessageDraft
}
