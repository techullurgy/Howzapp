package com.techullurgy.howzapp.feature.status.domain.api.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlinx.coroutines.flow.Flow

/** Who watched one of the signed-in user's statuses, newest viewer first. Kept live. */
interface ObserveStatusViewersUseCase {
    operator fun invoke(statusId: String): Flow<List<StatusViewer>>
}
