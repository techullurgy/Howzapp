package com.techullurgy.howzapp.feature.status.data.repos

import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt

/** Server calls of the status feature. Every call reports failure through [Result]; none throws. */
interface StatusApi {

    /** Active statuses created after [sinceTimestamp] (epoch ms; 0 for all). */
    suspend fun getStatusFeed(sinceTimestamp: Long): Result<List<StatusDto>>

    /** Creates a status; [localBatchId] lets the server de-duplicate retries. */
    suspend fun createStatus(localBatchId: String, content: StatusContentDto): Result<StatusDto>

    suspend fun sendViewReceipt(receipt: StatusViewReceipt): Result<Unit>

    suspend fun getViewers(statusId: String): Result<List<StatusViewerDto>>
}
