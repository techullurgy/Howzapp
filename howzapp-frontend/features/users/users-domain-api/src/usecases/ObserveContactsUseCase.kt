package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import kotlinx.coroutines.flow.Flow

/** The contacts by name; with a non-blank [query] only those whose name or number contains it. */
interface ObserveContactsUseCase {
    operator fun invoke(query: String = ""): Flow<List<User>>
}
