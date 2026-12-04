package com.techullurgy.howzapp.feature.chats.domain.api.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage

/**
 * Downloads the media of newly received messages when the download mode is Automatic. Does
 * nothing in Manual mode, on platforms that cannot download, or for the user's own messages.
 */
interface AutoDownloadIncomingMediaTask {
    suspend operator fun invoke(messages: List<ConversationMessage>)
}
