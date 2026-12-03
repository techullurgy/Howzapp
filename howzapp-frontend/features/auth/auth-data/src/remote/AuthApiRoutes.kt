package com.techullurgy.howzapp.feature.auth.data.remote

/**
 * HTTP endpoints of the auth feature, relative to the HTTP client's base URL. All are public (sent without a bearer
 * token). The refresh route lives in `base/base-network` (`AuthRoutes.REFRESH`), next to the token handling.
 */
internal object AuthApiRoutes {
    /** POST SignInCodeRequest → SignInCodeResponse */
    const val REQUEST_CODE = "/auth/code/request"

    /** POST VerifySignInCodeRequest → AuthResponse */
    const val VERIFY_CODE = "/auth/code/verify"

    /** POST LogoutRequest → empty body */
    const val LOGOUT = "/auth/logout"
}
