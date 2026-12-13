package com.example.commonsneedsphoto.data.upload

import com.example.commonsneedsphoto.data.network.CommonsApiException

/**
 * Holds the CSRF token used by one chunked upload and refreshes it when Commons
 * answers ``badtoken``.
 *
 * ``badtoken`` means the token no longer matches the session; it does not mean the
 * user is logged out. MediaWiki creates a fresh session when a "keep me logged in"
 * cookie restores a session, and every token from the old session stops matching.
 * A fresh token makes the same request succeed, while treating the error as a
 * logout would throw away a valid remembered login and ask for the password again.
 *
 * Pure Kotlin lambdas, so the refresh behaviour is unit tested without a network.
 */
internal class CsrfTokenRetry(
    initialToken: String,
    private val refresh: suspend () -> String,
) {
    private var token = initialToken

    /**
     * Runs [request] with the current token. When it fails with ``badtoken``, the
     * token is fetched again once and the request is repeated; any other error is
     * rethrown.
     */
    suspend fun <T> run(request: suspend (token: String) -> T): T =
        try {
            request(token)
        } catch (exception: CommonsApiException) {
            if (exception.code != BAD_TOKEN) throw exception
            token = refresh()
            request(token)
        }

    private companion object {
        const val BAD_TOKEN = "badtoken"
    }
}
