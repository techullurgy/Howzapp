package com.techullurgy.howzapp.feature.status.presentation.impl.common

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The stored users among [ids] by id, re-emitted whenever one of them is stored or changes (a name fetched later,
 * a new photo), so screens show names as soon as they arrive.
 */
internal fun ObserveUsersUseCase.observeUserMap(ids: Collection<UserId>): Flow<Map<UserId, User>> =
    if (ids.isEmpty()) flowOf(emptyMap())
    else invoke(ids.distinct()).map { users -> users.associateBy { it.userId } }.distinctUntilChanged()
