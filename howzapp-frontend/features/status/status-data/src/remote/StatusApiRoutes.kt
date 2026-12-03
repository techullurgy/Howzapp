package com.techullurgy.howzapp.feature.status.data.remote

/**
 * HTTP endpoints of the status feature, relative to the HTTP client's base URL.
 * The bodies are the howzapp-common request/response DTOs named on each route.
 */
internal object StatusApiRoutes {
    /** POST StatusFeedRequest → StatusFeedResponse */
    const val STATUS_FEED = "/api/v1/status/feed"

    /** POST NewStatusRequest → NewStatusResponse */
    const val CREATE_STATUS = "/api/v1/status"

    /** POST StatusViewRequest → empty body */
    const val STATUS_VIEW = "/api/v1/status/views"

    /** POST StatusViewersRequest → StatusViewersResponse */
    const val STATUS_VIEWERS = "/api/v1/status/viewers"

    /** GET ?sizeBytes= → presigned upload url and the file's public url */
    const val MEDIA_SIGNING_URL = "/signing-url"

    /** POST {"publicUrl"} once the file is uploaded */
    const val MEDIA_COMMIT = "/commit"
}
