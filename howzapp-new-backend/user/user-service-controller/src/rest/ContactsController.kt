package com.techullurgy.howzapp.server.user.controller.rest

import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.AddContactRequest
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.usecase.ContactService
import com.techullurgy.howzapp.server.user.domain.usecase.UserDirectory
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** The caller's contact list. The whole list is returned (contact lists are small; the app stores it locally). */
@RestController
@RequestMapping("/contacts")
class ContactsController(
    private val directory: UserDirectory,
    private val contacts: ContactService,
) {

    @GetMapping
    suspend fun contacts(actor: Actor): ContactsResponse = ContactsResponse(directory.contacts(actor).map { it.toDto() })

    @PostMapping
    suspend fun add(actor: Actor, @RequestBody request: AddContactRequest): UserDto =
        contacts.add(actor, request.phone, request.userId?.let(UserId::parse)).toDto()

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    suspend fun remove(actor: Actor, @PathVariable userId: String) {
        contacts.remove(actor, UserId.parse(userId))
    }
}
