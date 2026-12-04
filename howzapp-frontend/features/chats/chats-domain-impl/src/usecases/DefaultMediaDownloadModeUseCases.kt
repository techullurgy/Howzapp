package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadSettingsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadModeUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SetMediaDownloadModeUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveMediaDownloadModeUseCase(
    @Provided private val repository: MediaDownloadSettingsRepository,
) : ObserveMediaDownloadModeUseCase {
    override operator fun invoke(): Flow<MediaDownloadMode> = repository.observeMode()
}

@Factory
internal class DefaultSetMediaDownloadModeUseCase(
    @Provided private val repository: MediaDownloadSettingsRepository,
) : SetMediaDownloadModeUseCase {
    override suspend operator fun invoke(mode: MediaDownloadMode) = repository.setMode(mode)
}
