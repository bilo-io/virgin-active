package com.bilo.vactive.core.network

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath

class BearerAuthConfig {
    var tokenProvider: TokenProvider? = null

    /** Requests that never carry a token. Defaults to everything under `/auth/`. */
    var isPublic: (HttpRequestBuilder) -> Boolean = { it.url.encodedPath.startsWith("/auth/") }
}

/**
 * Attaches `Authorization: Bearer` up front (refreshing proactively near expiry) and, on a `401`, refreshes
 * once (single-flight, in [TokenProvider]) and replays the request with the new token.
 *
 * Used instead of Ktor's `Auth { bearer {} }`: that plugin caches the result of `loadTokens` for the
 * client's lifetime, so it can't refresh proactively from a clock, and logout/login need `clearToken()` calls
 * from the outside. Owning the ~40 lines keeps the token's single source of truth in the session.
 */
val BearerAuth =
    createClientPlugin("VActiveBearerAuth", ::BearerAuthConfig) {
        val provider = requireNotNull(pluginConfig.tokenProvider) { "BearerAuth needs a tokenProvider" }
        val isPublic = pluginConfig.isPublic

        on(Send) { request ->
            if (isPublic(request)) return@on proceed(request)

            val token = provider.accessToken()
            if (token != null) request.headers[HttpHeaders.Authorization] = "Bearer $token"
            val call = proceed(request)
            if (call.response.status != HttpStatusCode.Unauthorized || token == null) return@on call

            when (val outcome = provider.refreshAfterUnauthorized(token)) {
                is RefreshOutcome.Refreshed -> {
                    request.headers[HttpHeaders.Authorization] = "Bearer ${outcome.accessToken}"
                    proceed(request)
                }

                RefreshOutcome.SessionEnded -> {
                    call
                }

                is RefreshOutcome.Failed -> {
                    throw TokenRefreshException(outcome.error)
                }
            }
        }
    }
