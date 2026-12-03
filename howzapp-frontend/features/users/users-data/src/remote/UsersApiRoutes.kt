package com.techullurgy.howzapp.feature.users.data.remote

/** HTTP endpoints of the users feature (user-service), relative to the HTTP client's base URL. */
internal object UsersApiRoutes {
    /** GET → UserDto: the signed-in user's own profile. */
    const val ME = "/me"

    /** GET → ContactsResponse: the signed-in user's contacts. */
    const val CONTACTS = "/contacts"

    /** POST UserQueryRequest → UserQueryResponse */
    const val USERS_QUERY = "/users/query"
}
