package com.techullurgy.howzapp.feature.chats.presentation.impl

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** An [ObserveUsersUseCase] over an in-memory users table; [store] adds or replaces a user, like a later fetch. */
internal class FakeObserveUsers(vararg initial: User) : ObserveUsersUseCase {
    private val stored = MutableStateFlow(initial.associateBy { it.userId })

    fun store(user: User) = stored.update { it + (user.userId to user) }

    override fun invoke(userIds: List<UserId>): Flow<List<User>> = stored.map { users -> userIds.mapNotNull { users[it] } }
}
