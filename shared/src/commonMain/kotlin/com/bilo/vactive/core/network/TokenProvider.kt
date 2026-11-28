package com.bilo.vactive.core.network

import com.bilo.vactive.core.domain.DomainError

/** What [BearerAuth] needs from the session. Implemented by the auth feature's session holder. */
interface TokenProvider {
    /**
     * The access token to attach, refreshing it first if it is within the proactive window of expiry.
     * `null` when nobody is logged in.
     */
    suspend fun accessToken(): String?

    /**
     * Called after a `401` for a request sent with [failedAccessToken]. Single-flight: concurrent callers share
     * one refresh, and a caller whose token was already replaced gets the new one without another refresh.
     */
    suspend fun refreshAfterUnauthorized(failedAccessToken: String): RefreshOutcome
}

sealed interface RefreshOutcome {
    data class Refreshed(
        val accessToken: String,
    ) : RefreshOutcome

    /** The refresh token was rejected: the session has been cleared. */
    data object SessionEnded : RefreshOutcome

    /** The refresh call itself failed transiently (network, 5xx): the session is kept. */
    data class Failed(
        val error: DomainError,
    ) : RefreshOutcome
}

/** Thrown inside the client when a reactive refresh fails transiently; [safeApiCall] maps it to [error]. */
class TokenRefreshException(
    val error: DomainError,
) : IllegalStateException("Token refresh failed: $error")
