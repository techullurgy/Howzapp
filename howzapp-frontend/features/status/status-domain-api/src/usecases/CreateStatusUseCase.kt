package com.techullurgy.howzapp.feature.status.domain.api.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.CreateStatusResult
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusDraft

/**
 * Queues a status for posting; media is uploaded and the status posted in the background.
 * Statuses are posted one at a time: while one is still posting, or failed and not yet retried
 * or discarded, this returns [CreateStatusResult.AlreadyInProgress].
 *
 * @throws IllegalArgumentException for a blank or too long text, or a video longer than
 * [com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules.MaxVideoDuration], or a recording
 * longer than [com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules.MaxAudioDuration].
 */
interface CreateStatusUseCase {
    suspend operator fun invoke(draft: StatusDraft): CreateStatusResult
}
