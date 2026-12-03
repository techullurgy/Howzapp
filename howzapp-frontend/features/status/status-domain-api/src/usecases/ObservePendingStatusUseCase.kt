package com.techullurgy.howzapp.feature.status.domain.api.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import kotlinx.coroutines.flow.Flow

/** The status being posted (with its upload progress) or that failed; null when none. */
interface ObservePendingStatusUseCase {
    operator fun invoke(): Flow<StatusOutboxEntry?>
}
