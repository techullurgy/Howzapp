package com.techullurgy.howzapp.server.platform.domain

/**
 * Who is calling a use case. Built by the controller layer from the authenticated principal (JWT subject), so the
 * domain can check ownership and visibility without touching Spring Security.
 */
data class Actor(val userId: UserId)
