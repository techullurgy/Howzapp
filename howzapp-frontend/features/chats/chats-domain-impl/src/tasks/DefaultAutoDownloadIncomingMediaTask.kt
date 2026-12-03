package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.core.download.FileDownloader
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadSettingsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.AutoDownloadIncomingMediaTask
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.impl.media.downloadableMedia
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultAutoDownloadIncomingMediaTask(
    @Provided private val settings: MediaDownloadSettingsRepository,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    @Provided private val downloadMediaUseCase: DownloadMediaUseCase,
    @Provided private val downloader: FileDownloader,
) : AutoDownloadIncomingMediaTask {
    override suspend operator fun invoke(messages: List<ConversationMessage>) {
        if (!downloader.isSupported || messages.isEmpty()) return
        if (settings.getMode() != MediaDownloadMode.AUTOMATIC) return

        val ownerId = obtainOwnerUserUseCase()?.userId
        messages
            .filter { !it.deleted && it.senderId != ownerId }
            .forEach { message ->
                message.content.downloadableMedia().forEach { media ->
                    downloadMediaUseCase(message.conversationId.id, media)
                }
            }
    }
}
