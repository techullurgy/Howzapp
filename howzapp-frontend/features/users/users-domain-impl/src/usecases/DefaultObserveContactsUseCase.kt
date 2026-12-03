package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveContactsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveContactsUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObserveContactsUseCase {
    override operator fun invoke(query: String): Flow<List<User>> {
        val needle = query.trim()
        return usersRepository.observeContacts().map { contacts ->
            if (needle.isEmpty()) contacts
            else contacts.filter { it.matches(needle) }
        }
    }
}

/** Name contains [needle] (case ignored), or the number contains its digits ("98 765" finds "+9198765…"). */
internal fun User.matches(needle: String): Boolean {
    if (name?.contains(needle, ignoreCase = true) == true) return true
    val digits = needle.filter(Char::isDigit)
    return digits.isNotEmpty() && contact.filter(Char::isDigit).contains(digits)
}
